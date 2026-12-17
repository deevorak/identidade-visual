package br.com.identidadevisual.service;

import br.com.identidadevisual.config.AgentProperties;
import br.com.identidadevisual.exception.ManualGenerationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Registro e persistencia local dos manuais de identidade visual em PDF gerados por sessao.
 */
@Component
public class ManualArtifactRegistry {

    private static final Logger log = LoggerFactory.getLogger(ManualArtifactRegistry.class);

    public record GeneratedManualMetadata(
            String artifactName,
            String brandName,
            String version,
            long sizeBytes,
            Path filePath,
            String downloadUrl,
            Instant generatedAt
    ) {
    }

    private final AgentProperties properties;
    private final Map<String, List<GeneratedManualMetadata>> bySession = new ConcurrentHashMap<>();

    public ManualArtifactRegistry(AgentProperties properties) {
        this.properties = properties;
    }

    public GeneratedManualMetadata saveAndRegister(
            String sessionId,
            String artifactName,
            String brandName,
            String version,
            byte[] fileBytes
    ) {
        String safeSession = sanitizeSegment(sessionId);
        Path sessionDir = Path.of(properties.storagePath(), safeSession);
        Path targetFile = resolveWithin(sessionDir, artifactName);

        try {
            Files.createDirectories(sessionDir);
            Files.write(targetFile, fileBytes);
        } catch (IOException ex) {
            Path fallbackDir = Path.of(
                    System.getProperty("java.io.tmpdir"),
                    "identidade-visual-manuals",
                    safeSession
            );
            Path fallbackFile = resolveWithin(fallbackDir, artifactName);
            log.warn("Sem permissao para gravar em {} ({}). Usando fallback temporario: {}",
                    sessionDir, ex.getMessage(), fallbackDir);
            try {
                Files.createDirectories(fallbackDir);
                Files.write(fallbackFile, fileBytes);
                targetFile = fallbackFile;
            } catch (IOException fallbackEx) {
                throw new ManualGenerationException(
                        "Falha ao persistir artefato em disco: " + fallbackEx.getMessage(), fallbackEx);
            }
        }

        String downloadUrl = "/api/v1/sessions/%s/manuals/%s".formatted(sessionId, artifactName);
        GeneratedManualMetadata metadata = new GeneratedManualMetadata(
                artifactName,
                brandName,
                version,
                fileBytes.length,
                targetFile,
                downloadUrl,
                Instant.now()
        );

        List<GeneratedManualMetadata> list = bySession.computeIfAbsent(sessionId, _ -> new CopyOnWriteArrayList<>());
        list.removeIf(item -> item.artifactName().equals(artifactName));
        list.add(metadata);
        return metadata;
    }

    public List<GeneratedManualMetadata> listBySession(String sessionId) {
        return List.copyOf(bySession.getOrDefault(sessionId, List.of()));
    }

    public Optional<GeneratedManualMetadata> find(String sessionId, String artifactName) {
        return bySession.getOrDefault(sessionId, List.of()).stream()
                .filter(m -> m.artifactName().equals(artifactName))
                .findFirst();
    }

    public void removeSession(String sessionId) {
        bySession.remove(sessionId);
    }

    private static String sanitizeSegment(String value) {
        if (value == null || value.isBlank()) {
            return "default-session";
        }
        return value.replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    private static Path resolveWithin(Path dir, String artifactName) {
        Path normalizedDir = dir.toAbsolutePath().normalize();
        Path targetFile = normalizedDir.resolve(artifactName).normalize();
        if (!targetFile.startsWith(normalizedDir)) {
            throw new IllegalArgumentException("Nome de artefato invalido: " + artifactName);
        }
        return targetFile;
    }
}
