package br.com.identidadevisual.pdf;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Validador deterministico pre-renderizacao para BrandManualSpec.
 * Verifica contraste minimo WCAG 2.1/2.2 dos pares principais e limites
 * de comprimento de texto para evitar cortes em caixas A4 paisagem.
 */
@Component
public class BrandManualSpecValidator {

    public record ValidationIssue(
            String severity,
            String category,
            String field,
            String message,
            String suggestion
    ) {
        public Map<String, String> toMap() {
            Map<String, String> map = new LinkedHashMap<>();
            map.put("severity", severity);
            map.put("category", category);
            map.put("field", field);
            map.put("message", message);
            map.put("suggestion", suggestion);
            return map;
        }
    }

    public record ValidationReport(
            boolean valid,
            int errorCount,
            int warningCount,
            Map<String, Double> contrastRatios,
            List<ValidationIssue> issues
    ) {
        public Map<String, Object> toMap() {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("valid", valid);
            map.put("errorCount", errorCount);
            map.put("warningCount", warningCount);
            map.put("contrastRatios", contrastRatios);
            map.put("issues", issues.stream().map(ValidationIssue::toMap).toList());
            return map;
        }
    }

    public ValidationReport validate(BrandManualSpec raw) {
        if (raw == null) {
            ValidationIssue nullIssue = new ValidationIssue(
                    "ERROR",
                    "SCHEMA",
                    "spec",
                    "Especificacao BrandManualSpec nao pode ser nula.",
                    "Envie um objeto JSON valido (ao menos {} para usar os fallbacks padrao)."
            );
            return new ValidationReport(false, 1, 0, Map.of(), List.of(nullIssue));
        }
        BrandManualSpec s = raw.resolved();

        List<ValidationIssue> issues = new ArrayList<>();
        Map<String, Double> ratios = new LinkedHashMap<>();

        checkPairContrast(issues, ratios, "textoLightSobreBgCanvasLight",
                "textoLight / bgCanvasLight", s.textoLight(), s.bgCanvasLight(), 4.5, true);
        checkPairContrast(issues, ratios, "textoDarkSobreBgCanvasDark",
                "textoDark / bgCanvasDark", s.textoDark(), s.bgCanvasDark(), 4.5, true);
        checkPairContrast(issues, ratios, "mutedLightSobreBgCanvasLight",
                "mutedLight / bgCanvasLight", s.mutedLight(), s.bgCanvasLight(), 4.5, false);
        checkPairContrast(issues, ratios, "mutedDarkSobreBgCanvasDark",
                "mutedDark / bgCanvasDark", s.mutedDark(), s.bgCanvasDark(), 4.5, false);

        checkAccentContrast(issues, ratios, "destaqueLightSobreBgCanvasLight",
                "destaqueLight / bgCanvasLight", s.destaqueLight(), s.bgCanvasLight());
        checkAccentContrast(issues, ratios, "destaqueDarkSobreBgCanvasDark",
                "destaqueDark / bgCanvasDark", s.destaqueDark(), s.bgCanvasDark());

        String ctaLightText = ColorMath.isLight(s.destaqueLight()) ? s.textoLight() : "#FFFFFF";
        String ctaDarkText = ColorMath.isLight(s.destaqueDark()) ? s.bgCanvasDark() : "#FFFFFF";
        checkPairContrast(issues, ratios, "ctaLightTextoSobreDestaqueLight",
                "ctaLightText / destaqueLight", ctaLightText, s.destaqueLight(), 4.5, true);
        checkPairContrast(issues, ratios, "ctaDarkTextoSobreDestaqueDark",
                "ctaDarkText / destaqueDark", ctaDarkText, s.destaqueDark(), 4.5, true);

        checkMaxLength(issues, "nomeMarca", s.nomeMarca(), 48);
        checkMaxLength(issues, "tagline", s.tagline(), 120);
        checkMaxLength(issues, "bigIdea", s.bigIdea(), 90);
        checkMaxLength(issues, "descricaoBigIdea", s.descricaoBigIdea(), 340);
        checkMaxLength(issues, "heroH1", s.heroH1(), 95);
        checkMaxLength(issues, "heroSubtitulo", s.heroSubtitulo(), 220);
        checkMaxLength(issues, "missao", s.missao(), 260);
        checkMaxLength(issues, "visao", s.visao(), 260);
        checkMaxLength(issues, "propostaValor", s.propostaValor(), 260);
        checkMaxLength(issues, "ctaPrimario", s.ctaPrimario(), 38);
        checkMaxLength(issues, "ctaSecundario", s.ctaSecundario(), 38);
        checkMaxLength(issues, "ogHeadline", s.ogHeadline(), 95);
        checkMaxLength(issues, "slide1Titulo", s.slide1Titulo(), 80);
        checkMaxLength(issues, "slide2Titulo", s.slide2Titulo(), 80);
        checkMaxLength(issues, "slide3Titulo", s.slide3Titulo(), 80);
        checkMaxLength(issues, "monogramaLetras", s.monogramaLetras(), 4);

        checkMaxItems(issues, "navLinks", s.navLinks(), 7);
        checkMaxItems(issues, "valores", s.valores(), 5);
        checkMaxItems(issues, "rotasSite", s.rotasSite(), 8);

        int errorCount = (int) issues.stream().filter(i -> "ERROR".equals(i.severity())).count();
        int warningCount = (int) issues.stream().filter(i -> "WARNING".equals(i.severity())).count();
        return new ValidationReport(errorCount == 0, errorCount, warningCount, ratios, List.copyOf(issues));
    }

