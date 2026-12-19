package br.com.identidadevisual.image;

import br.com.identidadevisual.config.ImageGenerationProperties;
import br.com.identidadevisual.exception.ImageGenerationException;
import com.google.genai.types.Candidate;
import com.google.genai.types.Content;
import com.google.genai.types.GenerateContentConfig;
import com.google.genai.types.GenerateContentResponse;
import com.google.genai.types.Part;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GeminiImageGenerationServiceTest {

    @Test
    void shouldRejectWhenImageGenerationIsDisabled() {
        ImageGenerationProperties props = new ImageGenerationProperties(
                "gemini-nano-banana-3", false, "1K", 30L
        );
        GeminiImageGenerationService service = new GeminiImageGenerationService(
                props, new SimpleMeterRegistry(), (model, content, config) -> null
        );

        assertThat(service.isEnabled()).isFalse();
        assertThat(service.modelName()).isEqualTo("gemini-nano-banana-3");
        assertThatThrownBy(() -> service.generate(new ImageGenerationRequest(
                BrandAssetType.ICON, "Marca", "Icone teste", "1:1", "1K", null, null
        )))
                .isInstanceOf(ImageGenerationException.class)
                .hasMessageContaining("desabilitada");
    }

    @Test
    void shouldInvokeNanoBanana3WithImageModalityAndValidateReturnedPng() throws Exception {
        byte[] samplePng = createPng(64, 64, new Color(0x38, 0xBD, 0xF8));
        AtomicReference<String> capturedModel = new AtomicReference<>();
        AtomicReference<GenerateContentConfig> capturedConfig = new AtomicReference<>();
        AtomicReference<Content> capturedContent = new AtomicReference<>();

        GenerateContentResponse mockResponse = GenerateContentResponse.builder()
                .candidates(List.of(
                        Candidate.builder()
                                .content(Content.builder()
                                        .role("model")
                                        .parts(List.of(
                                                Part.fromText("Logo gerado em alta precisao."),
                                                Part.fromBytes(samplePng, "image/png")
                                        ))
                                        .build())
                                .build()
                ))
                .build();

        ImageGenerationProperties props = new ImageGenerationProperties(
                "gemini-nano-banana-3", true, "2K", 30L
        );
        SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();
        GeminiImageGenerationService service = new GeminiImageGenerationService(
                props,
                meterRegistry,
                (model, content, config) -> {
                    capturedModel.set(model);
                    capturedContent.set(content);
                    capturedConfig.set(config);
                    return mockResponse;
                }
        );

        byte[] refPng = createPng(32, 32, Color.DARK_GRAY);
        GeneratedImage result = service.generate(new ImageGenerationRequest(
                BrandAssetType.LOGO_SYMBOL_LIGHT,
                "Rocha Tech",
                "Minimal geometric CR symbol",
                "1:1",
                null,
                refPng,
                "image/png"
        ));

        assertThat(capturedModel.get()).isEqualTo("gemini-nano-banana-3");
        assertThat(capturedConfig.get().responseModalities()).isPresent();
        assertThat(capturedConfig.get().responseModalities().get()).containsExactly("IMAGE", "TEXT");
        assertThat(capturedConfig.get().imageConfig()).isPresent();
        assertThat(capturedConfig.get().imageConfig().get().aspectRatio()).contains("1:1");
        assertThat(capturedConfig.get().imageConfig().get().imageSize()).contains("2K");
        assertThat(capturedConfig.get().imageConfig().get().outputMimeType()).isEmpty();
        assertThat(capturedContent.get().parts().orElse(List.of())).hasSize(2);

        assertThat(result.width()).isEqualTo(64);
        assertThat(result.height()).isEqualTo(64);
        assertThat(result.mimeType()).isEqualTo("image/png");
        assertThat(result.modelUsed()).isEqualTo("gemini-nano-banana-3");
        assertThat(result.textNotes()).contains("Logo gerado em alta precisao");
        assertThat(meterRegistry.timer("identidade.image.generation.duration",
                "assetType", "logo_simbolo_light",
                "model", "gemini-nano-banana-3",
                "outcome", "success").count()).isEqualTo(1L);
    }

    @Test
    void shouldFailCleanlyWhenResponseHasNoImageData() {
        GenerateContentResponse textOnlyResponse = GenerateContentResponse.builder()
                .candidates(List.of(
                        Candidate.builder()
                                .content(Content.fromParts(Part.fromText("Nao consegui gerar.")))
                                .build()
                ))
                .build();

        ImageGenerationProperties props = new ImageGenerationProperties(
                "gemini-nano-banana-3", true, "1K", 30L
        );
        GeminiImageGenerationService service = new GeminiImageGenerationService(
                props, new SimpleMeterRegistry(), (model, content, config) -> textOnlyResponse
        );

        assertThatThrownBy(() -> service.generate(new ImageGenerationRequest(
                BrandAssetType.BANNER_OG, "Marca", "Banner", "16:9", "1K", null, null
        )))
                .isInstanceOf(ImageGenerationException.class)
                .hasMessageContaining("nao retornou dados de imagem");
    }

    @Test
    void shouldIncludeOutputMimeTypeInEnterpriseOrVertexMode() throws Exception {
        byte[] samplePng = createPng(32, 32, Color.BLUE);
        AtomicReference<GenerateContentConfig> capturedConfig = new AtomicReference<>();

        GenerateContentResponse mockResponse = GenerateContentResponse.builder()
                .candidates(List.of(
                        Candidate.builder()
                                .content(Content.fromParts(Part.fromBytes(samplePng, "image/png")))
                                .build()
                ))
                .build();

        ImageGenerationProperties props = new ImageGenerationProperties(
                "gemini-nano-banana-3", true, "1K", 30L
        );
        GeminiImageGenerationService service = new GeminiImageGenerationService(
                props,
                new SimpleMeterRegistry(),
                (model, content, config) -> {
                    capturedConfig.set(config);
                    return mockResponse;
                },
                true
        );

        GeneratedImage result = service.generate(new ImageGenerationRequest(
                BrandAssetType.ICON, "Marca", "Icone", "1:1", "1K", null, null
        ));

        assertThat(capturedConfig.get().imageConfig()).isPresent();
        assertThat(capturedConfig.get().imageConfig().get().outputMimeType()).contains("image/png");
        assertThat(result.mimeType()).isEqualTo("image/png");
    }

    @Test
    void shouldConvertJpegReturnedByDeveloperApiToPng() throws Exception {
        byte[] sampleJpeg = createJpeg(40, 40, new Color(0x0F, 0x76, 0x6E));
        GenerateContentResponse mockResponse = GenerateContentResponse.builder()
                .candidates(List.of(
                        Candidate.builder()
                                .content(Content.fromParts(Part.fromBytes(sampleJpeg, "image/jpeg")))
                                .build()
                ))
                .build();

        ImageGenerationProperties props = new ImageGenerationProperties(
                "gemini-nano-banana-3", true, "1K", 30L
        );
        GeminiImageGenerationService service = new GeminiImageGenerationService(
                props, new SimpleMeterRegistry(), (model, content, config) -> mockResponse
        );

        GeneratedImage result = service.generate(new ImageGenerationRequest(
                BrandAssetType.BANNER_OG, "Marca", "Banner", "16:9", "1K", null, null
        ));

        assertThat(result.mimeType()).isEqualTo("image/png");
        assertThat(result.width()).isEqualTo(40);
        assertThat(result.height()).isEqualTo(40);
        assertThat(result.bytes()).startsWith((byte) 0x89, (byte) 'P', (byte) 'N', (byte) 'G');
    }

    private static byte[] createJpeg(int w, int h, Color color) throws Exception {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(color);
        g.fillRect(0, 0, w, h);
        g.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "jpg", out);
        return out.toByteArray();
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
