package br.com.identidadevisual.tools;

import br.com.identidadevisual.pdf.ColorMath;
import com.google.adk.tools.Annotations.Schema;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Ferramenta deterministica do Google ADK para conversao RGB/CMYK e calculo
 * matematico de razao de contraste WCAG 2.1.
 */
@Component
public class ColorAndWcagTools {

    @Schema(
            name = "analisarCorEContrasteWcag",
            description = "Calcula conversoes exatas HEX/RGB/CMYK para duas cores e a razao de contraste WCAG 2.1 entre texto e fundo."
    )
    public Map<String, Object> analisarCorEContrasteWcag(
            @Schema(name = "corTextoHex", description = "Cor do texto ou elemento em hexadecimal, ex: #FFFFFF ou #1B2A4A")
            String corTextoHex,
            @Schema(name = "corFundoHex", description = "Cor de fundo em hexadecimal, ex: #1B2A4A ou #F8FAFC")
            String corFundoHex
    ) {
        String normalizedText = ColorMath.parseHex(corTextoHex);
        String normalizedBg = ColorMath.parseHex(corFundoHex);

        if (normalizedText == null || normalizedBg == null) {
            return Map.of(
                    "status", "error",
                    "message", "Formato hexadecimal invalido. Informe cores no padrao #RRGGBB ou #RGB."
            );
        }

        double roundedContrast = ColorMath.contrastRatio(normalizedText, normalizedBg);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("status", "success");
        result.put("corTexto", buildColorBreakdown(normalizedText));
        result.put("corFundo", buildColorBreakdown(normalizedBg));
        result.put("razaoContraste", String.format(Locale.ROOT, "%.2f:1", roundedContrast));
        result.put("razaoContrasteNumerica", roundedContrast);
        result.put("wcagAaTextoNormal", roundedContrast >= 4.5);
        result.put("wcagAaTextoGrandeOuUi", roundedContrast >= 3.0);
        result.put("wcagAaaTextoNormal", roundedContrast >= 7.0);
        result.put("wcagAaaTextoGrande", roundedContrast >= 4.5);
        return result;
    }

    private static Map<String, Object> buildColorBreakdown(String hex) {
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("hex", hex);
        info.put("rgb", ColorMath.formatRgbCss(hex));
        info.put("cmyk", ColorMath.formatCmykLabel(hex));
        return info;
    }

    static String parseHex(String rawHex) {
        return ColorMath.parseHex(rawHex);
    }

    static int[] toRgb(String normalizedHex) {
        return ColorMath.toRgb(normalizedHex);
    }

    static int[] toCmyk(int r, int g, int b) {
        return ColorMath.toCmyk(r, g, b);
    }

    static double relativeLuminance(int[] rgb) {
        return ColorMath.relativeLuminance(rgb);
    }
}
