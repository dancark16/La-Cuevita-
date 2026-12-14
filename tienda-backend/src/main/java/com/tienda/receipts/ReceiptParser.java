package com.tienda.receipts;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Saca de un comprobante (texto ya leído) los datos que sirven para revisarlo. Sin estado ni dependencias. */
public final class ReceiptParser {

    private ReceiptParser() {
    }

    /**
     * Número de cuenta visto en el comprobante. Los bancos suelen ocultar parte ("220XXX5261", "*** 1100"):
     * ahí solo hay principio y final. Si está completo, {@code full} trae el número entero.
     */
    public record AccountRef(String prefix, String suffix, String full, boolean destination) {

        boolean matches(String accountNumber) {
            String account = accountNumber.replaceAll("\\D", "");
            if (account.isEmpty()) {
                return false;
            }
            if (full != null) {
                return account.equals(full);
            }
            return account.startsWith(prefix) && account.endsWith(suffix);
        }

        String shown() {
            return full != null ? full : prefix + "XXX" + suffix;
        }
    }

    public record Parsed(Set<BigDecimal> amounts, Set<LocalDate> dates, List<AccountRef> accounts,
                         String number, boolean looksLikeReceipt, String plainText) {
    }

    private static final Pattern AMOUNT = Pattern.compile(
            "(?:\\$|\\busd\\b|(?:monto|valor|total|cantidad|importe)[^0-9\\n$]{0,20})\\s*\\$?\\s*"
                    + "(\\d{1,3}(?:[.,]\\d{3})+[.,]\\d{2}(?!\\d)|\\d{1,6}(?:[.,]\\d{1,2})?(?!\\d))");

    private static final String MONTHS = "ene|feb|mar|abr|may|jun|jul|ago|sep|set|oct|nov|dic";
    private static final Pattern DATE_WORDS = Pattern.compile(
            "(?<!\\d)(\\d{1,2})\\s*(?:de|/|-|\\.)?\\s*(" + MONTHS + ")[a-z]*\\.?\\s*(?:del|de|/|-|,)?\\s*(20\\d{2})");
    private static final Pattern DATE_MONTH_FIRST = Pattern.compile(
            "\\b(" + MONTHS + ")[a-z]*\\.?\\s+(\\d{1,2}),?\\s+(20\\d{2})");
    private static final Pattern DATE_DMY = Pattern.compile("(?<!\\d)(\\d{1,2})[/.-](\\d{1,2})[/.-](20\\d{2})(?!\\d)");
    private static final Pattern DATE_YMD = Pattern.compile("(?<!\\d)(20\\d{2})[/.-](\\d{1,2})[/.-](\\d{1,2})(?!\\d)");

    private static final Pattern MASKED = Pattern.compile(
            "(?<!\\d)(\\d{0,6}) ?(?:(?:[*•●·]|x){2,}[ \\-]?)+(\\d{3,8})(?!\\d)");
    private static final Pattern FULL = Pattern.compile("(?<![\\d.,/:$])\\d(?:[ \\-]?\\d){7,15}(?![\\d.,/:])");
    private static final Pattern SHORT_DESTINATION = Pattern.compile("(?<![\\d.,/:$])(\\d{4})(?![\\d.,/:])");

    private static final Pattern NUMBER_LABEL = Pattern.compile(
            "(?:comprobante|\\bno\\b\\.?|\\bnro\\b\\.?|\\bn[°º]\\.?|numero|transaccion|documento|referencia|secuencial)"
                    + "[^0-9]{0,25}?(\\d{6,20})(?!\\d)");

    private static final Pattern KEYWORDS = Pattern.compile(
            "transferencia|transferiste|deposito|comprobante|banco|cooperativa|cuenta|ahorros|corriente|transaccion|exitos");

    public static Parsed parse(String raw) {
        String text = normalize(raw);
        String[] lines = text.split("\n");

        Set<BigDecimal> amounts = new LinkedHashSet<>();
        Matcher m = AMOUNT.matcher(text);
        while (m.find()) {
            BigDecimal amount = toAmount(m.group(1));
            if (amount != null && amount.signum() > 0) {
                amounts.add(amount);
            }
        }

        String number = null;
        for (int i = 0; i < lines.length; i++) {
            // La etiqueta y su número a veces quedan en líneas distintas
            String pair = i + 1 < lines.length && lines[i + 1].matches("\\s*\\d{6,20}\\s*")
                    ? lines[i] + " " + lines[i + 1].trim()
                    : lines[i];
            if (pair.matches(".*(cuenta|ahorros|corriente|cedula|\\bruc\\b|telefono|celular|contacto).*")) {
                continue;
            }
            Matcher n = NUMBER_LABEL.matcher(pair);
            if (n.find() && (number == null || n.group(1).length() > number.length())) {
                number = n.group(1);
            }
        }

        boolean looksLike = !amounts.isEmpty() && KEYWORDS.matcher(text).find();
        return new Parsed(amounts, dates(text), accounts(lines, number), number, looksLike, text);
    }

