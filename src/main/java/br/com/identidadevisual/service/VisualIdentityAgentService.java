package br.com.identidadevisual.service;

import br.com.identidadevisual.config.AgentProperties;
import br.com.identidadevisual.exception.AgentExecutionException;
import br.com.identidadevisual.exception.ArtifactNotFoundException;
import br.com.identidadevisual.exception.SessionNotFoundException;
import br.com.identidadevisual.service.ManualArtifactRegistry.GeneratedManualMetadata;
import br.com.identidadevisual.service.ReferenceFileRegistry.ReferenceFileMetadata;
import br.com.identidadevisual.service.ReferenceFileService.StoredReferenceFile;
import com.google.adk.artifacts.BaseArtifactService;
import com.google.adk.events.Event;
import com.google.adk.runner.Runner;
import com.google.adk.sessions.BaseSessionService;
import com.google.adk.sessions.Session;
import com.google.adk.skills.Frontmatter;
import com.google.adk.skills.SkillSource;
import com.google.common.collect.ImmutableMap;
import com.google.genai.types.Blob;
import com.google.genai.types.Content;
import com.google.genai.types.FunctionCall;
import com.google.genai.types.Part;
import io.reactivex.rxjava3.core.Flowable;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Orquestra sessoes, execucao do agente Google ADK, entrega multimodal de arquivos
 * de referencia e recuperacao dos manuais PDF gerados.
 */
@Service
public class VisualIdentityAgentService {

    public static final String DEFAULT_USER_ID = "default-user";

    public record SkillSummary(String name, String description) {
    }

    public record ChatTurnResult(
            String sessionId,
            String userId,
            String reply,
            List<String> toolsUsed,
            List<ReferenceFileMetadata> attachedReferences,
            List<GeneratedManualMetadata> generatedManuals
    ) {
    }

    private final AgentProperties properties;
    private final Runner runner;
    private final BaseSessionService sessionService;
    private final BaseArtifactService artifactService;
    private final SkillSource skillSource;
    private final ReferenceFileService referenceFileService;
    private final ReferenceFileRegistry referenceFileRegistry;
    private final ManualArtifactRegistry manualArtifactRegistry;

    public VisualIdentityAgentService(
            AgentProperties properties,
            Runner runner,
            BaseSessionService sessionService,
            BaseArtifactService artifactService,
            SkillSource skillSource,
            ReferenceFileService referenceFileService,
            ReferenceFileRegistry referenceFileRegistry,
            ManualArtifactRegistry manualArtifactRegistry
    ) {
        this.properties = properties;
        this.runner = runner;
        this.sessionService = sessionService;
        this.artifactService = artifactService;
        this.skillSource = skillSource;
        this.referenceFileService = referenceFileService;
        this.referenceFileRegistry = referenceFileRegistry;
        this.manualArtifactRegistry = manualArtifactRegistry;
    }

    public Session createSession(String rawUserId) {
        String userId = normalizeUserId(rawUserId);
        return sessionService.createSession(properties.appName(), userId).blockingGet();
    }

    public Session requireSession(String sessionId, String rawUserId) {
        String userId = normalizeUserId(rawUserId);
        Session session = sessionService.getSession(
                properties.appName(), userId, sessionId, Optional.empty()
        ).blockingGet();
        if (session == null) {
            throw new SessionNotFoundException(sessionId, userId);
        }
        return session;
    }

    public void deleteSession(String sessionId, String rawUserId) {
        String userId = normalizeUserId(rawUserId);
        requireSession(sessionId, userId);
        sessionService.deleteSession(properties.appName(), userId, sessionId).blockingAwait();
        referenceFileRegistry.removeSession(sessionId);
        manualArtifactRegistry.removeSession(sessionId);
    }

    public List<ReferenceFileMetadata> uploadReferences(
            String sessionId,
            String rawUserId,
            List<MultipartFile> files,
            List<String> descriptions
    ) {
        String userId = normalizeUserId(rawUserId);
        requireSession(sessionId, userId);
        return referenceFileService.storeReferenceFiles(sessionId, userId, files, descriptions, false)
                .stream()
                .map(StoredReferenceFile::metadata)
                .toList();
    }

    public List<ReferenceFileMetadata> listReferences(String sessionId, String rawUserId) {
        requireSession(sessionId, rawUserId);
        return referenceFileService.listBySession(sessionId);
    }

