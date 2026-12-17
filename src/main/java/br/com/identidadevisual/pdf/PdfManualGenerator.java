package br.com.identidadevisual.pdf;

import br.com.identidadevisual.exception.ManualGenerationException;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import com.openhtmltopdf.svgsupport.BatikSVGDrawer;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Attribute;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Entities;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Gera o arquivo PDF diagramado do Manual de Identidade Visual e Guia de Estilo Web
 * utilizando OpenHTMLtoPDF com suporte a SVG inline e sanitizacao XHTML via Jsoup.
 */
@Component
public class PdfManualGenerator {

    private static final Pattern HEX_PATTERN = Pattern.compile("^#?[0-9a-fA-F]{6}$");
    private static final Pattern SHORT_HEX_PATTERN = Pattern.compile("^#?[0-9a-fA-F]{3}$");
    private static final Pattern EXTERNAL_CSS_URL_PATTERN = Pattern.compile("url\\(\\s*['\"]?(?!#)", Pattern.CASE_INSENSITIVE);
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public record ManualPdfInput(
            String nomeMarca,
            String subtitulo,
            String versao,
            String corPrimariaHex,
            String corSecundariaHex,
            String corDestaqueHex,
            String corNeutraClaraHex,
            String corNeutraEscuraHex,
            String conteudoHtmlSecoes
    ) {
    }

