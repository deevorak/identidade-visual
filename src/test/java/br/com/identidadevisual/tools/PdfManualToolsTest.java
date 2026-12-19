package br.com.identidadevisual.tools;

import br.com.identidadevisual.config.AgentProperties;
import br.com.identidadevisual.pdf.BrandArtifactsGenerator;
import br.com.identidadevisual.pdf.EditorialBrandManualGenerator;
import br.com.identidadevisual.pdf.PdfManualGenerator;
import br.com.identidadevisual.service.ManualArtifactRegistry;
import com.google.adk.tools.ToolContext;
import com.google.genai.types.Part;
import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Maybe;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PdfManualToolsTest {

    @TempDir
    Path tempDir;

    @Test
    @SuppressWarnings("unchecked")
    void shouldExportPdfAndSixComplementaryArtifactsScopedToUserId() {
        BrandArtifactsGenerator artifactsGenerator = new BrandArtifactsGenerator();
        EditorialBrandManualGenerator editorialGenerator = new EditorialBrandManualGenerator(artifactsGenerator);
        PdfManualGenerator legacyGenerator = new PdfManualGenerator();
        AgentProperties props = new AgentProperties(
                "identidade-visual", "gemini-helium", "skills", tempDir.toString(), 1024 * 1024, 180L
        );
        ManualArtifactRegistry registry = new ManualArtifactRegistry(props);
        PdfManualTools tools = new PdfManualTools(legacyGenerator, editorialGenerator, artifactsGenerator, registry);

        ToolContext toolContext = mock(ToolContext.class);
        when(toolContext.sessionId()).thenReturn("sess-tools-1");
        when(toolContext.userId()).thenReturn("user-tools-1");
        when(toolContext.saveArtifact(anyString(), any(Part.class))).thenReturn(Completable.complete());

        String specJson = """
                {
                  "nomeMarca": "Brasa & Grao",
                  "versao": "1.0",
                  "modoPadrao": "light",
                  "primaria": "#14342B"
                }
                """;

        Map<String, Object> result = tools.gerarManualEditorial16PaginasPdf(specJson, toolContext);

        assertThat(result).containsEntry("status", "success");
        assertThat(result).containsEntry("pageCount", 16);
        assertThat(result).containsEntry("artifactName", "manual-identidade-visual-brasa-grao-v1-0.pdf");

        List<Map<String, Object>> complementary = (List<Map<String, Object>>) result.get("artefatosComplementares");
        assertThat(complementary).hasSize(8);
        assertThat(complementary)
                .extracting(m -> (String) m.get("artifactName"))
                .containsExactlyInAnyOrder(
                        "design-tokens-brasa-grao.css",
                        "design-tokens-brasa-grao.tokens.json",
                        "DESIGN-brasa-grao.md",
                        "logo-monograma-dark-brasa-grao.svg",
                        "logo-monograma-light-brasa-grao.svg",
                        "logo-horizontal-dark-brasa-grao.svg",
                        "logo-horizontal-light-brasa-grao.svg",
                        "logo-horizontal-mono-brasa-grao.svg"
                );

        assertThat(result).containsEntry(
                "downloadUrl",
                "/api/v1/sessions/sess-tools-1/manuals/manual-identidade-visual-brasa-grao-v1-0.pdf?userId=user-tools-1"
        );
        assertThat(result).containsEntry(
                "bundleDownloadUrl",
                "/api/v1/sessions/sess-tools-1/manuals/bundle.zip?userId=user-tools-1"
        );
        Map<String, Object> preValidation = (Map<String, Object>) result.get("validacaoPreRenderizacao");
        assertThat(preValidation).containsEntry("valid", true);

        assertThat(registry.listBySession("user-tools-1", "sess-tools-1")).hasSize(9);
        assertThat(registry.listBySession("outro-user", "sess-tools-1")).isEmpty();

        Map<String, Object> invalidSpecCheck = tools.validarEspecificacaoManual("""
                {
                  "nomeMarca": "Baixo Contraste",
                  "textoLight": "#CCCCCC",
                  "bgCanvasLight": "#FFFFFF"
                }
                """);
        assertThat(invalidSpecCheck).containsEntry("status", "success");
        assertThat(invalidSpecCheck).containsEntry("valid", false);
        assertThat((Integer) invalidSpecCheck.get("errorCount")).isGreaterThanOrEqualTo(1);
    }

    @Test
    void shouldEmbedOnlyCurrentUsersSessionVisualAssetsInManualPdf() throws Exception {
        BrandArtifactsGenerator artifactsGenerator = new BrandArtifactsGenerator();
        EditorialBrandManualGenerator editorialGenerator = new EditorialBrandManualGenerator(artifactsGenerator);
        PdfManualGenerator legacyGenerator = new PdfManualGenerator();
        AgentProperties props = new AgentProperties(
                "identidade-visual", "gemini-helium", "skills", tempDir.toString(), 1024 * 1024, 180L
        );
        ManualArtifactRegistry registry = new ManualArtifactRegistry(props);
        PdfManualTools tools = new PdfManualTools(legacyGenerator, editorialGenerator, artifactsGenerator, registry);

        byte[] pngBytes = createPng();
        registry.saveAndRegister("owner-user", "sess-assets", "logo-simbolo-dark-marca.png", "Marca", "1.0", pngBytes);
        registry.saveAndRegister("other-user", "sess-assets", "banner-og-secreto.png", "Outra", "1.0", pngBytes);

        ToolContext ownerContext = mock(ToolContext.class);
        when(ownerContext.sessionId()).thenReturn("sess-assets");
        when(ownerContext.userId()).thenReturn("owner-user");
        when(ownerContext.saveArtifact(anyString(), any(Part.class))).thenReturn(Completable.complete());
        when(ownerContext.loadArtifact(anyString())).thenReturn(Maybe.empty());

        String specJson = """
                {
                  "nomeMarca": "Marca",
                  "versao": "1.0",
                  "ativosVisuais": {
                    "logoSimboloDark": "logo-simbolo-dark-marca.png",
                    "bannerOg": "banner-og-secreto.png"
                  }
                }
                """;

        Map<String, Object> result = tools.gerarManualEditorial16PaginasPdf(specJson, ownerContext);
        assertThat(result).containsEntry("status", "success");
        assertThat(result).containsEntry("pageCount", 16);
        assertThat(result).containsEntry("ativosVisuaisEmbutidos", 1);
    }

    private static byte[] createPng() throws Exception {
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(Color.BLUE);
        g.fillRect(0, 0, 32, 32);
        g.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "png", out);
        return out.toByteArray();
    }
}
