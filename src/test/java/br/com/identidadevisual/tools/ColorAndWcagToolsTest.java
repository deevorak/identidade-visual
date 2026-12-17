package br.com.identidadevisual.tools;

import com.google.adk.tools.ToolContext;
import com.google.genai.types.Part;
import io.reactivex.rxjava3.core.Maybe;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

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

    @Test
    @SuppressWarnings("unchecked")
    void shouldGenerateHarmonicPaletteWithTonalScaleAndWcagSafeModes() {
        Map<String, Object> result = tools.gerarPaletaHarmonica("#14342B", "triade", "ambos");

        assertThat(result).containsEntry("status", "success");
        assertThat(result).containsEntry("esquema", "triade");

        Map<String, String> scale = (Map<String, String>) result.get("escalaTonal");
        assertThat(scale).containsKeys("50", "100", "500", "900", "950");

        Map<String, Object> lightPairs = (Map<String, Object>) result.get("paresLightMode");
        Map<String, Object> lightWcag = (Map<String, Object>) lightPairs.get("validacaoWcag");
        Map<String, Object> lightTextCheck = (Map<String, Object>) lightWcag.get("textoSobreCanvas");
        Map<String, Object> lightCtaCheck = (Map<String, Object>) lightWcag.get("textoBotaoSobreDestaque");
        assertThat(lightTextCheck).containsEntry("aprovadoAa", true);
        assertThat(lightCtaCheck).containsEntry("aprovadoAa", true);

        Map<String, Object> darkPairs = (Map<String, Object>) result.get("paresDarkMode");
        Map<String, Object> darkWcag = (Map<String, Object>) darkPairs.get("validacaoWcag");
        Map<String, Object> darkAccentCheck = (Map<String, Object>) darkWcag.get("destaqueSobreCanvas");
        assertThat(darkAccentCheck).containsEntry("aprovadoAa", true);
    }

    @Test
    @SuppressWarnings("unchecked")
    void shouldExtractDominantColorsFromPngAndSvgArtifacts() throws IOException {
        BufferedImage img = new BufferedImage(60, 40, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(0x06, 0x0D, 0x1A));
        g.fillRect(0, 0, 30, 40);
        g.setColor(new Color(0x38, 0xBD, 0xF8));
        g.fillRect(30, 0, 20, 40);
        g.setColor(new Color(0xF5, 0x9E, 0x0B));
        g.fillRect(50, 0, 10, 40);
        g.dispose();

        ByteArrayOutputStream pngBytes = new ByteArrayOutputStream();
        ImageIO.write(img, "png", pngBytes);

        ToolContext toolContext = mock(ToolContext.class);
        when(toolContext.loadArtifact("logo-cliente.png"))
                .thenReturn(Maybe.just(Part.fromBytes(pngBytes.toByteArray(), "image/png")));

        Map<String, Object> pngResult = tools.extrairPaletaDeImagem("logo-cliente.png", 5, toolContext);
        assertThat(pngResult).containsEntry("status", "success");
        assertThat(pngResult).containsEntry("tipoOrigem", "raster");
        List<Map<String, Object>> cores = (List<Map<String, Object>>) pngResult.get("cores");
        assertThat(cores)
                .extracting(m -> (String) m.get("hex"))
                .contains("#060D1A", "#38BDF8", "#F59E0B");

        String svg = "<svg xmlns=\"http://www.w3.org/2000/svg\"><rect fill=\"#1B2A4A\"/><circle fill=\"#D97706\"/></svg>";
        when(toolContext.loadArtifact("marca.svg"))
                .thenReturn(Maybe.just(Part.fromBytes(svg.getBytes(StandardCharsets.UTF_8), "image/svg+xml")));

        Map<String, Object> svgResult = tools.extrairPaletaDeImagem("marca.svg", 4, toolContext);
        assertThat(svgResult).containsEntry("status", "success");
        assertThat(svgResult).containsEntry("tipoOrigem", "svg");
        List<Map<String, Object>> svgCores = (List<Map<String, Object>>) svgResult.get("cores");
        assertThat(svgCores)
                .extracting(m -> (String) m.get("hex"))
                .containsExactlyInAnyOrder("#1B2A4A", "#D97706");
    }
}
