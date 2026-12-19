package br.com.identidadevisual.tools;

import br.com.identidadevisual.config.AgentProperties;
import br.com.identidadevisual.image.BrandAssetType;
import br.com.identidadevisual.image.BrandImageGenerator;
import br.com.identidadevisual.image.BrandImagePromptBuilder;
import br.com.identidadevisual.image.GeneratedImage;
import br.com.identidadevisual.image.ImageGenerationRequest;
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
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class BrandImageToolsTest {

    @TempDir
    Path tempDir;

    @Test
    @SuppressWarnings("unchecked")
    void shouldGenerateCompleteKitWithAnchorReferenceAndSixIndividualIcons() throws Exception {
        byte[] anchorPng = createPng(96, 96, new Color(0x06, 0x0D, 0x1A));
        byte[] otherPng = createPng(96, 96, new Color(0x38, 0xBD, 0xF8));
        List<ImageGenerationRequest> capturedRequests = new CopyOnWriteArrayList<>();

        BrandImageGenerator stubGenerator = new BrandImageGenerator() {
            @Override
            public GeneratedImage generate(ImageGenerationRequest request) {
                capturedRequests.add(request);
                byte[] bytes = request.assetType() == BrandAssetType.LOGO_SYMBOL_DARK ? anchorPng : otherPng;
                return new GeneratedImage(bytes, "image/png", 96, 96, "gemini-nano-banana-3", "ok");
            }

            @Override
            public boolean isEnabled() {
                return true;
            }

            @Override
            public String modelName() {
                return "gemini-nano-banana-3";
            }
        };

        AgentProperties props = new AgentProperties(
                "identidade-visual", "gemini-helium", "skills", tempDir.toString(), 1024 * 1024, 180L
        );
        ManualArtifactRegistry registry = new ManualArtifactRegistry(props);
        BrandImageTools tools = new BrandImageTools(stubGenerator, new BrandImagePromptBuilder(), registry);

        ToolContext toolContext = mock(ToolContext.class);
        when(toolContext.sessionId()).thenReturn("sess-img-1");
        when(toolContext.userId()).thenReturn("user-img-1");
        when(toolContext.saveArtifact(anyString(), any(Part.class))).thenReturn(Completable.complete());
        when(toolContext.loadArtifact(anyString())).thenReturn(Maybe.empty());

        Map<String, Object> result = tools.gerarKitVisualMarca(
                "Rocha Tech",
                "Engenharia de Precisao",
                "Geometric CR monogram",
                "Clean sans wordmark",
                "#060D1A, #38BDF8, #2DD4BF",
                "dark",
                "lineares 1.5px",
                "Agentes IA, Automacao, Sistemas, Seguranca, Metricas, WhatsApp",
                "Authentic engineering desk",
                "Executive OpenGraph banner",
                "Instagram 4:5 editorial cover",
                null,
                toolContext
        );

        assertThat(result).containsEntry("status", "success");
        assertThat(result).containsEntry("model", "gemini-nano-banana-3");
        // 1 simbolo dark + 1 simbolo light + 2 horizontais + 6 icones individuais + 1 direcao visual + 1 banner OG + 1 social post = 13
        assertThat(result).containsEntry("totalSolicitado", 13);
        assertThat(result).containsEntry("totalGerado", 13);

        // Primeiro request deve ser o simbolo ancora dark
        assertThat(capturedRequests.get(0).assetType()).isEqualTo(BrandAssetType.LOGO_SYMBOL_DARK);
        // Variacoes de logo devem receber os bytes do simbolo ancora como referencia
        assertThat(capturedRequests.stream()
                .filter(r -> r.assetType() == BrandAssetType.LOGO_SYMBOL_LIGHT
                        || r.assetType() == BrandAssetType.LOGO_HORIZONTAL_DARK
                        || r.assetType() == BrandAssetType.LOGO_HORIZONTAL_LIGHT)
                .allMatch(r -> r.hasReferenceImage() && r.referenceImageBytes().length == anchorPng.length))
                .isTrue();

        Map<String, Object> ativos = (Map<String, Object>) result.get("ativosVisuais");
        assertThat(ativos).containsEntry("logoSimboloDark", "logo-simbolo-dark-rocha-tech.png");
        assertThat(ativos).containsEntry("logoSimboloLight", "logo-simbolo-light-rocha-tech.png");
        assertThat(ativos).containsEntry("logoHorizontalDark", "logo-horizontal-dark-rocha-tech.png");
        assertThat(ativos).containsEntry("logoHorizontalLight", "logo-horizontal-light-rocha-tech.png");
        assertThat(ativos).containsEntry("direcaoVisual", "direcao-visual-rocha-tech.png");
        assertThat(ativos).containsEntry("bannerOg", "banner-og-rocha-tech.png");
        assertThat(ativos).containsEntry("socialPost", "social-post-rocha-tech.png");

        List<String> icones = (List<String>) ativos.get("icones");
        assertThat(icones).containsExactly(
                "icone-01-agentes-ia-rocha-tech.png",
                "icone-02-automacao-rocha-tech.png",
                "icone-03-sistemas-rocha-tech.png",
                "icone-04-seguranca-rocha-tech.png",
                "icone-05-metricas-rocha-tech.png",
                "icone-06-whatsapp-rocha-tech.png"
        );

        assertThat(registry.listBySession("user-img-1", "sess-img-1")).hasSize(13);
    }

    @Test
    @SuppressWarnings("unchecked")
    void shouldHandlePartialFailureAndSingleImageGenerationWithReference() throws Exception {
        byte[] validPng = createPng(64, 64, Color.CYAN);
        BrandImageGenerator partialStub = new BrandImageGenerator() {
            @Override
            public GeneratedImage generate(ImageGenerationRequest request) {
                if (request.assetType() == BrandAssetType.ICON && request.visualPrompt().contains("Agenda")) {
                    throw new RuntimeException("Falha simulada no icone Agenda");
                }
                return new GeneratedImage(validPng, "image/png", 64, 64, "gemini-nano-banana-3", "");
            }

            @Override
            public boolean isEnabled() {
                return true;
            }

            @Override
            public String modelName() {
                return "gemini-nano-banana-3";
            }
        };

        AgentProperties props = new AgentProperties(
                "identidade-visual", "gemini-helium", "skills", tempDir.toString(), 1024 * 1024, 180L
        );
        ManualArtifactRegistry registry = new ManualArtifactRegistry(props);
        BrandImageTools tools = new BrandImageTools(partialStub, new BrandImagePromptBuilder(), registry);

        ToolContext toolContext = mock(ToolContext.class);
        when(toolContext.sessionId()).thenReturn("sess-img-2");
        when(toolContext.userId()).thenReturn("user-img-2");
        when(toolContext.saveArtifact(anyString(), any(Part.class))).thenReturn(Completable.complete());
        when(toolContext.loadArtifact(anyString())).thenReturn(Maybe.empty());

        Map<String, Object> kit = tools.gerarKitVisualMarca(
                "Marca Parcial", "Clareza", "Simbolo", "Wordmark", "#0F172A", "light",
                "lineares", "Estrategia, Seguranca, Arquitetura, Agenda, Metricas, Conexao",
                "Visual", "Banner", null, null, toolContext
        );
        assertThat(kit).containsEntry("status", "partial");
        assertThat((List<?>) kit.get("falhas")).hasSize(1);
        assertThat(kit).containsEntry("totalGerado", 11);

        Map<String, Object> single = tools.gerarImagemMarca(
                "banner_hero",
                "Marca Parcial",
                "Hero banner limpo",
                "#0F172A, #38BDF8",
                "dark",
                "16:9",
                "1K",
                "principal",
                "logo-simbolo-dark-marca-parcial.png",
                toolContext
        );
        assertThat(single).containsEntry("status", "success");
        assertThat(single).containsEntry("artifactName", "banner-hero-principal-marca-parcial.png");
        assertThat(single).containsEntry("model", "gemini-nano-banana-3");
        assertThat((String) single.get("downloadUrl")).contains("userId=user-img-2");
    }

    private static byte[] createPng(int w, int h, Color color) throws Exception {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(color);
        g.fillRect(0, 0, w, h);
        g.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "png", out);
        return out.toByteArray();
    }
}
