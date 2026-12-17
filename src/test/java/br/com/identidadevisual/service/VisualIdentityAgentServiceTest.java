package br.com.identidadevisual.service;

import br.com.identidadevisual.config.AgentProperties;
import br.com.identidadevisual.config.SessionLifecycleProperties;
import br.com.identidadevisual.exception.AgentExecutionException;
import br.com.identidadevisual.exception.ArtifactNotFoundException;
import br.com.identidadevisual.exception.SessionNotFoundException;
import br.com.identidadevisual.service.VisualIdentityAgentService.ChatTurnResult;
import com.google.adk.artifacts.InMemoryArtifactService;
import com.google.adk.events.Event;
import com.google.adk.runner.Runner;
import com.google.adk.sessions.InMemorySessionService;
import com.google.adk.sessions.Session;
import com.google.adk.skills.LocalSkillSource;
import com.google.genai.types.Content;
import com.google.genai.types.FunctionCall;
import com.google.genai.types.Part;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.reactivex.rxjava3.core.Flowable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class VisualIdentityAgentServiceTest {

    @TempDir
    Path tempDir;

    private Runner runner;
    private ManualArtifactRegistry manualRegistry;
    private SessionLifecycleManager lifecycleManager;
    private SimpleMeterRegistry meterRegistry;
    private VisualIdentityAgentService service;

    @BeforeEach
    void setUp() {
        AgentProperties agentProps = new AgentProperties(
                "identidade-visual", "gemini-3.8-flash", "skills", tempDir.toString(), 1024 * 1024, 30L
        );
        SessionLifecycleProperties lifecycleProps = new SessionLifecycleProperties(120, 300_000, true);
        InMemorySessionService sessionService = new InMemorySessionService();
        InMemoryArtifactService artifactService = new InMemoryArtifactService();
        ReferenceFileRegistry refRegistry = new ReferenceFileRegistry();
        ReferenceFileService refService = new ReferenceFileService(agentProps, artifactService, refRegistry);
        manualRegistry = new ManualArtifactRegistry(agentProps);
        meterRegistry = new SimpleMeterRegistry();
        lifecycleManager = new SessionLifecycleManager(
                agentProps, lifecycleProps, sessionService, refRegistry, manualRegistry, meterRegistry
        );
        runner = mock(Runner.class);

        service = new VisualIdentityAgentService(
                agentProps,
                runner,
                sessionService,
                artifactService,
                new LocalSkillSource(Path.of("skills").toAbsolutePath().normalize()),
                refService,
                refRegistry,
                manualRegistry,
                lifecycleManager,
                meterRegistry
        );
    }

    @Test
    void shouldExecuteTurnCollectToolsAndRecordMetrics() {
        Session session = service.createSession("user-1");

        Event toolCallEvent = Event.builder()
                .author("identidade_visual_agent")
                .content(Content.builder()
                        .role("model")
                        .parts(List.of(Part.builder()
                                .functionCall(FunctionCall.builder().name("analisarCorEContrasteWcag").build())
                                .build()))
                        .build())
                .build();

        Event replyEvent = Event.builder()
                .author("identidade_visual_agent")
                .turnComplete(true)
                .content(Content.builder()
                        .role("model")
                        .parts(List.of(Part.fromText("Bloco 1 concluido com sucesso.")))
                        .build())
                .build();

        when(runner.runAsync(anyString(), anyString(), any(Content.class)))
                .thenReturn(Flowable.just(toolCallEvent, replyEvent));

        ChatTurnResult result = service.sendMessage(session.id(), "user-1", "Ola", List.of(), List.of());

        assertThat(result.reply()).isEqualTo("Bloco 1 concluido com sucesso.");
        assertThat(result.toolsUsed()).containsExactly("analisarCorEContrasteWcag");
        assertThat(meterRegistry.counter("identidade.agent.tool.calls", "tool", "analisarCorEContrasteWcag").count())
                .isEqualTo(1.0);
        assertThat(meterRegistry.timer("identidade.agent.turn.duration", "mode", "sync", "outcome", "success").count())
                .isEqualTo(1L);
    }

    @Test
    void shouldWrapRunnerFailureIntoAgentExecutionException() {
        Session session = service.createSession("user-1");
        when(runner.runAsync(anyString(), anyString(), any(Content.class)))
                .thenReturn(Flowable.error(new RuntimeException("API key invalida")));

        assertThatThrownBy(() -> service.sendMessage(session.id(), "user-1", "Ola", List.of(), List.of()))
                .isInstanceOf(AgentExecutionException.class)
                .hasMessageContaining("API key invalida");

        assertThat(meterRegistry.timer("identidade.agent.turn.duration", "mode", "sync", "outcome", "error").count())
                .isEqualTo(1L);
    }

    @Test
    void shouldIsolateManualDownloadByUserIdAndDeleteDiskFilesOnDeleteSession() {
        Session session = service.createSession("owner-1");
        byte[] pdfBytes = "%PDF-1.4 payload".getBytes(StandardCharsets.US_ASCII);
        Path savedPath = manualRegistry.saveAndRegister(
                "owner-1", session.id(), "manual.pdf", "Marca", "1.0", pdfBytes).filePath();

        assertThat(service.loadManualPdf(session.id(), "owner-1", "manual.pdf")).isEqualTo(pdfBytes);
        assertThatThrownBy(() -> service.loadManualPdf(session.id(), "attacker-2", "manual.pdf"))
                .isInstanceOf(SessionNotFoundException.class);
        assertThatThrownBy(() -> service.loadManualPdf(session.id(), "owner-1", "nao-existe.pdf"))
                .isInstanceOf(ArtifactNotFoundException.class);

        service.deleteSession(session.id(), "owner-1");
        assertThat(Files.exists(savedPath)).isFalse();
        assertThat(lifecycleManager.activeSessionCount()).isZero();
    }

    @Test
    void shouldValidateSessionBeforeStreamingAndCreateSseEmitter() {
        assertThatThrownBy(() -> service.streamMessage("inexistente", "user-1", "Oi"))
                .isInstanceOf(SessionNotFoundException.class);

        Session session = service.createSession("user-1");
        Event replyEvent = Event.builder()
                .author("identidade_visual_agent")
                .turnComplete(true)
                .content(Content.fromParts(Part.fromText("Resposta via SSE")))
                .build();
        when(runner.runAsync(anyString(), anyString(), any(Content.class)))
                .thenReturn(Flowable.just(replyEvent));

        SseEmitter emitter = service.streamMessage(session.id(), "user-1", "Oi");
        assertThat(emitter).isNotNull();
    }
}