    public List<GeneratedManualMetadata> listManuals(String sessionId, String rawUserId) {
        requireSession(sessionId, rawUserId);
        return manualArtifactRegistry.listBySession(sessionId);
    }

    public byte[] loadManualPdf(String sessionId, String rawUserId, String artifactName) {
        String userId = normalizeUserId(rawUserId);
        Session session = sessionService.getSession(
                properties.appName(), userId, sessionId, Optional.empty()
        ).blockingGet();

        if (session != null) {
            Part part = artifactService.loadArtifact(
                    properties.appName(), userId, sessionId, artifactName
            ).blockingGet();

            if (part != null && part.inlineData().isPresent()) {
                Blob blob = part.inlineData().get();
                if (blob.data().isPresent()) {
                    return blob.data().get();
                }
            }
        }

        Optional<GeneratedManualMetadata> fallback = manualArtifactRegistry.find(sessionId, artifactName);
        if (fallback.isPresent() && Files.exists(fallback.get().filePath())) {
            try {
                return Files.readAllBytes(fallback.get().filePath());
            } catch (IOException ex) {
                throw new ArtifactNotFoundException(artifactName, sessionId);
            }
        }

        if (session == null) {
            throw new SessionNotFoundException(sessionId, userId);
        }
        throw new ArtifactNotFoundException(artifactName, sessionId);
    }

    public ChatTurnResult sendMessage(
            String sessionId,
            String rawUserId,
            String message,
            List<MultipartFile> files,
            List<String> descriptions
    ) {
        String userId = normalizeUserId(rawUserId);
        requireSession(sessionId, userId);

        List<Part> contentParts = new ArrayList<>();
        contentParts.add(Part.fromText(message));

        List<Part> pendingParts = referenceFileService.consumePendingReferenceParts(sessionId, userId);
        contentParts.addAll(pendingParts);

        List<StoredReferenceFile> attachedInTurn = referenceFileService.storeReferenceFiles(
                sessionId, userId, files, descriptions, true
        );
        for (StoredReferenceFile ref : attachedInTurn) {
            contentParts.add(Part.fromText(ReferenceFileService.buildReferenceContextHeader(ref.metadata())));
            contentParts.add(ref.modelPart());
        }

        Content userContent = Content.fromParts(contentParts.toArray(Part[]::new));

        Set<String> toolsUsed = new LinkedHashSet<>();
        StringBuilder finalReply = new StringBuilder();
        StringBuilder fallbackReply = new StringBuilder();

        try {
            Flowable<Event> events = runner.runAsync(userId, sessionId, userContent);
            events.blockingForEach(event -> {
                for (FunctionCall call : event.functionCalls()) {
                    call.name().ifPresent(toolsUsed::add);
                }
                String text = event.stringifyContent();
                if (text != null && !text.isBlank()) {
                    if (event.finalResponse()) {
                        if (!finalReply.isEmpty()) {
                            finalReply.append("\n");
                        }
                        finalReply.append(text);
                    } else {
                        if (!fallbackReply.isEmpty()) {
                            fallbackReply.append("\n");
                        }
                        fallbackReply.append(text);
                    }
                }
            });
        } catch (Exception ex) {
            throw new AgentExecutionException(
                    "Erro ao executar o agente Google ADK (verifique GOOGLE_API_KEY / Vertex AI e conectividade): "
                            + ex.getMessage(),
                    ex
            );
        }

        String replyText = !finalReply.isEmpty() ? finalReply.toString().trim() : fallbackReply.toString().trim();

        return new ChatTurnResult(
                sessionId,
                userId,
                replyText,
                List.copyOf(toolsUsed),
                attachedInTurn.stream().map(StoredReferenceFile::metadata).toList(),
                manualArtifactRegistry.listBySession(sessionId)
        );
    }

    public List<SkillSummary> listLoadedSkills() {
        ImmutableMap<String, Frontmatter> frontmatters = skillSource.listFrontmatters().blockingGet();
        return frontmatters.values().stream()
                .map(fm -> new SkillSummary(fm.name(), fm.description()))
                .sorted(Comparator.comparing(SkillSummary::name))
                .toList();
    }

    public static String normalizeUserId(String rawUserId) {
        return (rawUserId == null || rawUserId.isBlank()) ? DEFAULT_USER_ID : rawUserId.trim();
    }
}
