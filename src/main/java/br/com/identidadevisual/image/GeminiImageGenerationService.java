package br.com.identidadevisual.image;

import br.com.identidadevisual.config.ImageGenerationProperties;
import br.com.identidadevisual.exception.ImageGenerationException;
import com.google.genai.Client;
import com.google.genai.types.Blob;
import com.google.genai.types.Candidate;
import com.google.genai.types.Content;
import com.google.genai.types.GenerateContentConfig;
import com.google.genai.types.GenerateContentResponse;
import com.google.genai.types.ImageConfig;
import com.google.genai.types.Part;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;

/**
 * Implementacao de geracao de imagens usando Google Gen AI SDK (Nano Banana 3).
 * O Client e inicializado sob demanda (lazy) para nao bloquear o startup ou testes sem API key.
 */
@Service
public class GeminiImageGenerationService implements BrandImageGenerator {

    private static final Logger log = LoggerFactory.getLogger(GeminiImageGenerationService.class);

    @FunctionalInterface
    interface ResponseInvoker {
        GenerateContentResponse invoke(String model, Content content, GenerateContentConfig config);
    }

    private final ImageGenerationProperties properties;
    private final MeterRegistry meterRegistry;
    private final Supplier<Client> clientSupplier;
    private final ResponseInvoker customInvoker;
    private final boolean customEnterpriseOrVertexMode;
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

    private volatile Client lazyClient;

    @Autowired
    public GeminiImageGenerationService(
            ImageGenerationProperties properties,
            MeterRegistry meterRegistry
    ) {
        this(properties, meterRegistry, GeminiImageGenerationService::createDefaultClient, null, false);
    }

    GeminiImageGenerationService(
            ImageGenerationProperties properties,
            MeterRegistry meterRegistry,
            ResponseInvoker customInvoker
    ) {
        this(properties, meterRegistry != null ? meterRegistry : new SimpleMeterRegistry(), () -> null, customInvoker, false);
    }

    GeminiImageGenerationService(
            ImageGenerationProperties properties,
            MeterRegistry meterRegistry,
            ResponseInvoker customInvoker,
            boolean enterpriseOrVertexMode
    ) {
        this(properties, meterRegistry != null ? meterRegistry : new SimpleMeterRegistry(), () -> null, customInvoker, enterpriseOrVertexMode);
    }

    private GeminiImageGenerationService(
            ImageGenerationProperties properties,
            MeterRegistry meterRegistry,
            Supplier<Client> clientSupplier,
            ResponseInvoker customInvoker,
            boolean customEnterpriseOrVertexMode
    ) {
        this.properties = properties;
        this.meterRegistry = meterRegistry != null ? meterRegistry : new SimpleMeterRegistry();
        this.clientSupplier = clientSupplier;
        this.customInvoker = customInvoker;
        this.customEnterpriseOrVertexMode = customEnterpriseOrVertexMode;
    }

    @Override
    public boolean isEnabled() {
        return properties.enabled();
    }

    @Override
    public String modelName() {
        return properties.model();
    }