    public byte[] generateManualPdf(ManualPdfInput input) {
        if (input == null) {
            throw new IllegalArgumentException("Dados de entrada do manual nao podem ser nulos.");
        }

        String nomeMarca = nonBlankOrDefault(input.nomeMarca(), "Marca");
        String subtitulo = nonBlankOrDefault(input.subtitulo(), "Manual de Identidade Visual e Diretrizes Web");
        String versao = nonBlankOrDefault(input.versao(), "1.0");
        String primaria = normalizeHex(input.corPrimariaHex(), "#1B2A4A");
        String secundaria = normalizeHex(input.corSecundariaHex(), "#334E68");
        String destaque = normalizeHex(input.corDestaqueHex(), "#D97706");
        String neutraClara = normalizeHex(input.corNeutraClaraHex(), "#F8FAFC");
        String neutraEscura = normalizeHex(input.corNeutraEscuraHex(), "#0F172A");

        String sanitizedBody = sanitizeToXhtml(input.conteudoHtmlSecoes());
        String xhtml = buildXhtmlDocument(
                nomeMarca,
                subtitulo,
                versao,
                primaria,
                secundaria,
                destaque,
                neutraClara,
                neutraEscura,
                sanitizedBody
        );

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.useFastMode();
            builder.useUriResolver((baseUri, uri) -> null);
            BundledFontsRegistrar.registerAll(builder);
            builder.useSVGDrawer(new BatikSVGDrawer());
            builder.withHtmlContent(xhtml, null);
            builder.toStream(out);
            builder.run();

            byte[] pdfBytes = out.toByteArray();
            if (pdfBytes.length < 5
                    || pdfBytes[0] != '%'
                    || pdfBytes[1] != 'P'
                    || pdfBytes[2] != 'D'
                    || pdfBytes[3] != 'F'
                    || pdfBytes[4] != '-') {
                throw new ManualGenerationException("Saida gerada nao possui assinatura PDF valida.", null);
            }
            return pdfBytes;
        } catch (ManualGenerationException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ManualGenerationException("Nao foi possivel renderizar o PDF do manual: " + ex.getMessage(), ex);
        }
    }

    String sanitizeToXhtml(String rawHtml) {
        String safeInput = (rawHtml == null || rawHtml.isBlank())
                ? "<section><h2>Manual de Identidade Visual</h2><p>Conteudo nao informado.</p></section>"
                : rawHtml;

        Document fragment = Jsoup.parseBodyFragment(safeInput);
        fragment.outputSettings()
                .syntax(Document.OutputSettings.Syntax.xml)
                .escapeMode(Entities.EscapeMode.xhtml)
                .charset(StandardCharsets.UTF_8)
                .prettyPrint(false);

        fragment.select("script, iframe, object, embed, foreignObject, color-profile, image, feImage, font, font-face, font-face-src, font-face-uri, link, base, meta").remove();
        for (Element el : fragment.getAllElements()) {
            for (Attribute attr : List.copyOf(el.attributes().asList())) {
                String key = attr.getKey().toLowerCase(Locale.ROOT);
                String val = attr.getValue() != null ? attr.getValue().trim() : "";
                String lowerVal = val.toLowerCase(Locale.ROOT);
                if (key.equals("xml:base") || key.endsWith(":base") || key.startsWith("on")) {
                    el.removeAttr(attr.getKey());
                } else if ((key.equals("href") || key.equals("src") || key.equals("xlink:href"))
                        && lowerVal.startsWith("javascript:")) {
                    el.removeAttr(attr.getKey());
                }
            }
        }
        for (Element el : fragment.select("img, svg, svg *")) {
            for (Attribute attr : List.copyOf(el.attributes().asList())) {
                String key = attr.getKey().toLowerCase(Locale.ROOT);
                String val = attr.getValue() != null ? attr.getValue().trim() : "";
                if ((key.equals("src") || key.equals("href") || key.equals("xlink:href")) && !val.startsWith("#")) {
                    el.removeAttr(attr.getKey());
                } else if (key.equals("style") && hasUnsafeCssValue(val)) {
                    el.removeAttr(attr.getKey());
                }
            }
        }
        return fragment.body().html();
    }

    private static boolean hasUnsafeCssValue(String css) {
        if (css == null || css.isBlank()) {
            return false;
        }
        String lower = css.toLowerCase(Locale.ROOT);
        return lower.contains("@import")
                || lower.contains("javascript:")
                || EXTERNAL_CSS_URL_PATTERN.matcher(css).find();
    }

    private String buildXhtmlDocument(
            String nomeMarca,
            String subtitulo,
            String versao,
            String primaria,
            String secundaria,
            String destaque,
            String neutraClara,
            String neutraEscura,
            String bodyXhtml
    ) {
        String escapedBrand = escapeXml(nomeMarca);
        String escapedSubtitle = escapeXml(subtitulo);
        String escapedVersion = escapeXml(versao);
        String today = LocalDate.now().format(DATE_FORMATTER);
        String coverTextColor = isLightColor(primaria) ? neutraEscura : "#FFFFFF";
        String coverMutedColor = isLightColor(primaria) ? secundaria : "#E2E8F0";

        String css = """
                @page {
                    size: A4 portrait;
                    margin: 22mm 18mm 20mm 18mm;
                    @top-left {
                        content: "%s";
                        font-family: "BrandBody", Roboto, Helvetica, Arial, sans-serif;
                        font-size: 8.5pt;
                        font-weight: bold;
                        color: %s;
                    }
                    @top-right {
                        content: "Manual de Identidade Visual e Web";
                        font-family: "BrandBody", Roboto, Helvetica, Arial, sans-serif;
                        font-size: 8pt;
                        color: #64748B;
                    }
                    @bottom-left {
                        content: "Versao %s • %s";
                        font-family: "BrandBody", Roboto, Helvetica, Arial, sans-serif;
                        font-size: 8pt;
                        color: #64748B;
                    }
                    @bottom-right {
                        content: "Pagina " counter(page) " de " counter(pages);
                        font-family: "BrandBody", Roboto, Helvetica, Arial, sans-serif;
                        font-size: 8pt;
                        color: #64748B;
                    }
                }
                @page :first {
                    margin: 0;
                    @top-left { content: none; }
                    @top-right { content: none; }
                    @bottom-left { content: none; }
                    @bottom-right { content: none; }
                }
                * {
                    box-sizing: border-box;
                }
                body {
                    margin: 0;
                    padding: 0;
                    font-family: "BrandBody", Roboto, Helvetica, Arial, sans-serif;
                    font-size: 10pt;
                    line-height: 1.52;
                    color: %s;
                    background-color: #FFFFFF;
                }
                .cover-page {
                    page-break-after: always;
                    width: 210mm;
                    height: 297mm;
                    background-color: %s;
                    color: %s;
                    padding: 28mm 22mm 24mm 22mm;
                    position: relative;
                }
                .cover-accent-bar {
                    width: 48mm;
                    height: 3.5mm;
                    background-color: %s;
                    margin-bottom: 18mm;
                }
                .cover-eyebrow {
                    font-size: 9.5pt;
                    letter-spacing: 2px;
                    text-transform: uppercase;
                    color: %s;
                    margin-bottom: 6mm;
                }
                .cover-title {
                    font-family: "BrandDisplaySans", Ubuntu, Helvetica, Arial, sans-serif;
                    font-size: 32pt;
                    font-weight: bold;
                    line-height: 1.12;
                    margin: 0 0 6mm 0;
                    color: %s;
                }
                .cover-subtitle {
                    font-size: 14pt;
                    line-height: 1.4;
                    color: %s;
                    margin: 0 0 24mm 0;
                    max-width: 150mm;
                }
                .cover-palette-strip {
                    margin-top: 20mm;
                    margin-bottom: 24mm;
                }
                .cover-chip {
                    display: inline-block;
                    width: 24mm;
                    height: 12mm;
                    margin-right: 4mm;
                    border: 1px solid rgba(255, 255, 255, 0.35);
                }
                .cover-meta {
                    margin-top: 38mm;
                    border-top: 1px solid rgba(255, 255, 255, 0.25);
                    padding-top: 8mm;
                    font-size: 9.5pt;
                    color: %s;
                }
                .cover-meta-table {
                    width: 100%%;
                    border-collapse: collapse;
                }
                .cover-meta-table td {
                    border: none;
                    padding: 2mm 0;
                    color: %s;
                    background: transparent;
                }
                .manual-content {
                    padding: 0;
                }
                .section-break {
                    page-break-before: always;
                }
                h1, h2 {
                    font-family: "BrandDisplaySans", Ubuntu, Helvetica, Arial, sans-serif;
                    color: %s;
                    margin-top: 10pt;
                    margin-bottom: 8pt;
                    line-height: 1.25;
                    page-break-after: avoid;
                }
                h1 {
                    font-size: 20pt;
                    border-bottom: 2px solid %s;
                    padding-bottom: 5pt;
                }
                h2 {
                    font-size: 15pt;
                    border-bottom: 1.5px solid %s;
                    padding-bottom: 4pt;
                }
                h3 {
                    font-size: 11.5pt;
                    color: %s;
                    margin-top: 12pt;
                    margin-bottom: 4pt;
                    page-break-after: avoid;
                }
                p {
                    margin: 0 0 8pt 0;
                }
                ul, ol {
                    margin: 0 0 10pt 0;
                    padding-left: 16pt;
                }
                li {
                    margin-bottom: 3pt;
                }
                table {
                    width: 100%%;
                    border-collapse: collapse;
                    margin: 10pt 0 14pt 0;
                    font-size: 9pt;
                    page-break-inside: avoid;
                }
                th {
                    background-color: %s;
                    color: #FFFFFF;
                    text-align: left;
                    padding: 6pt 8pt;
                    font-weight: bold;
                    border: 1px solid %s;
                }
                td {
                    padding: 6pt 8pt;
                    border: 1px solid #CBD5E1;
                    vertical-align: top;
                }
                tr:nth-child(even) td {
                    background-color: %s;
                }
                .swatch-row {
                    width: 100%%;
                    margin: 8pt 0 14pt 0;
                    page-break-inside: avoid;
                }
                .swatch-card {
                    display: inline-block;
                    vertical-align: top;
                    width: 31%%;
                    margin-right: 2%%;
                    margin-bottom: 10pt;
                    border: 1px solid #CBD5E1;
                    background-color: #FFFFFF;
                    page-break-inside: avoid;
                }
                .swatch-box {
                    height: 36pt;
                    width: 100%%;
                    border-bottom: 1px solid #E2E8F0;
                }
                .swatch-info {
                    padding: 6pt 8pt;
                    font-size: 8.5pt;
                    line-height: 1.35;
                }
                .callout {
                    background-color: %s;
                    border-left: 4px solid %s;
                    padding: 9pt 12pt;
                    margin: 10pt 0 12pt 0;
                    page-break-inside: avoid;
                }
                .token-block {
                    background-color: #0F172A;
                    color: #E2E8F0;
                    font-family: "BrandMono", "Courier New", Courier, monospace;
                    font-size: 8.5pt;
                    line-height: 1.45;
                    padding: 10pt 12pt;
                    margin: 8pt 0 14pt 0;
                    white-space: pre-wrap;
                    border-left: 4px solid %s;
                    page-break-inside: avoid;
                }
                pre, code {
                    font-family: "BrandMono", "Courier New", Courier, monospace;
                    font-size: 8.5pt;
                }
                .badge-pass {
                    display: inline-block;
                    background-color: #DCFCE7;
                    color: #166534;
                    border: 1px solid #86EFAC;
                    padding: 1pt 5pt;
                    font-size: 8pt;
                    font-weight: bold;
                }
                .badge-fail {
                    display: inline-block;
                    background-color: #FEE2E2;
                    color: #991B1B;
                    border: 1px solid #FCA5A5;
                    padding: 1pt 5pt;
                    font-size: 8pt;
                    font-weight: bold;
                }
                .dont-box {
                    border: 1.5px solid #DC2626;
                    background-color: #FEF2F2;
                    padding: 8pt 10pt;
                    margin: 8pt 0 12pt 0;
                    page-break-inside: avoid;
                }
                .svg-container {
                    border: 1px solid #E2E8F0;
                    background-color: #FFFFFF;
                    padding: 10pt;
                    margin: 8pt 0 14pt 0;
                    text-align: center;
                    page-break-inside: avoid;
                }
                """.formatted(
                escapedBrand, primaria,
                escapedVersion, today,
                neutraEscura,
                primaria, coverTextColor,
                destaque,
                coverMutedColor,
                coverTextColor,
                coverMutedColor,
                coverMutedColor,
                coverMutedColor,
                primaria, destaque, primaria, secundaria,
                primaria, primaria, neutraClara,
                neutraClara, destaque,
                destaque
        );

        return """
                <?xml version="1.0" encoding="UTF-8"?>
                <!DOCTYPE html PUBLIC "-//W3C//DTD XHTML 1.0 Strict//EN"
                  "http://www.w3.org/TR/xhtml1/DTD/xhtml1-strict.dtd">
                <html xmlns="http://www.w3.org/1999/xhtml" xml:lang="pt-BR" lang="pt-BR">
                <head>
                    <meta http-equiv="Content-Type" content="text/html; charset=UTF-8" />
                    <title>%s - Manual de Identidade Visual</title>
                    <style type="text/css">
                /*<![CDATA[*/
                %s
                /*]]>*/
                    </style>
                </head>
                <body>
                    <div class="cover-page">
                        <div class="cover-accent-bar"></div>
                        <div class="cover-eyebrow">Brand Guidelines &amp; Web Design System</div>
                        <h1 class="cover-title">%s</h1>
                        <p class="cover-subtitle">%s</p>
                        <div class="cover-palette-strip">
                            <span class="cover-chip" style="background-color: %s;"></span>
                            <span class="cover-chip" style="background-color: %s;"></span>
                            <span class="cover-chip" style="background-color: %s;"></span>
                            <span class="cover-chip" style="background-color: %s;"></span>
                            <span class="cover-chip" style="background-color: %s;"></span>
                        </div>
                        <div class="cover-meta">
                            <table class="cover-meta-table">
                                <tr>
                                    <td><strong>Documento:</strong> Manual de Identidade Visual e Diretrizes Web</td>
                                    <td style="text-align: right;"><strong>Versao:</strong> %s</td>
                                </tr>
                                <tr>
                                    <td><strong>Marca:</strong> %s</td>
                                    <td style="text-align: right;"><strong>Data:</strong> %s</td>
                                </tr>
                            </table>
                        </div>
                    </div>
                    <div class="manual-content">
                %s
                    </div>
                </body>
                </html>
                """.formatted(
                escapedBrand,
                css,
                escapedBrand,
                escapedSubtitle,
                primaria, secundaria, destaque, neutraClara, neutraEscura,
                escapedVersion,
                escapedBrand,
                today,
                bodyXhtml
        );
    }

    static String normalizeHex(String rawHex, String fallbackHex) {
        if (rawHex == null || rawHex.isBlank()) {
            return fallbackHex;
        }
        String trimmed = rawHex.trim();
        if (HEX_PATTERN.matcher(trimmed).matches()) {
            return (trimmed.startsWith("#") ? trimmed : "#" + trimmed).toUpperCase();
        }
        if (SHORT_HEX_PATTERN.matcher(trimmed).matches()) {
            String digits = trimmed.startsWith("#") ? trimmed.substring(1) : trimmed;
            return ("#" + digits.charAt(0) + digits.charAt(0)
                    + digits.charAt(1) + digits.charAt(1)
                    + digits.charAt(2) + digits.charAt(2)).toUpperCase();
        }
        return fallbackHex;
    }

    private static boolean isLightColor(String hex) {
        String clean = hex.startsWith("#") ? hex.substring(1) : hex;
        int r = Integer.parseInt(clean.substring(0, 2), 16);
        int g = Integer.parseInt(clean.substring(2, 4), 16);
        int b = Integer.parseInt(clean.substring(4, 6), 16);
        double luminance = (0.299 * r + 0.587 * g + 0.114 * b) / 255.0;
        return luminance > 0.62;
    }

    private static String nonBlankOrDefault(String value, String fallback) {
        return (value == null || value.isBlank()) ? fallback : value.trim();
    }

    private static String escapeXml(String input) {
        return input
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