    private static List<AccountRef> accounts(String[] lines, String receiptNumber) {
        Set<AccountRef> found = new LinkedHashSet<>();
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            boolean destination = isDestination(line) || (i > 0 && isDestination(lines[i - 1]));

            Matcher masked = MASKED.matcher(line);
            while (masked.find()) {
                found.add(new AccountRef(masked.group(1), masked.group(2), null, destination));
            }
            if (line.matches(".*(comprobante|transaccion|documento|referencia|secuencial|cedula|\\bruc\\b|telefono|celular).*")
                    || line.matches(".*\\bn(o|ro)\\b\\.? ?\\d.*")) {
                continue;
            }
            Matcher full = FULL.matcher(line);
            while (full.find()) {
                String digits = full.group().replaceAll("\\D", "");
                if (!digits.equals(receiptNumber)) {
                    found.add(new AccountRef("", "", digits, destination));
                }
            }
            // Cuando el lector no reconoce los asteriscos queda solo el final: "cuenta destino ... 1100"
            if (line.contains("destino")) {
                Matcher tail = SHORT_DESTINATION.matcher(line);
                while (tail.find()) {
                    found.add(new AccountRef("", tail.group(1), null, true));
                }
            }
        }
        return new ArrayList<>(found);
    }

    private static boolean isDestination(String line) {
        return line.matches(".*(destino|beneficiario|acreditad|a la cuenta|cuenta a acreditar).*");
    }

    private static Set<LocalDate> dates(String text) {
        Set<LocalDate> dates = new LinkedHashSet<>();
        Matcher m = DATE_WORDS.matcher(text);
        while (m.find()) {
            add(dates, m.group(3), month(m.group(2)), m.group(1));
        }
        m = DATE_MONTH_FIRST.matcher(text);
        while (m.find()) {
            add(dates, m.group(3), month(m.group(1)), m.group(2));
        }
        m = DATE_DMY.matcher(text);
        while (m.find()) {
            add(dates, m.group(3), Integer.parseInt(m.group(2)), m.group(1));
        }
        m = DATE_YMD.matcher(text);
        while (m.find()) {
            add(dates, m.group(1), Integer.parseInt(m.group(2)), m.group(3));
        }
        return dates;
    }

    private static void add(Set<LocalDate> dates, String year, int month, String day) {
        try {
            dates.add(LocalDate.of(Integer.parseInt(year), month, Integer.parseInt(day)));
        } catch (DateTimeException ignored) {
            // lectura imposible (p. ej. 45/13): se descarta
        }
    }

    private static int month(String name) {
        return switch (name) {
            case "ene" -> 1;
            case "feb" -> 2;
            case "mar" -> 3;
            case "abr" -> 4;
            case "may" -> 5;
            case "jun" -> 6;
            case "jul" -> 7;
            case "ago" -> 8;
            case "sep", "set" -> 9;
            case "oct" -> 10;
            case "nov" -> 11;
            default -> 12;
        };
    }

    /** "2,05", "80.00", "1.234,56" y "1,234.56": el último separador con 1 o 2 cifras es el decimal. */
    private static BigDecimal toAmount(String text) {
        int separator = Math.max(text.lastIndexOf('.'), text.lastIndexOf(','));
        boolean decimals = separator >= 0 && text.length() - separator - 1 <= 2;
        String whole = (decimals ? text.substring(0, separator) : text).replaceAll("[.,]", "");
        String cents = decimals ? text.substring(separator + 1) : "0";
        try {
            return new BigDecimal(whole + "." + cents).setScale(2);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Minúsculas, sin tildes, y la letra O entre cifras se toma como cero. */
    static String normalize(String raw) {
        String text = Normalizer.normalize(raw == null ? "" : raw, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[\\t\\x0B\\f\\r ]+", " ");
        return text.replaceAll("(?<=\\d)o(?=[\\dox])", "0").replaceAll("(?<![a-z])o(?=o?\\d{2})", "0");
    }
}
