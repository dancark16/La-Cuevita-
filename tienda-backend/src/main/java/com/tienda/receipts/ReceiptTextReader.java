package com.tienda.receipts;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import javax.imageio.stream.ImageInputStream;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

/**
 * Lee el texto de una imagen o PDF con Tesseract, que corre en este mismo servidor: el comprobante no sale
 * a ningún servicio externo.
 */
@Component
public class ReceiptTextReader {

    private static final Logger log = LoggerFactory.getLogger(ReceiptTextReader.class);

    private static final long MAX_PIXELS = 50_000_000L;
    private static final int MIN_WIDTH = 1400;
    private static final int TIMEOUT_SECONDS = 25;

    private final String command;
    /** Leer imágenes gasta procesador: como mucho dos a la vez, el resto espera turno. */
    private final Semaphore slots = new Semaphore(2, true);

    public ReceiptTextReader(@Value("${app.receipts.tesseract:tesseract}") String command) {
        this.command = command;
    }

    /** Vacío si no se pudo analizar (lector no instalado, archivo raro, demora): eso se revisa a mano. */
    public Optional<String> read(byte[] file) {
        boolean acquired = false;
        try {
            acquired = slots.tryAcquire(40, TimeUnit.SECONDS);
            if (!acquired) {
                return Optional.empty();
            }
            return Optional.of(isPdf(file) ? readPdf(file) : readImage(file));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        } catch (Exception e) {
            log.warn("No se pudo leer un comprobante: {}", e.getMessage());
            return Optional.empty();
        } finally {
            if (acquired) {
                slots.release();
            }
        }
    }

    private String readPdf(byte[] file) throws IOException, InterruptedException {
        try (PDDocument document = PDDocument.load(file)) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            stripper.setEndPage(2);
            String text = stripper.getText(document);
            if (text.strip().length() >= 40) {
                return text;
            }
            // PDF que es solo una foto: se convierte la primera página en imagen
            return readImage(new PDFRenderer(document).renderImageWithDPI(0, 150, ImageType.RGB));
        }
    }

    private String readImage(byte[] file) throws IOException, InterruptedException {
        BufferedImage image = decode(file);
        if (image != null) {
            return readImage(image);
        }
        // Java no abre WebP; Tesseract sí
        Path original = Files.createTempFile("comprobante-", ".img");
        try {
            Files.write(original, file);
            return run(original);
        } finally {
            Files.deleteIfExists(original);
        }
    }

    /**
     * Tres lecturas que se juntan: la imagen tal cual, su canal verde (texto claro sobre fondos de color)
     * y en blanco y negro (letras tenues, como la fecha del Banco Guayaquil sobre magenta).
     */
    private String readImage(BufferedImage source) throws IOException, InterruptedException {
        BufferedImage base = resize(source);
        BufferedImage green = greenChannel(base);
        List<String> texts = new ArrayList<>();
        for (BufferedImage variant : List.of(base, green, threshold(green, 100))) {
            Path png = Files.createTempFile("comprobante-", ".png");
            try {
                ImageIO.write(variant, "png", png.toFile());
                texts.add(run(png));
            } finally {
                Files.deleteIfExists(png);
            }
        }
        return String.join("\n", texts);
    }

    private String run(Path image) throws IOException, InterruptedException {
        Path out = Files.createTempFile("comprobante-", ".txt");
        try {
            ProcessBuilder builder = new ProcessBuilder(command, image.toString(), "stdout", "-l", "spa", "--psm", "3")
                    .redirectOutput(out.toFile())
                    .redirectError(ProcessBuilder.Redirect.DISCARD);
            builder.environment().put("OMP_THREAD_LIMIT", "1");
            Process process = builder.start();
            if (!process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                throw new IOException("la lectura tardó demasiado");
            }
            if (process.exitValue() != 0) {
                throw new IOException("tesseract terminó con código " + process.exitValue());
            }
            return Files.readString(out, StandardCharsets.UTF_8);
        } finally {
            Files.deleteIfExists(out);
        }
    }

    private static BufferedImage decode(byte[] file) throws IOException {
        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(file))) {
            var readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) {
                return null;
            }
            var reader = readers.next();
            try {
                reader.setInput(input);
                if ((long) reader.getWidth(0) * reader.getHeight(0) > MAX_PIXELS) {
                    throw new IOException("imagen demasiado grande");
                }
                return reader.read(0);
            } finally {
                reader.dispose();
            }
        }
    }

    /** Las capturas pequeñas se amplían al doble (se leen mejor) y las enormes se reducen. */
    private static BufferedImage resize(BufferedImage source) {
        double scale = source.getWidth() < MIN_WIDTH ? 2 : 1;
        scale = Math.min(scale, 3000.0 / Math.max(source.getWidth(), source.getHeight()));
        int width = Math.max(1, (int) Math.round(source.getWidth() * scale));
        int height = Math.max(1, (int) Math.round(source.getHeight() * scale));
        BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, width, height);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.drawImage(source, 0, 0, width, height, null);
        g.dispose();
        return out;
    }

    private static BufferedImage greenChannel(BufferedImage source) {
        BufferedImage out = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_BYTE_GRAY);
        for (int y = 0; y < source.getHeight(); y++) {
            for (int x = 0; x < source.getWidth(); x++) {
                out.getRaster().setSample(x, y, 0, (source.getRGB(x, y) >> 8) & 0xFF);
            }
        }
        return out;
    }

    private static BufferedImage threshold(BufferedImage gray, int limit) {
        BufferedImage out = new BufferedImage(gray.getWidth(), gray.getHeight(), BufferedImage.TYPE_BYTE_GRAY);
        for (int y = 0; y < gray.getHeight(); y++) {
            for (int x = 0; x < gray.getWidth(); x++) {
                out.getRaster().setSample(x, y, 0, gray.getRaster().getSample(x, y, 0) > limit ? 0 : 255);
            }
        }
        return out;
    }

    private static boolean isPdf(byte[] bytes) {
        return bytes.length > 5 && new String(bytes, 0, 5, StandardCharsets.US_ASCII).equals("%PDF-");
    }
}
