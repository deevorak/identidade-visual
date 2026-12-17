package br.com.identidadevisual.pdf;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ColorMathTest {

    @Test
    void shouldNormalizeShortAndLongHexAndHandleFallbacks() {
        assertThat(ColorMath.parseHex("abc")).isEqualTo("#AABBCC");
        assertThat(ColorMath.parseHex("#0f766e")).isEqualTo("#0F766E");
        assertThat(ColorMath.parseHex("invalid")).isNull();
        assertThat(ColorMath.normalizeHex("zzz", "#1b2a4a")).isEqualTo("#1B2A4A");
        assertThat(ColorMath.normalizeHex("zzz", "also-bad")).isEqualTo("#000000");
    }

    @Test
    void shouldConvertRgbAndCmykAccurately() {
        assertThat(ColorMath.toRgb("#FF0000")).containsExactly(255, 0, 0);
        assertThat(ColorMath.toCmyk(0, 0, 0)).containsExactly(0, 0, 0, 100);
        assertThat(ColorMath.toCmyk(255, 255, 255)).containsExactly(0, 0, 0, 0);
        assertThat(ColorMath.formatCmykLabel("#FF0000")).isEqualTo("C0 M100 Y100 K0");
    }

    @Test
    void shouldEvaluateWcagThresholdsAndLuminance() {
        assertThat(ColorMath.contrastRatio("#000000", "#FFFFFF")).isEqualTo(21.0);
        assertThat(ColorMath.wcagBadge(7.0)).isEqualTo("AAA");
        assertThat(ColorMath.wcagBadge(4.5)).isEqualTo("AA");
        assertThat(ColorMath.wcagBadge(3.0)).isEqualTo("AA Large");
        assertThat(ColorMath.wcagBadge(2.9)).isEqualTo("Falha");
        assertThat(ColorMath.isLight("#F8FAFC")).isTrue();
        assertThat(ColorMath.isLight("#060D1A")).isFalse();
        // Verifica ponto proximo ao limiar sRGB 0.04045 sem erro numerico
        assertThat(ColorMath.relativeLuminance(new int[]{10, 10, 10})).isGreaterThan(0.0);
    }
}
