package br.com.identidadevisual.service;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Registro em memoria dos arquivos de referencia enviados por sessao.
 */
@Component
public class ReferenceFileRegistry {

    public static final class ReferenceFileMetadata {
        private final String artifactName;
        private final String originalFilename;
        private final String mimeType;
        private final long sizeBytes;
        private final String description;
        private final Instant uploadedAt;
        private volatile boolean deliveredToConversation;

        public ReferenceFileMetadata(
                String artifactName,
                String originalFilename,
                String mimeType,
                long sizeBytes,
                String description,
                Instant uploadedAt,
                boolean deliveredToConversation
        ) {
            this.artifactName = artifactName;
            this.originalFilename = originalFilename;
            this.mimeType = mimeType;
            this.sizeBytes = sizeBytes;
            this.description = description;
            this.uploadedAt = uploadedAt;
            this.deliveredToConversation = deliveredToConversation;
        }

        public String artifactName() {
            return artifactName;
        }

        public String originalFilename() {
            return originalFilename;
        }

        public String mimeType() {
            return mimeType;
        }

        public long sizeBytes() {
            return sizeBytes;
        }

        public String description() {
            return description;
        }

        public Instant uploadedAt() {
            return uploadedAt;
        }

        public boolean deliveredToConversation() {
            return deliveredToConversation;
        }

        public void markDelivered() {
            this.deliveredToConversation = true;
        }
    }

    private final Map<String, List<ReferenceFileMetadata>> bySession = new ConcurrentHashMap<>();

    public void register(String sessionId, ReferenceFileMetadata metadata) {
        bySession.computeIfAbsent(sessionId, _ -> new CopyOnWriteArrayList<>()).add(metadata);
    }

    public List<ReferenceFileMetadata> listBySession(String sessionId) {
        return List.copyOf(bySession.getOrDefault(sessionId, List.of()));
    }

    public List<ReferenceFileMetadata> listPendingDelivery(String sessionId) {
        return bySession.getOrDefault(sessionId, List.of()).stream()
                .filter(meta -> !meta.deliveredToConversation())
                .toList();
    }

    public void removeSession(String sessionId) {
        bySession.remove(sessionId);
    }
}