    @Override
    public GeneratedImage generate(ImageGenerationRequest request) {
        if (request == null || request.assetType() == null) {
            throw new IllegalArgumentException("Requisicao de imagem invalida.");
        }
        if (!properties.enabled()) {
            throw new ImageGenerationException(
                    "Geracao de imagens esta desabilitada (app.image.enabled=false)."
            );
        }

        String aspectRatio = request.resolvedAspectRatio();
        String imageSize = ImageGenerationProperties.normalizeSize(
                request.imageSize() != null && !request.imageSize().isBlank()
                        ? request.imageSize()
                        : properties.defaultSize()
        );
        Content content = buildContent(request);

        Timer.Sample sample = Timer.start(meterRegistry);
        String outcome = "success";
        try {
            GenerateContentResponse response = CompletableFuture.supplyAsync(
                    () -> invokeModel(properties.model(), content, aspectRatio, imageSize),
                    executor
            ).get(properties.timeoutSeconds(), TimeUnit.SECONDS);

            GeneratedImage generated = extractGeneratedImage(response, properties.model());
            log.info("Imagem gerada via {}: type={} size={}x{} bytes={} mime={}",
                    properties.model(), request.assetType().code(),
                    generated.width(), generated.height(), generated.bytes().length, generated.mimeType());
            return generated;
        } catch (TimeoutException ex) {
            outcome = "timeout";
            throw new ImageGenerationException(
                    "Timeout ao gerar imagem (%s) com modelo %s apos %ds."
                            .formatted(request.assetType().code(), properties.model(), properties.timeoutSeconds()),
                    ex
            );
        } catch (ExecutionException ex) {
            outcome = "error";
            Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
            if (cause instanceof ImageGenerationException ige) {
                throw ige;
            }
            throw new ImageGenerationException(
                    "Falha ao gerar imagem (%s) com modelo %s: %s"
                            .formatted(request.assetType().code(), properties.model(), cause.getMessage()),
                    cause
            );
        } catch (InterruptedException ex) {
            outcome = "interrupted";
            Thread.currentThread().interrupt();
            throw new ImageGenerationException("Geracao de imagem interrompida.", ex);
        } catch (ImageGenerationException ex) {
            outcome = "error";
            throw ex;
        } catch (RuntimeException ex) {
            outcome = "error";
            throw new ImageGenerationException(
                    "Falha ao gerar imagem (%s) com modelo %s: %s"
                            .formatted(request.assetType().code(), properties.model(), ex.getMessage()),
                    ex
            );
        } finally {
            sample.stop(Timer.builder("identidade.image.generation.duration")
                    .tag("assetType", request.assetType().code())
                    .tag("model", properties.model())
                    .tag("outcome", outcome)
                    .register(meterRegistry));
        }
    }

    private GenerateContentResponse invokeModel(
            String model,
            Content content,
            String aspectRatio,
            String imageSize
    ) {
        if (customInvoker != null) {
            GenerateContentConfig config = buildGenerateContentConfig(
                    aspectRatio, imageSize, customEnterpriseOrVertexMode
            );
            return customInvoker.invoke(model, content, config);
        }
        Client client = getOrCreateClient();
        boolean enterpriseOrVertex = client.vertexAI() || client.enterprise();
        GenerateContentConfig config = buildGenerateContentConfig(aspectRatio, imageSize, enterpriseOrVertex);
        return client.models.generateContent(model, content, config);
    }

    static GenerateContentConfig buildGenerateContentConfig(
            String aspectRatio,
            String imageSize,
            boolean enterpriseOrVertexMode
    ) {
        ImageConfig.Builder imageConfigBuilder = ImageConfig.builder()
                .aspectRatio(aspectRatio)
                .imageSize(imageSize);
        if (enterpriseOrVertexMode) {
            imageConfigBuilder.outputMimeType("image/png");
        }
        return GenerateContentConfig.builder()
                .responseModalities("IMAGE", "TEXT")
                .imageConfig(imageConfigBuilder.build())
                .build();
    }

    private Client getOrCreateClient() {
        Client current = lazyClient;
        if (current != null) {
            return current;
        }
        synchronized (this) {
            if (lazyClient == null) {
                lazyClient = clientSupplier.get();
            }
            return lazyClient;
        }
    }

    private static Client createDefaultClient() {
        String useVertex = System.getenv("GOOGLE_GENAI_USE_VERTEXAI");
        if ("true".equalsIgnoreCase(useVertex)) {
            return new Client();
        }
        String geminiKey = System.getenv("GEMINI_API_KEY");
        if (geminiKey != null && !geminiKey.isBlank()) {
            return Client.builder().apiKey(geminiKey.trim()).build();
        }
        String googleKey = System.getenv("GOOGLE_API_KEY");
        if (googleKey != null && !googleKey.isBlank()) {
            return Client.builder().apiKey(googleKey.trim()).build();
        }
        return new Client();
    }

