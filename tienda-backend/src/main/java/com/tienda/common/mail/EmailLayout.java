package com.tienda.common.mail;

import org.springframework.core.io.ClassPathResource;

/**
 * Diseño común de los correos de La Cuevita: cabecera negra con el logo, tarjeta blanca y pie.
 * Usa tablas y estilos en línea porque es lo único que respetan todos los programas de correo.
 * El logo viaja adjunto (cid:logo); si el programa bloquea las imágenes, se lee el texto alternativo.
 */
public final class EmailLayout {

    public static final ClassPathResource LOGO = new ClassPathResource("brand/logo-email.png");

    private EmailLayout() {
    }

    /**
     * @param preheader texto que se ve junto al asunto en la bandeja de entrada
     * @param body      HTML ya escapado del contenido de la tarjeta
     * @param footer    HTML ya escapado del pie
     */
    public static String page(String preheader, String body, String footer) {
        return "<div style=\"margin:0;padding:24px 10px;background:#f3f4f8;font-family:Arial,Helvetica,sans-serif;color:#14284b\">"
                + "<div style=\"display:none;max-height:0;overflow:hidden;opacity:0\">" + esc(preheader) + "</div>"
                + "<table role=\"presentation\" align=\"center\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" "
                + "style=\"max-width:600px;margin:0 auto;border-collapse:collapse\">"
                + "<tr><td align=\"center\" style=\"background:#000000;padding:18px 24px;border-radius:16px 16px 0 0;border-bottom:5px solid #ff4fa3\">"
                + "<img src=\"cid:logo\" alt=\"La Cuevita\" width=\"170\" "
                + "style=\"display:block;width:170px;height:auto;margin:0 auto;border:0;color:#ffffff;font-size:28px;font-weight:bold;font-style:italic\">"
                + "</td></tr>"
                + "<tr><td style=\"background:#ffffff;padding:30px 24px;border-radius:0 0 16px 16px\">" + body + "</td></tr>"
                + "<tr><td align=\"center\" style=\"padding:18px 12px;font-size:12px;line-height:1.6;color:#7a8ba3\">" + footer + "</td></tr>"
                + "</table></div>";
    }

    public static String title(String text) {
        return "<h1 style=\"margin:0 0 10px;font-size:23px;line-height:1.3;color:#14284b\">" + esc(text) + "</h1>";
    }

    /** Párrafo normal. Recibe HTML ya escapado. */
    public static String paragraph(String html) {
        return "<p style=\"margin:0 0 18px;font-size:15px;line-height:1.6;color:#4a5d78\">" + html + "</p>";
    }

    /** Botón principal, centrado. */
    public static String button(String url, String label, String color) {
        return "<div style=\"text-align:center;margin:26px 0 4px\"><a href=\"" + esc(url)
                + "\" style=\"display:inline-block;padding:14px 34px;background:" + color
                + ";color:#ffffff;font-weight:bold;font-size:15px;text-decoration:none;border-radius:999px\">"
                + esc(label) + "</a></div>";
    }

    /** El enlace escrito, por si el botón no funciona. */
    public static String fallbackLink(String url) {
        return "<p style=\"margin:12px 0 0;text-align:center;font-size:11px;line-height:1.5;color:#7a8ba3;word-break:break-all\">"
                + "Si el botón no funciona, copia este enlace en tu navegador:<br>" + esc(url) + "</p>";
    }

    public static String esc(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
