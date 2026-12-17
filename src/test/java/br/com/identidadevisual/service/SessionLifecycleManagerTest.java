package br.com.identidadevisual.service;

import br.com.identidadevisual.config.AgentProperties;
import br.com.identidadevisual.config.SessionLifecycleProperties;
import com.google.adk.sessions.InMemorySessionService;
import com.google.adk.sessions.Session;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class SessionLifecycleManagerTest {

    @TempDir
    Path tempDir;

    @Test
    void shouldEvictExpiredSessionsFromMemoryAndDiskWhileKeepingActiveOnes() {
        AgentProperties agentProps = new AgentProperties(
                "identidade-visual", "gemini-3.8-flash", "skills", tempDir.toString(), 1024 * 1024, 120L
        );
        SessionLifecycleProperties lifecycleProps = new SessionLifecycleProperties(120, 300_000, true);
        InMemorySessionService sessionService = new InMemorySessionService();
        ReferenceFileRegistry refRegistry = new ReferenceFileRegistry();
        ManualArtifactRegistry manualRegistry = new ManualArtifactRegistry(agentProps);
        SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();

        SessionLifecycleManager manager = new SessionLifecycleManager(
                agentProps, lifecycleProps, sessionService, refRegistry, manualRegistry, meterRegistry
        );

        Session expiredSession = sessionService.createSession("identidade-visual", "user-1").blockingGet();
        Session activeSession = sessionService.createSession("identidade-visual", "user-2").blockingGet();

        byte[] pdf = "%PDF-1.4 test".getBytes(StandardCharsets.US_ASCII);
        Path expiredFile = manualRegistry.saveAndRegister(
                "user-1", expiredSession.id(), "manual.pdf", "Marca1", "1.0", pdf).filePath();
        Path activeFile = manualRegistry.saveAndRegister(
                "user-2", activeSession.id(), "manual.pdf", "Marca2", "1.0", pdf).filePath();

        manager.touch("user-1", expiredSession.id());
        int firstPass = manager.evictExpiredSessions(Instant.now().plusSeconds(5));
        assertThat(firstPass).isEqualTo(1);

        // Registra novamente sessao ativa apos o cutoff simulado anterior
        manager.touch("user-2", activeSession.id());
        int secondPass = manager.evictExpiredSessions(Instant.now().minusSeconds(60));
        assertThat(secondPass).isZero();

        assertThat(Files.exists(expiredFile)).isFalse();
        assertThat(manualRegistry.find("user-1", expiredSession.id(), "manual.pdf")).isEmpty();
        assertThat(sessionService.getSession("identidade-visual", "user-1", expiredSession.id(), Optional.empty()).blockingGet())
                .isNull();

        assertThat(Files.exists(activeFile)).isTrue();
        assertThat(manualRegistry.find("user-2", activeSession.id(), "manual.pdf")).isPresent();
        assertThat(manager.activeSessionCount()).isEqualTo(1);
        assertThat(meterRegistry.counter("identidade.sessions.evicted").count()).isEqualTo(1.0);
    }
}
