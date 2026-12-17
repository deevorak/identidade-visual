package br.com.identidadevisual.service;

import br.com.identidadevisual.config.AgentProperties;
import br.com.identidadevisual.config.SessionLifecycleProperties;
import com.google.adk.sessions.BaseSessionService;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Gerencia o ciclo de vida e expiracao (TTL) das sessoes ativas em memoria e dos artefatos em disco.
 */
@Component
public class SessionLifecycleManager {

    private static final Logger log = LoggerFactory.getLogger(SessionLifecycleManager.class);

    public record SessionKey(String userId, String sessionId) {
    }

    private final AgentProperties agentProperties;
    private final SessionLifecycleProperties lifecycleProperties;
    private final BaseSessionService sessionService;
    private final ReferenceFileRegistry referenceFileRegistry;
    private final ManualArtifactRegistry manualArtifactRegistry;
    private final Counter evictedCounter;
    private final Map<SessionKey, Instant> lastAccessedAt = new ConcurrentHashMap<>();

    public SessionLifecycleManager(
            AgentProperties agentProperties,
            SessionLifecycleProperties lifecycleProperties,
            BaseSessionService sessionService,
            ReferenceFileRegistry referenceFileRegistry,
            ManualArtifactRegistry manualArtifactRegistry,
            MeterRegistry meterRegistry
    ) {
        this.agentProperties = agentProperties;
        this.lifecycleProperties = lifecycleProperties;
        this.sessionService = sessionService;
        this.referenceFileRegistry = referenceFileRegistry;
        this.manualArtifactRegistry = manualArtifactRegistry;
        this.evictedCounter = Counter.builder("identidade.sessions.evicted")
                .description("Total de sessoes expiradas removidas por TTL")
                .register(meterRegistry);
    }

    public void touch(String userId, String sessionId) {
        if (sessionId == null || sessionId.isBlank()) {
            return;
        }
        lastAccessedAt.put(new SessionKey(normalizeUserId(userId), sessionId), Instant.now());
    }

    public void untrack(String userId, String sessionId) {
        if (sessionId == null || sessionId.isBlank()) {
            return;
        }
        lastAccessedAt.remove(new SessionKey(normalizeUserId(userId), sessionId));
    }

    public int activeSessionCount() {
        return lastAccessedAt.size();
    }

    @Scheduled(fixedDelayString = "${app.session.cleanup-interval-ms:300000}")
    public void evictExpiredSessions() {
        Instant cutoff = Instant.now().minus(Duration.ofMinutes(lifecycleProperties.ttlMinutes()));
        int evicted = evictExpiredSessions(cutoff);
        if (evicted > 0) {
            log.info("Limpeza de TTL concluiu remocao de {} sessao(oes) expirada(s).", evicted);
        }
    }

    int evictExpiredSessions(Instant cutoff) {
        List<SessionKey> expired = new ArrayList<>();
        for (Map.Entry<SessionKey, Instant> entry : lastAccessedAt.entrySet()) {
            if (entry.getValue().isBefore(cutoff)) {
                expired.add(entry.getKey());
            }
        }

        int count = 0;
        for (SessionKey key : expired) {
            Instant current = lastAccessedAt.get(key);
            if (current != null && current.isBefore(cutoff) && lastAccessedAt.remove(key, current)) {
                try {
                    sessionService.deleteSession(agentProperties.appName(), key.userId(), key.sessionId()).blockingAwait();
                } catch (Exception ex) {
                    log.debug("Sessao ADK ja ausente ou falha ao remover {}: {}", key.sessionId(), ex.getMessage());
                }
                referenceFileRegistry.removeSession(key.userId(), key.sessionId());
                manualArtifactRegistry.removeSessionAndDeleteFiles(key.userId(), key.sessionId());
                evictedCounter.increment();
                count++;
            }
        }
        return count;
    }

    private static String normalizeUserId(String userId) {
        return (userId == null || userId.isBlank()) ? VisualIdentityAgentService.DEFAULT_USER_ID : userId.trim();
    }
}