    private static Content buildContent(ImageGenerationRequest request) {
        if (request.hasReferenceImage()) {
            String refMime = (request.referenceMimeType() != null && !request.referenceMimeType().isBlank())
                    ? request.referenceMimeType()
                    : "image/png";
            return Content.fromParts(
                    Part.fromText(request.visualPrompt()),
                    Part.fromBytes(request.referenceImageBytes(), refMime)
            );
        }
        return Content.fromParts(Part.fromText(request.visualPrompt()));
    }

    static GeneratedImage extractGeneratedImage(GenerateContentResponse response, String modelUsed) {
        if (response == null) {
            throw new ImageGenerationException("Resposta vazia do modelo de imagem " + modelUsed + ".");
        }

        List<Part> parts = response.parts();
        if (parts == null || parts.isEmpty()) {
            Optional<List<Candidate>> candidates = response.candidates();
            if (candidates.isPresent() && !candidates.get().isEmpty()) {
                parts = candidates.get().get(0).content()
                        .flatMap(Content::parts)
                        .orElse(List.of());
            }
        }

        byte[] imageBytes = null;
        String mimeType = "image/png";
        StringBuilder notes = new StringBuilder();

        if (parts != null) {
            for (Part part : parts) {
                if (part.text().isPresent() && !part.text().get().isBlank()) {
                    if (!notes.isEmpty()) {
                        notes.append("\n");
                    }
                    notes.append(part.text().get().trim());
                }
                if (imageBytes == null && part.inlineData().isPresent()) {
                    Blob blob = part.inlineData().get();
                    if (blob.data().isPresent() && blob.data().get().length > 0) {
                        imageBytes = blob.data().get();
                        mimeType = blob.mimeType().filter(s -> !s.isBlank()).orElse("image/png");
                    }
                }
            }
        }

        if (imageBytes == null || imageBytes.length == 0) {
            String noteInfo = notes.isEmpty() ? "" : " Mensagem do modelo: " + notes;
            throw new ImageGenerationException(
                    "O modelo %s nao retornou dados de imagem na resposta.%s".formatted(modelUsed, noteInfo)
            );
        }

        return validateAndNormalizeImage(imageBytes, mimeType, modelUsed, notes.toString());
    }

    private static GeneratedImage validateAndNormalizeImage(
            byte[] rawBytes,
            String rawMimeType,
            String modelUsed,
            String textNotes
    ) {
        String normalizedMime = rawMimeType == null ? "image/png" : rawMimeType.trim().toLowerCase(Locale.ROOT);
        BufferedImage decoded;
        try {
            decoded = ImageIO.read(new ByteArrayInputStream(rawBytes));
        } catch (Exception ex) {
            throw new ImageGenerationException("Bytes retornados pelo modelo nao sao uma imagem valida: " + ex.getMessage(), ex);
        }

        if (decoded == null || decoded.getWidth() <= 0 || decoded.getHeight() <= 0) {
            throw new ImageGenerationException("Formato de imagem retornado pelo modelo nao pode ser decodificado (" + normalizedMime + ").");
        }

        byte[] finalBytes = rawBytes;
        String finalMime = normalizedMime;
        if (!"image/png".equals(normalizedMime)) {
            try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
                ImageIO.write(decoded, "png", out);
                finalBytes = out.toByteArray();
                finalMime = "image/png";
            } catch (Exception ex) {
                throw new ImageGenerationException("Falha ao converter imagem para PNG: " + ex.getMessage(), ex);
            }
        }

        return new GeneratedImage(
                finalBytes,
                finalMime,
                decoded.getWidth(),
                decoded.getHeight(),
                modelUsed,
                textNotes
        );
    }

    @PreDestroy
    public void shutdown() {
        executor.shutdownNow();
        Client current = lazyClient;
        if (current != null) {
            try {
                current.close();
            } catch (Exception ignored) {
            }
        }
    }
}
