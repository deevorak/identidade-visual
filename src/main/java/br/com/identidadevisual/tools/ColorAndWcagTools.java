package br.com.identidadevisual.tools;

import br.com.identidadevisual.pdf.ColorMath;
import br.com.identidadevisual.pdf.ColorPaletteExtractor;
import br.com.identidadevisual.pdf.ColorPaletteExtractor.ExtractedColor;
import br.com.identidadevisual.pdf.ColorPaletteExtractor.ExtractionResult;
import com.google.adk.tools.Annotations.Schema;
import com.google.adk.tools.ToolContext;
import com.google.genai.types.Blob;
import com.google.genai.types.Part;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Ferramenta deterministica do Google ADK para conversao RGB/CMYK e calculo
 * matematico de razao de contraste WCAG 2.1.
 */
@Component
public class ColorAndWcagTools {

    private final MeterRegistry meterRegistry;

    public ColorAndWcagTools() {
        this(new SimpleMeterRegistry());
    }

    @Autowired
    public ColorAndWcagTools(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry != null ? meterRegistry : new SimpleMeterRegistry();
    }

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
            meterRegistry.counter("identidade.wcag.checks", "result", "error").increment();
            return Map.of(
                    "status", "error",
                    "message", "Formato hexadecimal invalido. Informe cores no padrao #RRGGBB ou #RGB."
            );
        }

        double roundedContrast = ColorMath.contrastRatio(normalizedText, normalizedBg);
        meterRegistry.counter("identidade.wcag.checks", "result", roundedContrast >= 4.5 ? "pass_aa" : "fail_aa").increment();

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

    @Schema(
            name = "extrairPaletaDeImagem",
            description = "Extrai deterministicamente os codigos HEX dominantes (com RGB, CMYK e contraste WCAG) de uma imagem ou SVG salvo nos artefatos da sessao."
    )
    public Map<String, Object> extrairPaletaDeImagem(
            @Schema(name = "artifactName", description = "Nome do artefato de imagem ou SVG na sessao (obtido via listarArquivosReferencia).")
            String artifactName,
            @Schema(name = "maxCores", description = "Quantidade maxima de cores dominantes entre 3 e 8 (padrao: 6).")
            Integer maxCores,
            ToolContext toolContext
    ) {
        if (artifactName == null || artifactName.isBlank() || toolContext == null) {
            meterRegistry.counter("identidade.palette.extractions", "result", "error").increment();
            return Map.of("status", "error", "message", "Informe o artifactName valido da sessao.");
        }
        try {
            Part part = toolContext.loadArtifact(artifactName).blockingGet();
            if (part == null || part.inlineData().isEmpty()) {
                meterRegistry.counter("identidade.palette.extractions", "result", "error").increment();
                return Map.of("status", "error", "message", "Artefato de imagem nao encontrado na sessao: " + artifactName);
            }
            Blob blob = part.inlineData().get();
            byte[] bytes = blob.data().orElse(null);
            String mimeType = blob.mimeType().orElse("");
            int targetColors = maxCores != null ? maxCores : 6;

            ExtractionResult extraction = ColorPaletteExtractor.extractFromBytes(bytes, mimeType, targetColors);
            List<Map<String, Object>> colors = extraction.colors().stream()
                    .map(ColorAndWcagTools::toExtractedColorMap)
                    .toList();

            meterRegistry.counter("identidade.palette.extractions", "result", "success").increment();

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("status", "success");
            result.put("artifactName", artifactName);
            result.put("tipoOrigem", extraction.sourceType());
            if (extraction.width() > 0 && extraction.height() > 0) {
                result.put("dimensoes", extraction.width() + "x" + extraction.height());
            }
            result.put("totalCoresExtraidas", colors.size());
            result.put("cores", colors);
            result.put("sugestaoPapel", suggestColorRoles(extraction.colors()));
            return result;
        } catch (Exception ex) {
            meterRegistry.counter("identidade.palette.extractions", "result", "error").increment();
            return Map.of(
                    "status", "error",
                    "artifactName", artifactName,
                    "message", "Falha ao extrair paleta da imagem: " + ex.getMessage()
            );
        }
    }

    @Schema(
            name = "gerarPaletaHarmonica",
            description = "Gera escala tonal (50 a 950), combinacoes harmonicas e pares WCAG AA/AAA para Light e Dark Mode a partir de uma cor ancora HEX."
    )
    public Map<String, Object> gerarPaletaHarmonica(
            @Schema(name = "corBaseHex", description = "Cor ancora em hexadecimal, ex: #14342B ou #0284C7")
            String corBaseHex,
            @Schema(name = "esquema", description = "Esquema harmonico: 'complementar', 'analoga', 'triade', 'split-complementar' ou 'monocromatica'")
            String esquema,
            @Schema(name = "modo", description = "Modo de aplicacao desejado: 'light', 'dark' ou 'ambos'")
            String modo
    ) {
        String normalizedBase = ColorMath.parseHex(corBaseHex);
        if (normalizedBase == null) {
            return Map.of("status", "error", "message", "Formato hexadecimal invalido para corBaseHex.");
        }

        String normalizedScheme = normalizeScheme(esquema);
        String normalizedMode = normalizeMode(modo);
        meterRegistry.counter("identidade.palette.harmonies", "scheme", normalizedScheme).increment();

        Map<String, String> scale = ColorMath.generateTonalScale(normalizedBase);
        String complementary = ColorMath.rotateHue(normalizedBase, 180.0);
        String analogous1 = ColorMath.rotateHue(normalizedBase, -30.0);
        String analogous2 = ColorMath.rotateHue(normalizedBase, 30.0);
        String triad1 = ColorMath.rotateHue(normalizedBase, 120.0);
        String triad2 = ColorMath.rotateHue(normalizedBase, 240.0);
        String split1 = ColorMath.rotateHue(normalizedBase, 150.0);
        String split2 = ColorMath.rotateHue(normalizedBase, 210.0);

        String primaryAccentSeed = switch (normalizedScheme) {
            case "analoga" -> analogous2;
            case "triade" -> triad1;
            case "split-complementar" -> split1;
            case "monocromatica" -> scale.get("600");
            default -> complementary;
        };
        String secondaryAccentSeed = switch (normalizedScheme) {
            case "analoga" -> analogous1;
            case "triade" -> triad2;
            case "split-complementar" -> split2;
            case "monocromatica" -> scale.get("400");
            default -> analogous2;
        };

        Map<String, Object> harmonias = new LinkedHashMap<>();
        harmonias.put("base", normalizedBase);
        harmonias.put("complementar", complementary);
        harmonias.put("analoga1", analogous1);
        harmonias.put("analoga2", analogous2);
        harmonias.put("triade1", triad1);
        harmonias.put("triade2", triad2);
        harmonias.put("splitComplementar1", split1);
        harmonias.put("splitComplementar2", split2);
        harmonias.put("destaqueSugerido", primaryAccentSeed);
        harmonias.put("destaqueSecundarioSugerido", secondaryAccentSeed);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("status", "success");
        result.put("corBase", buildColorBreakdown(normalizedBase));
        result.put("esquema", normalizedScheme);
        result.put("modo", normalizedMode);
        result.put("escalaTonal", scale);
        result.put("harmonias", harmonias);

        if ("light".equals(normalizedMode) || "ambos".equals(normalizedMode)) {
            result.put("paresLightMode", buildModePairs(false, primaryAccentSeed, secondaryAccentSeed));
        }
        if ("dark".equals(normalizedMode) || "ambos".equals(normalizedMode)) {
            result.put("paresDarkMode", buildModePairs(true, primaryAccentSeed, secondaryAccentSeed));
        }
        return result;
    }

    private static Map<String, Object> buildModePairs(boolean darkMode, String accentSeed, String secondarySeed) {
        String bgCanvas = darkMode ? "#060D1A" : "#F8FAFC";
        String bgSurface = darkMode ? "#0D1628" : "#FFFFFF";
        String texto = ColorMath.ensureContrast(darkMode ? "#F8FAFC" : "#0F172A", bgCanvas, 7.0);
        String textoSecundario = ColorMath.ensureContrast(darkMode ? "#CBD5E1" : "#475569", bgCanvas, 4.5);
        String destaque = ColorMath.ensureContrast(accentSeed, bgCanvas, 4.5);
        String destaqueSecundario = ColorMath.ensureContrast(secondarySeed, bgCanvas, 4.5);
        String textoBotaoCta = ColorMath.ensureContrast(ColorMath.isLight(destaque) ? "#0F172A" : "#FFFFFF", destaque, 4.5);

        Map<String, Object> modeMap = new LinkedHashMap<>();
        modeMap.put("bgCanvas", bgCanvas);
        modeMap.put("bgSurface", bgSurface);
        modeMap.put("texto", texto);
        modeMap.put("textoSecundario", textoSecundario);
        modeMap.put("destaque", destaque);
        modeMap.put("destaqueSecundario", destaqueSecundario);
        modeMap.put("textoBotaoCta", textoBotaoCta);
        modeMap.put("validacaoWcag", Map.of(
                "textoSobreCanvas", pairSummary(texto, bgCanvas),
                "textoSecundarioSobreCanvas", pairSummary(textoSecundario, bgCanvas),
                "destaqueSobreCanvas", pairSummary(destaque, bgCanvas),
                "textoBotaoSobreDestaque", pairSummary(textoBotaoCta, destaque)
        ));
        return modeMap;
    }

    private static Map<String, Object> pairSummary(String fgHex, String bgHex) {
        double ratio = ColorMath.contrastRatio(fgHex, bgHex);
        return Map.of(
                "razao", ratio,
                "razaoFormatada", String.format(Locale.ROOT, "%.2f:1", ratio),
                "nivel", ColorMath.wcagBadge(ratio),
                "aprovadoAa", ratio >= 4.5
        );
    }

    private static Map<String, Object> toExtractedColorMap(ExtractedColor c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("hex", c.hex());
        m.put("rgb", c.rgb());
        m.put("cmyk", c.cmyk());
        m.put("percentual", c.percentual());
        m.put("luminanciaRelativa", c.luminanciaRelativa());
        m.put("contrasteContraBranco", c.contrasteContraBranco());
        m.put("contrasteContraPreto", c.contrasteContraPreto());
        m.put("wcagContraBranco", c.wcagContraBranco());
        m.put("wcagContraPreto", c.wcagContraPreto());
        m.put("clara", c.clara());
        return m;
    }

    private static Map<String, String> suggestColorRoles(List<ExtractedColor> colors) {
        if (colors.isEmpty()) {
            return Map.of();
        }
        String darkest = colors.stream()
                .min(Comparator.comparingDouble(ExtractedColor::luminanciaRelativa))
                .map(ExtractedColor::hex)
                .orElse(colors.get(0).hex());
        String lightest = colors.stream()
                .max(Comparator.comparingDouble(ExtractedColor::luminanciaRelativa))
                .map(ExtractedColor::hex)
                .orElse(colors.get(0).hex());
        String mostVibrant = colors.stream()
                .max(Comparator.comparingDouble(c -> {
                    int[] rgb = ColorMath.toRgb(c.hex());
                    return ColorMath.rgbToHsl(rgb[0], rgb[1], rgb[2])[1];
                }))
                .map(ExtractedColor::hex)
                .orElse(colors.get(0).hex());

        Map<String, String> roles = new LinkedHashMap<>();
        roles.put("corDominante", colors.get(0).hex());
        roles.put("corMaisEscura", darkest);
        roles.put("corMaisClara", lightest);
        roles.put("corMaisVibrante", mostVibrant);
        return roles;
    }

    private static String normalizeScheme(String raw) {
        if (raw == null || raw.isBlank()) {
            return "complementar";
        }
        String clean = raw.trim().toLowerCase(Locale.ROOT);
        return switch (clean) {
            case "analoga", "analogous" -> "analoga";
            case "triade", "triadic" -> "triade";
            case "split-complementar", "split-complementary", "split" -> "split-complementar";
            case "monocromatica", "monochromatic" -> "monocromatica";
            default -> "complementar";
        };
    }

    private static String normalizeMode(String raw) {
        if (raw == null || raw.isBlank()) {
            return "ambos";
        }
        String clean = raw.trim().toLowerCase(Locale.ROOT);
        if (clean.equals("light") || clean.equals("claro")) {
            return "light";
        }
        if (clean.equals("dark") || clean.equals("escuro")) {
            return "dark";
        }
        return "ambos";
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
