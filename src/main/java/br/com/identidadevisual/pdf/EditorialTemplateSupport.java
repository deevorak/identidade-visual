package br.com.identidadevisual.pdf;

import br.com.identidadevisual.exception.ManualGenerationException;
import org.springframework.core.io.ClassPathResource;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Suporte de templates e fragmentos XHTML compartilhados pelos capitulos do manual editorial.
 */
final class EditorialTemplateSupport {

    private static final Map<String, String> TEMPLATE_CACHE = new ConcurrentHashMap<>();

    private EditorialTemplateSupport() {
    }

    static String loadTemplate(String classpathLocation) {
        return TEMPLATE_CACHE.computeIfAbsent(classpathLocation, path -> {
            ClassPathResource resource = new ClassPathResource(path);
            try (InputStream in = resource.getInputStream()) {
                return new String(in.readAllBytes(), StandardCharsets.UTF_8);
            } catch (IOException ex) {
                throw new ManualGenerationException("Nao foi possivel carregar template: " + path, ex);
            }
        });
    }

    static String renderTemplate(String classpathLocation, Map<String, String> variables) {
        String rendered = loadTemplate(classpathLocation);
        for (Map.Entry<String, String> entry : variables.entrySet()) {
            String value = entry.getValue() != null ? entry.getValue() : "";
            rendered = rendered.replace("{{" + entry.getKey() + "}}", value);
        }
        return rendered;
    }

    static String chromeStart(
            BrandManualSpec s,
            String sectionTag,
            String title,
            String sub,
            boolean isLast
    ) {
        String cls = isLast ? "slide slide-last" : "slide";
        return """
                <div class="%s">
                    <div class="hdr">
                        <table class="hdr-table"><tr>
                            <td class="hdr-left">%s  ·  MANUAL DE IDENTIDADE VISUAL &amp; DIRETRIZES WEB</td>
                            <td class="hdr-right">%s</td>
                        </tr></table>
                    </div>
                    <h1 class="pg-title">%s</h1>
                    <p class="pg-sub">%s</p>
                """.formatted(
                cls,
                esc(s.nomeMarca().toUpperCase(Locale.ROOT)),
                esc(sectionTag),
                esc(title),
                esc(sub)
        );
    }

    static String chromeEnd(BrandManualSpec s, int pageNum) {
        return """
                    <div class="ftr">
                        <table class="ftr-table"><tr>
                            <td class="ftr-left">%s  |  %s  ·  Versão %s  ·  %s</td>
                            <td class="ftr-right">Página %02d / 16</td>
                        </tr></table>
                    </div>
                </div>
                """.formatted(esc(s.bigIdea()), esc(s.dominio()), esc(s.versao()), esc(s.data()), pageNum);
    }

    static String scaleSvg(String svg, int width, int height) {
        if (svg == null || svg.isBlank()) {
            return "";
        }
        String out = svg.replaceFirst("width=\"[^\"]*\"", "width=\"" + width + "\"")
                .replaceFirst("height=\"[^\"]*\"", "height=\"" + height + "\"");
        if (!out.contains("width=\"")) {
            out = out.replaceFirst("<svg", "<svg width=\"" + width + "\" height=\"" + height + "\"");
        }
        return out;
    }

    static String imgTag(String dataUri, String alt, String style) {
        if (!ResolvedBrandAssets.isAllowedDataUri(dataUri)) {
            return "";
        }
        return "<img src=\"%s\" alt=\"%s\" style=\"%s\"/>".formatted(dataUri, esc(alt), style);
    }

    static String renderSymbolWithGridOverlayDataUri(String symbolDataUri, String accentHex) {
        if (!ResolvedBrandAssets.isAllowedDataUri(symbolDataUri)) {
            return null;
        }
        try {
            int commaIdx = symbolDataUri.indexOf(',');
            if (commaIdx < 0) {
                return symbolDataUri;
            }
            byte[] rawBytes = Base64.getDecoder().decode(symbolDataUri.substring(commaIdx + 1));
            BufferedImage src = ImageIO.read(new ByteArrayInputStream(rawBytes));
            if (src == null) {
                return symbolDataUri;
            }
            int size = 320;
            BufferedImage canvas = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = canvas.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            double scale = Math.min((double) size / src.getWidth(), (double) size / src.getHeight());
            int drawW = (int) Math.round(src.getWidth() * scale);
            int drawH = (int) Math.round(src.getHeight() * scale);
            int drawX = (size - drawW) / 2;
            int drawY = (size - drawH) / 2;
            g.drawImage(src, drawX, drawY, drawW, drawH, null);

            g.setColor(new Color(148, 163, 184, 150));
            g.setStroke(new BasicStroke(1.2f));
            for (int i = 0; i <= 8; i++) {
                int pos = (int) Math.round(i * (size / 8.0));
                g.drawLine(pos, 0, pos, size);
                g.drawLine(0, pos, size, pos);
            }

            Color accent = decodeHexSafe(accentHex, new Color(56, 189, 248));
            g.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 210));
            g.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10.0f, new float[]{8.0f, 6.0f}, 0.0f));
            g.drawLine(size / 2, 0, size / 2, size);
            g.dispose();

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(canvas, "png", out);
            return ResolvedBrandAssets.toDataUri(out.toByteArray(), "image/png");
        } catch (Exception ex) {
            return symbolDataUri;
        }
    }

    private static Color decodeHexSafe(String hex, Color fallback) {
        if (hex == null || hex.isBlank()) {
            return fallback;
        }
        try {
            return Color.decode(ColorMath.normalizeHex(hex, "#38BDF8"));
        } catch (Exception ex) {
            return fallback;
        }
    }

    static <T> List<T> limit(List<T> items, int max) {
        if (items == null) {
            return List.of();
        }
        return items.size() <= max ? items : items.subList(0, max);
    }

    static String esc(String s) {
        return BrandArtifactsGenerator.escapeXml(s);
    }
}
