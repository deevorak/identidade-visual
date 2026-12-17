package br.com.identidadevisual.service;

import br.com.identidadevisual.config.AgentProperties;
import br.com.identidadevisual.exception.InvalidReferenceFileException;
import br.com.identidadevisual.service.ReferenceFileRegistry.ReferenceFileMetadata;
import com.google.adk.artifacts.BaseArtifactService;
import com.google.genai.types.Part;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Valida, sanitiza e persiste arquivos de referencia como artefatos do Google ADK,
 * convertendo-os para Parts multimodais (inlineData ou texto) compativeis com o Gemini.
 */
@Service
public class ReferenceFileService {

    private static final Set<String> BINARY_MIME_TYPES = Set.of(
            "image/png",
            "image/jpeg",
            "image/webp",
            "image/gif",
            "application/pdf"
    );

    private static final Set<String> TEXT_MIME_TYPES = Set.of(
            "image/svg+xml",
            "text/plain",
            "text/markdown",
            "text/css",
            "application/json"
    );

    private static final Map<String, String> EXTENSION_TO_MIME = Map.ofEntries(
            Map.entry(".png", "image/png"),
            Map.entry(".jpg", "image/jpeg"),
            Map.entry(".jpeg", "image/jpeg"),
            Map.entry(".webp", "image/webp"),
            Map.entry(".gif", "image/gif"),
            Map.entry(".pdf", "application/pdf"),
            Map.entry(".svg", "image/svg+xml"),
            Map.entry(".txt", "text/plain"),
            Map.entry(".md", "text/markdown"),
            Map.entry(".markdown", "text/markdown"),
            Map.entry(".css", "text/css"),
            Map.entry(".json", "application/json")
    );

    public record StoredReferenceFile(
            ReferenceFileMetadata metadata,
            Part modelPart
    ) {
    }

    private final AgentProperties properties;
    private final BaseArtifactService artifactService;
    private final ReferenceFileRegistry registry;

    public ReferenceFileService(
            AgentProperties properties,
            BaseArtifactService artifactService,
            ReferenceFileRegistry registry
    ) {
        this.properties = properties;
        this.artifactService = artifactService;
        this.registry = registry;
    }

    public List<StoredReferenceFile> storeReferenceFiles(
            String sessionId,
            String userId,
            List<MultipartFile> files,
            List<String> descriptions,
            boolean markAsDelivered
    ) {
        if (files == null || files.isEmpty()) {
            return List.of();
        }

        List<StoredReferenceFile> stored = new ArrayList<>();
        for (int i = 0; i < files.size(); i++) {
            MultipartFile file = files.get(i);
            if (file == null || file.isEmpty()) {
                throw new InvalidReferenceFileException("Arquivo de referencia vazio nao e permitido.");
            }
            if (file.getSize() > properties.maxFileSizeBytes()) {
                throw new InvalidReferenceFileException(
                        "Arquivo '%s' excede o tamanho maximo permitido de %d bytes."
                                .formatted(file.getOriginalFilename(), properties.maxFileSizeBytes())
                );
            }

            String sanitizedFilename = sanitizeFilename(file.getOriginalFilename());
            String mimeType = resolveMimeType(file.getContentType(), sanitizedFilename);
            String description = (descriptions != null && i < descriptions.size() && descriptions.get(i) != null)
                    ? descriptions.get(i).trim()
                    : "";

            byte[] bytes;
            try {
                bytes = file.getBytes();
            } catch (IOException ex) {
                throw new InvalidReferenceFileException(
                        "Nao foi possivel ler os bytes do arquivo '%s': %s"
                                .formatted(sanitizedFilename, ex.getMessage())
                );
            }

            String artifactName = buildArtifactName(sanitizedFilename);
            Part modelPart = toModelPart(artifactName, sanitizedFilename, mimeType, description, bytes);

            artifactService.saveArtifact(properties.appName(), userId, sessionId, artifactName, modelPart)
                    .blockingGet();

            ReferenceFileMetadata metadata = new ReferenceFileMetadata(
                    artifactName,
                    sanitizedFilename,
                    mimeType,
                    bytes.length,
                    description,
                    Instant.now(),
                    markAsDelivered
            );
            registry.register(sessionId, metadata);
            stored.add(new StoredReferenceFile(metadata, modelPart));
        }
        return stored;
    }

