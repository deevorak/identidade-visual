package br.com.identidadevisual.service;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Registro em memoria dos arquivos de referencia enviados por sessao.
 */
@Component
public class ReferenceFileRegistry {

    private record SessionKey(String userId, String sessionId) {
    }

    public static final class ReferenceFileMetadata {
        private final String artifactName;
        private final String originalFilename;
        private final String mimeType;
        private final long sizeBytes;
        private final String description;
        private final Instant uploadedAt;
        private final AtomicBoolean deliveredToConversation;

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
            this.deliveredToConversation = new AtomicBoolean(deliveredToConversation);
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
            return deliveredToConversation.get();
        }

        public void markDelivered() {
            this.deliveredToConversation.set(true);
        }

        public boolean markDeliveredIfPending() {
            return this.deliveredToConversation.compareAndSet(false, true);
        }
    }

    private final Map<SessionKey, List<ReferenceFileMetadata>> bySession = new ConcurrentHashMap<>();

    public void register(String userId, String sessionId, ReferenceFileMetadata metadata) {
        bySession.computeIfAbsent(key(userId, sessionId), _ -> new CopyOnWriteArrayList<>()).add(metadata);
    }

    public List<ReferenceFileMetadata> listBySession(String userId, String sessionId) {
        return List.copyOf(bySession.getOrDefault(key(userId, sessionId), List.of()));
    }

    public List<ReferenceFileMetadata> listPendingDelivery(String userId, String sessionId) {
        return bySession.getOrDefault(key(userId, sessionId), List.of()).stream()
                .filter(meta -> !meta.deliveredToConversation())
                .toList();
    }

    public void removeSession(String userId, String sessionId) {
        bySession.remove(key(userId, sessionId));
    }

    private static SessionKey key(String userId, String sessionId) {
        String normalizedUser = (userId == null || userId.isBlank()) ? "default-user" : userId.trim();
        return new SessionKey(normalizedUser, sessionId);
    }
}
