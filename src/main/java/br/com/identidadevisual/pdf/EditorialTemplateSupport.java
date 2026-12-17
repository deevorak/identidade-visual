package br.com.identidadevisual.pdf;

import br.com.identidadevisual.exception.ManualGenerationException;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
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