    public List<Part> consumePendingReferenceParts(String sessionId, String userId) {
        List<ReferenceFileMetadata> pending = registry.listPendingDelivery(sessionId);
        if (pending.isEmpty()) {
            return List.of();
        }

        List<Part> parts = new ArrayList<>();
        for (ReferenceFileMetadata meta : pending) {
            Part loaded = artifactService.loadArtifact(
                    properties.appName(), userId, sessionId, meta.artifactName()
            ).blockingGet();

            if (loaded != null) {
                parts.add(Part.fromText(buildReferenceContextHeader(meta)));
                parts.add(loaded);
            }
            meta.markDelivered();
        }
        return parts;
    }

    public List<ReferenceFileMetadata> listBySession(String sessionId) {
        return registry.listBySession(sessionId);
    }

    static String sanitizeFilename(String originalFilename) {
        if (originalFilename == null || originalFilename.isBlank()) {
            return "referencia.bin";
        }
        String baseName = originalFilename
                .replace('\\', '/')
                .substring(originalFilename.replace('\\', '/').lastIndexOf('/') + 1)
                .trim();

        String cleaned = baseName.replaceAll("[^a-zA-Z0-9._-]", "_");
        if (cleaned.isBlank() || cleaned.equals(".") || cleaned.equals("..")) {
            cleaned = "referencia.bin";
        }
        if (cleaned.length() > 100) {
            int dotIdx = cleaned.lastIndexOf('.');
            String ext = (dotIdx > 0 && dotIdx > cleaned.length() - 12) ? cleaned.substring(dotIdx) : "";
            cleaned = cleaned.substring(0, 100 - ext.length()) + ext;
        }
        return cleaned;
    }

    static String resolveMimeType(String contentType, String filename) {
        String normalizedContentType = normalizeContentType(contentType);
        if (BINARY_MIME_TYPES.contains(normalizedContentType) || TEXT_MIME_TYPES.contains(normalizedContentType)) {
            return normalizedContentType;
        }

        String lowerName = filename.toLowerCase(Locale.ROOT);
        int dotIdx = lowerName.lastIndexOf('.');
        if (dotIdx >= 0) {
            String ext = lowerName.substring(dotIdx);
            String mapped = EXTENSION_TO_MIME.get(ext);
            if (mapped != null) {
                return mapped;
            }
        }

        throw new InvalidReferenceFileException(
                "Tipo de arquivo nao suportado (%s / %s). Tipos aceitos: PNG, JPEG, WEBP, GIF, PDF, SVG, TXT, MD, CSS e JSON."
                        .formatted(normalizedContentType != null ? normalizedContentType : "desconhecido", filename)
        );
    }

    private static String normalizeContentType(String contentType) {
        if (contentType == null || contentType.isBlank()) {
            return null;
        }
        int semicolon = contentType.indexOf(';');
        String base = semicolon >= 0 ? contentType.substring(0, semicolon) : contentType;
        return base.trim().toLowerCase(Locale.ROOT);
    }

    private static String buildArtifactName(String sanitizedFilename) {
        String shortId = UUID.randomUUID().toString().substring(0, 8);
        return "ref_%s_%s".formatted(shortId, sanitizedFilename);
    }

    private static Part toModelPart(
            String artifactName,
            String originalFilename,
            String mimeType,
            String description,
            byte[] bytes
    ) {
        if (BINARY_MIME_TYPES.contains(mimeType)) {
            return Part.fromBytes(bytes, mimeType);
        }
        String textBody = new String(bytes, StandardCharsets.UTF_8);
        String formattedText = """
                [ARQUIVO DE REFERENCIA TEXTUAL]
                artifactName: %s
                arquivo: %s
                mimeType: %s
                descricao: %s
                --- CONTEUDO ---
                %s
                --- FIM DO ARQUIVO ---
                """.formatted(
                artifactName,
                originalFilename,
                mimeType,
                description.isBlank() ? "(nao informada)" : description,
                textBody
        );
        return Part.fromText(formattedText);
    }

    public static String buildReferenceContextHeader(ReferenceFileMetadata meta) {
        String desc = (meta.description() == null || meta.description().isBlank())
                ? "Sem descricao adicional"
                : meta.description();
        return "[Arquivo de referencia anexado -> artifactName: %s | arquivo: %s | tipo: %s | observacao: %s]"
                .formatted(meta.artifactName(), meta.originalFilename(), meta.mimeType(), desc);
    }
}
