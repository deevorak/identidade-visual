package br.com.identidadevisual.service;

import br.com.identidadevisual.config.AgentProperties;
import br.com.identidadevisual.exception.ManualGenerationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Stream;

/**
 * Registro e persistencia local dos manuais de identidade visual em PDF gerados por sessao.
 */
@Component
public class ManualArtifactRegistry {

    private static final Logger log = LoggerFactory.getLogger(ManualArtifactRegistry.class);

    private record SessionKey(String userId, String sessionId) {
    }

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
    private final Map<SessionKey, List<GeneratedManualMetadata>> bySession = new ConcurrentHashMap<>();

    public ManualArtifactRegistry(AgentProperties properties) {
        this.properties = properties;
    }

    public GeneratedManualMetadata saveAndRegister(
            String userId,
            String sessionId,
            String artifactName,
            String brandName,
            String version,
            byte[] fileBytes
    ) {
        SessionKey sessionKey = key(userId, sessionId);
        String safeUser = sanitizeSegment(sessionKey.userId());
        String safeSession = sanitizeSegment(sessionId);
        Path sessionDir = Path.of(properties.storagePath(), safeUser, safeSession);
        Path targetFile = resolveWithin(sessionDir, artifactName);

        try {
            Files.createDirectories(sessionDir);
            Files.write(targetFile, fileBytes);
        } catch (IOException ex) {
            Path fallbackDir = Path.of(
                    System.getProperty("java.io.tmpdir"),
                    "identidade-visual-manuals",
                    safeUser,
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

        String downloadUrl = buildDownloadUrl(sessionId, artifactName, sessionKey.userId());
        GeneratedManualMetadata metadata = new GeneratedManualMetadata(
                artifactName,
                brandName,
                version,
                fileBytes.length,
                targetFile,
                downloadUrl,
                Instant.now()
        );

        List<GeneratedManualMetadata> list = bySession.computeIfAbsent(sessionKey, _ -> new CopyOnWriteArrayList<>());
        list.removeIf(item -> item.artifactName().equals(artifactName));
        list.add(metadata);
        return metadata;
    }

    public List<GeneratedManualMetadata> listBySession(String userId, String sessionId) {
        return List.copyOf(bySession.getOrDefault(key(userId, sessionId), List.of()));
    }

    public Optional<GeneratedManualMetadata> find(String userId, String sessionId, String artifactName) {
        return bySession.getOrDefault(key(userId, sessionId), List.of()).stream()
                .filter(m -> m.artifactName().equals(artifactName))
                .findFirst();
    }

    public void removeSession(String userId, String sessionId) {
        bySession.remove(key(userId, sessionId));
    }

    public void removeSessionAndDeleteFiles(String userId, String sessionId) {
        SessionKey sessionKey = key(userId, sessionId);
        bySession.remove(sessionKey);

        String safeUser = sanitizeSegment(sessionKey.userId());
        String safeSession = sanitizeSegment(sessionId);
        deleteDirectoryQuietly(Path.of(properties.storagePath(), safeUser, safeSession));
        deleteDirectoryQuietly(Path.of(
                System.getProperty("java.io.tmpdir"),
                "identidade-visual-manuals",
                safeUser,
                safeSession
        ));
    }

    private static void deleteDirectoryQuietly(Path directory) {
        Path normalized = directory.toAbsolutePath().normalize();
        if (!Files.exists(normalized)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(normalized)) {
            walk.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException ex) {
                    log.warn("Falha ao remover arquivo de sessao {}: {}", path, ex.getMessage());
                }
            });
        } catch (IOException ex) {
            log.warn("Falha ao percorrer diretorio da sessao {}: {}", normalized, ex.getMessage());
        }
    }

    public static String buildDownloadUrl(String sessionId, String artifactName, String userId) {
        String encodedUser = URLEncoder.encode(normalizeUserId(userId), StandardCharsets.UTF_8);
        return "/api/v1/sessions/%s/manuals/%s?userId=%s".formatted(sessionId, artifactName, encodedUser);
    }

    public static String buildBundleDownloadUrl(String sessionId, String userId) {
        String encodedUser = URLEncoder.encode(normalizeUserId(userId), StandardCharsets.UTF_8);
        return "/api/v1/sessions/%s/manuals/bundle.zip?userId=%s".formatted(sessionId, encodedUser);
    }

    private static SessionKey key(String userId, String sessionId) {
        return new SessionKey(normalizeUserId(userId), sessionId);
    }

    private static String normalizeUserId(String userId) {
        return (userId == null || userId.isBlank()) ? "default-user" : userId.trim();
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