    private static void checkPairContrast(
            List<ValidationIssue> issues,
            Map<String, Double> ratios,
            String metricKey,
            String fieldLabel,
            String fgHex,
            String bgHex,
            double minRatio,
            boolean errorOnFail
    ) {
        double ratio = ColorMath.contrastRatio(fgHex, bgHex);
        ratios.put(metricKey, ratio);
        if (ratio < minRatio) {
            String severity = errorOnFail ? "ERROR" : "WARNING";
            String recommended = ColorMath.ensureContrast(fgHex, bgHex, minRatio);
            issues.add(new ValidationIssue(
                    severity,
                    "WCAG_CONTRAST",
                    fieldLabel,
                    String.format(Locale.ROOT, "Contraste %s = %.2f:1 (abaixo do minimo %.1f:1 para WCAG AA).",
                            fieldLabel, ratio, minRatio),
                    String.format(Locale.ROOT, "Ajustar cor da frente %s para %s sobre %s.", fgHex, recommended, bgHex)
            ));
        }
    }

    private static void checkAccentContrast(
            List<ValidationIssue> issues,
            Map<String, Double> ratios,
            String metricKey,
            String fieldLabel,
            String accentHex,
            String canvasHex
    ) {
        double ratio = ColorMath.contrastRatio(accentHex, canvasHex);
        ratios.put(metricKey, ratio);
        if (ratio < 3.0) {
            String recommended = ColorMath.ensureContrast(accentHex, canvasHex, 4.5);
            issues.add(new ValidationIssue(
                    "ERROR",
                    "WCAG_CONTRAST",
                    fieldLabel,
                    String.format(Locale.ROOT, "Contraste %s = %.2f:1 (abaixo do minimo UI 3.0:1).", fieldLabel, ratio),
                    String.format(Locale.ROOT, "Ajustar destaque %s para %s sobre %s.", accentHex, recommended, canvasHex)
            ));
        } else if (ratio < 4.5) {
            String recommended = ColorMath.ensureContrast(accentHex, canvasHex, 4.5);
            issues.add(new ValidationIssue(
                    "WARNING",
                    "WCAG_CONTRAST",
                    fieldLabel,
                    String.format(Locale.ROOT, "Contraste %s = %.2f:1 (atende UI/Large >= 3.0:1, mas nao texto normal 4.5:1).", fieldLabel, ratio),
                    String.format(Locale.ROOT, "Para textos em destaque pequeno, ajustar para %s.", recommended)
            ));
        }
    }

    private static void checkMaxLength(List<ValidationIssue> issues, String field, String value, int maxChars) {
        if (value != null && value.length() > maxChars) {
            issues.add(new ValidationIssue(
                    "WARNING",
                    "LAYOUT_OVERFLOW",
                    field,
                    String.format(Locale.ROOT, "Campo '%s' possui %d caracteres (ideal <= %d para evitar corte em pagina A4 paisagem).",
                            field, value.length(), maxChars),
                    String.format(Locale.ROOT, "Resumir '%s' para no maximo %d caracteres.", field, maxChars)
            ));
        }
    }

    private static void checkMaxItems(List<ValidationIssue> issues, String field, List<?> items, int maxItems) {
        if (items != null && items.size() > maxItems) {
            issues.add(new ValidationIssue(
                    "WARNING",
                    "LAYOUT_OVERFLOW",
                    field,
                    String.format(Locale.ROOT, "Lista '%s' possui %d itens (ideal <= %d para caber na diagramacao sem truncamento).",
                            field, items.size(), maxItems),
                    String.format(Locale.ROOT, "Limitar '%s' a %d itens principais.", field, maxItems)
            ));
        }
    }
}
