package br.com.identidadevisual.pdf;

import br.com.identidadevisual.pdf.BrandManualSpecValidator.ValidationReport;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BrandManualSpecValidatorTest {

    private final BrandManualSpecValidator validator = new BrandManualSpecValidator();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void shouldPassDefaultResolvedSpecWithZeroErrors() throws Exception {
        BrandManualSpec spec = objectMapper.readValue("""
                {
                  "nomeMarca": "Rocha Tecnologia",
                  "subtitulo": "Manual Oficial",
                  "versao": "1.0",
                  "tagline": "Engenharia de software com precisão.",
                  "modoPadrao": "dark",
                  "estiloDisplay": "sans",
                  "raioBordaPx": 0,
                  "bigIdea": "Precisão Modular",
                  "primaria": "#060D1A",
                  "secundaria": "#334155",
                  "destaqueLight": "#0369A1",
                  "destaqueDark": "#38BDF8",
                  "accentSecundarioLight": "#0F766E",
                  "accentSecundarioDark": "#2DD4BF",
                  "bgCanvasLight": "#F8FAFC",
                  "bgSurfaceLight": "#FFFFFF",
                  "bgCanvasDark": "#060D1A",
                  "bgSurfaceDark": "#0D1628",
                  "bgCardDark": "#132038",
                  "textoLight": "#0F172A",
                  "textoDark": "#F8FAFC",
                  "mutedLight": "#475569",
                  "mutedDark": "#CBD5E1",
                  "navLinks": ["Início", "Soluções", "Contato"]
                }
                """, BrandManualSpec.class);

        ValidationReport report = validator.validate(spec);

        assertThat(report.valid()).isTrue();
        assertThat(report.errorCount()).isZero();
        assertThat(report.contrastRatios())
                .containsKeys("textoLightSobreBgCanvasLight", "textoDarkSobreBgCanvasDark");
    }

    @Test
    void shouldFlagLowContrastPairsAsErrorsAndSuggestAccessibleHex() throws Exception {
        BrandManualSpec lowContrast = objectMapper.readValue("""
                {
                  "nomeMarca": "Marca Teste",
                  "modoPadrao": "light",
                  "primaria": "#14342B",
                  "secundaria": "#465550",
                  "destaqueLight": "#FEF08A",
                  "destaqueDark": "#D68E64",
                  "bgCanvasLight": "#FFFFFF",
                  "bgSurfaceLight": "#F1F5F9",
                  "bgCanvasDark": "#060D1A",
                  "bgSurfaceDark": "#0D1628",
                  "bgCardDark": "#132038",
                  "textoLight": "#E2E8F0",
                  "textoDark": "#1E293B"
                }
                """, BrandManualSpec.class);

        ValidationReport report = validator.validate(lowContrast);

        assertThat(report.valid()).isFalse();
        assertThat(report.errorCount()).isGreaterThanOrEqualTo(2);
        assertThat(report.issues())
                .filteredOn(issue -> "ERROR".equals(issue.severity()))
                .allSatisfy(issue -> {
                    assertThat(issue.category()).isEqualTo("WCAG_CONTRAST");
                    assertThat(issue.suggestion()).contains("#");
                });
    }

    @Test
    void shouldWarnWhenFieldsExceedLandscapeLayoutLimits() throws Exception {
        String hugeTitle = "Título muito longo que certamente ultrapassa o limite confortável da caixa editorial em A4 paisagem " + "X".repeat(30);
        BrandManualSpec longFields = objectMapper.readValue(objectMapper.writeValueAsString(java.util.Map.of(
                "nomeMarca", "Marca Extensa",
                "tagline", hugeTitle,
                "bigIdea", hugeTitle,
                "heroH1", hugeTitle,
                "monogramaLetras", "ABCDE",
                "navLinks", java.util.List.of("1", "2", "3", "4", "5", "6", "7", "8")
        )), BrandManualSpec.class);

        ValidationReport report = validator.validate(longFields);

        assertThat(report.valid()).isTrue();
        assertThat(report.warningCount()).isGreaterThanOrEqualTo(5);
        assertThat(report.issues())
                .filteredOn(i -> "LAYOUT_OVERFLOW".equals(i.category()))
                .extracting(BrandManualSpecValidator.ValidationIssue::field)
                .contains("tagline", "heroH1", "monogramaLetras", "navLinks");
    }
}
