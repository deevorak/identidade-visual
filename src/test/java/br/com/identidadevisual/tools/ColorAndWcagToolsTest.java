package br.com.identidadevisual.tools;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ColorAndWcagToolsTest {

    private final ColorAndWcagTools tools = new ColorAndWcagTools();

    @Test
    void shouldCalculateExactContrastForBlackOnWhite() {
        Map<String, Object> result = tools.analisarCorEContrasteWcag("#000000", "#FFFFFF");

        assertThat(result).containsEntry("status", "success");
        assertThat(result).containsEntry("razaoContraste", "21.00:1");
        assertThat(result).containsEntry("wcagAaTextoNormal", true);
        assertThat(result).containsEntry("wcagAaaTextoNormal", true);

        @SuppressWarnings("unchecked")
        Map<String, Object> texto = (Map<String, Object>) result.get("corTexto");
        assertThat(texto).containsEntry("hex", "#000000");
        assertThat(texto).containsEntry("rgb", "rgb(0, 0, 0)");
        assertThat(texto).containsEntry("cmyk", "C0 M0 Y0 K100");
    }

    @Test
    void shouldFlagLowContrastPairAsFailingWcagAa() {
        Map<String, Object> result = tools.analisarCorEContrasteWcag("#94A3B8", "#FFFFFF");

        assertThat(result).containsEntry("status", "success");
        assertThat((Double) result.get("razaoContrasteNumerica")).isLessThan(4.5);
        assertThat(result).containsEntry("wcagAaTextoNormal", false);
    }

    @Test
    void shouldReturnErrorForInvalidHexInput() {
        Map<String, Object> result = tools.analisarCorEContrasteWcag("azul", "#FFFFFF");

        assertThat(result).containsEntry("status", "error");
    }
}
