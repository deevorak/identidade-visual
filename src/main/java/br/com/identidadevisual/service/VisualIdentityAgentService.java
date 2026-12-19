package br.com.identidadevisual.service;

import br.com.identidadevisual.config.AdkConfig;
import br.com.identidadevisual.config.AgentProperties;
import br.com.identidadevisual.dto.ChatResponse;
import br.com.identidadevisual.dto.ManualArtifactResponse;
import br.com.identidadevisual.dto.ReferenceFileResponse;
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
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.reactivex.rxjava3.core.Flowable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Orquestra sessoes, execucao do agente Google ADK, entrega multimodal de arquivos
 * de referencia e recuperacao dos manuais PDF gerados.
 */
@Service
public class VisualIdentityAgentService {

    private static final Logger log = LoggerFactory.getLogger(VisualIdentityAgentService.class);
    public static final String DEFAULT_USER_ID = "default-user";
    public static final String DEV_UI_DEFAULT_USER_ID = "user";

    private record ResolvedSession(String appName, String userId, Session session) {
    }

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

    public record BrandKitBundle(String filename, byte[] zipBytes) {
    }

    private final AgentProperties properties;
    private final Runner runner;
    private final BaseSessionService sessionService;
    private final BaseArtifactService artifactService;
    private final SkillSource skillSource;
    private final ReferenceFileService referenceFileService;
    private final ReferenceFileRegistry referenceFileRegistry;
    private final ManualArtifactRegistry manualArtifactRegistry;
    private final SessionLifecycleManager sessionLifecycleManager;
    private final MeterRegistry meterRegistry;

    @Autowired
    public VisualIdentityAgentService(
            AgentProperties properties,
            Runner runner,
            BaseSessionService sessionService,
            BaseArtifactService artifactService,
            SkillSource skillSource,
            ReferenceFileService referenceFileService,
            ReferenceFileRegistry referenceFileRegistry,
            ManualArtifactRegistry manualArtifactRegistry,
            SessionLifecycleManager sessionLifecycleManager,
            MeterRegistry meterRegistry
    ) {
        this.properties = properties;
        this.runner = runner;
        this.sessionService = sessionService;
        this.artifactService = artifactService;
        this.skillSource = skillSource;
        this.referenceFileService = referenceFileService;
        this.referenceFileRegistry = referenceFileRegistry;
        this.manualArtifactRegistry = manualArtifactRegistry;
        this.sessionLifecycleManager = sessionLifecycleManager;
        this.meterRegistry = meterRegistry != null ? meterRegistry : new SimpleMeterRegistry();
    }

    public Session createSession(String rawUserId) {
        String userId = normalizeUserId(rawUserId);
        Session session = sessionService.createSession(properties.appName(), userId).blockingGet();
        sessionLifecycleManager.touch(userId, session.id());
        return session;
    }

    public Session requireSession(String sessionId, String rawUserId) {
        String userId = normalizeUserId(rawUserId);
        Session session = sessionService.getSession(
                properties.appName(), userId, sessionId, Optional.empty()
        ).blockingGet();
        if (session == null) {
            throw new SessionNotFoundException(sessionId, userId);
        }
        sessionLifecycleManager.touch(userId, sessionId);
        return session;
    }

    public void deleteSession(String sessionId, String rawUserId) {
        String userId = normalizeUserId(rawUserId);
        requireSession(sessionId, userId);
        sessionService.deleteSession(properties.appName(), userId, sessionId).blockingAwait();
        referenceFileRegistry.removeSession(userId, sessionId);
        manualArtifactRegistry.removeSessionAndDeleteFiles(userId, sessionId);
        sessionLifecycleManager.untrack(userId, sessionId);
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
        String userId = normalizeUserId(rawUserId);
        requireSession(sessionId, userId);
        return referenceFileService.listBySession(userId, sessionId);
    }

    public List<GeneratedManualMetadata> listManuals(String sessionId, String rawUserId) {
        String requestedUserId = normalizeUserId(rawUserId);
        ResolvedSession resolved = resolveSessionForDownload(sessionId, rawUserId)
                .orElseThrow(() -> new SessionNotFoundException(sessionId, requestedUserId));
        sessionLifecycleManager.touch(resolved.userId(), sessionId);
        return manualArtifactRegistry.listBySession(resolved.userId(), sessionId);
    }

    public byte[] loadManualPdf(String sessionId, String rawUserId, String artifactName) {
        String requestedUserId = normalizeUserId(rawUserId);
        Optional<ResolvedSession> resolvedOpt = resolveSessionForDownload(sessionId, rawUserId);

        if (resolvedOpt.isPresent()) {
            ResolvedSession resolved = resolvedOpt.get();
            sessionLifecycleManager.touch(resolved.userId(), sessionId);
            Part part = artifactService.loadArtifact(
                    resolved.appName(), resolved.userId(), sessionId, artifactName
            ).blockingGet();

            if (part != null && part.inlineData().isPresent()) {
                Blob blob = part.inlineData().get();
                if (blob.data().isPresent()) {
                    return blob.data().get();
                }
            }

            Optional<GeneratedManualMetadata> registered = manualArtifactRegistry.find(
                    resolved.userId(), sessionId, artifactName);
            if (registered.isPresent() && Files.exists(registered.get().filePath())) {
                try {
                    return Files.readAllBytes(registered.get().filePath());
                } catch (IOException ex) {
                    throw new ArtifactNotFoundException(artifactName, sessionId);
                }
            }
            throw new ArtifactNotFoundException(artifactName, sessionId);
        }

        Optional<GeneratedManualMetadata> fallback = manualArtifactRegistry.find(requestedUserId, sessionId, artifactName);
        if (fallback.isEmpty() && (rawUserId == null || rawUserId.isBlank())) {
            fallback = manualArtifactRegistry.find(DEV_UI_DEFAULT_USER_ID, sessionId, artifactName);
        }
        if (fallback.isPresent() && Files.exists(fallback.get().filePath())) {
            try {
                return Files.readAllBytes(fallback.get().filePath());
            } catch (IOException ex) {
                throw new ArtifactNotFoundException(artifactName, sessionId);
            }
        }

        throw new SessionNotFoundException(sessionId, requestedUserId);
    }

    public BrandKitBundle buildManualsBundleZip(String sessionId, String rawUserId) {
        String requestedUserId = normalizeUserId(rawUserId);
        ResolvedSession resolved = resolveSessionForDownload(sessionId, rawUserId)
                .orElseThrow(() -> new SessionNotFoundException(sessionId, requestedUserId));
        String effectiveUserId = resolved.userId();
        sessionLifecycleManager.touch(effectiveUserId, sessionId);

        List<GeneratedManualMetadata> manuals = manualArtifactRegistry.listBySession(effectiveUserId, sessionId);
        if (manuals.isEmpty()) {
            throw new ArtifactNotFoundException("bundle.zip", sessionId);
        }

        GeneratedManualMetadata first = manuals.get(0);
        String slug = slugifyBrandName(first.brandName());
        String zipFilename = "brand-kit-%s.zip".formatted(slug);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        StringBuilder manifest = new StringBuilder();
        manifest.append("Brand Kit — ").append(first.brandName()).append(" (v").append(first.version()).append(")\n");
        manifest.append("Sessao: ").append(sessionId).append('\n');
        manifest.append("Arquivos incluidos:\n");

        try (ZipOutputStream zos = new ZipOutputStream(baos)) {
            Set<String> seenEntries = new LinkedHashSet<>();
            for (GeneratedManualMetadata meta : manuals) {
                byte[] bytes = loadManualPdf(sessionId, effectiveUserId, meta.artifactName());
                String entryPath = resolveZipEntryPath(meta.artifactName());
                if (seenEntries.add(entryPath)) {
                    zos.putNextEntry(new ZipEntry(entryPath));
                    zos.write(bytes);
                    zos.closeEntry();
                    manifest.append("- ").append(entryPath).append(" (").append(bytes.length).append(" bytes)\n");
                }
            }
            zos.putNextEntry(new ZipEntry("README-BRAND-KIT.txt"));
            zos.write(manifest.toString().getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();
        } catch (IOException ex) {
            throw new AgentExecutionException("Falha ao empacotar Brand Kit ZIP: " + ex.getMessage(), ex);
        }

        return new BrandKitBundle(zipFilename, baos.toByteArray());
    }

    private Optional<ResolvedSession> resolveSessionForDownload(String sessionId, String rawUserId) {
        if (rawUserId != null && !rawUserId.isBlank()) {
            return findSessionAcrossApps(rawUserId.trim(), sessionId);
        }
        Optional<ResolvedSession> defaultSession = findSessionAcrossApps(DEFAULT_USER_ID, sessionId);
        if (defaultSession.isPresent()) {
            return defaultSession;
        }
        return findSessionInApp(AdkConfig.AGENT_NAME, DEV_UI_DEFAULT_USER_ID, sessionId);
    }

    private Optional<ResolvedSession> findSessionAcrossApps(String userId, String sessionId) {
        Optional<ResolvedSession> primary = findSessionInApp(properties.appName(), userId, sessionId);
        if (primary.isPresent()) {
            return primary;
        }
        if (!AdkConfig.AGENT_NAME.equals(properties.appName())) {
            return findSessionInApp(AdkConfig.AGENT_NAME, userId, sessionId);
        }
        return Optional.empty();
    }

    private Optional<ResolvedSession> findSessionInApp(String appName, String userId, String sessionId) {
        Session session = sessionService.getSession(
                appName, userId, sessionId, Optional.empty()
        ).blockingGet();
        return Optional.ofNullable(session).map(s -> new ResolvedSession(appName, userId, s));
    }

    private static String resolveZipEntryPath(String artifactName) {
        String lower = artifactName == null ? "" : artifactName.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".css") || lower.endsWith(".tokens.json")) {
            return "tokens/" + artifactName;
        }
        if (lower.endsWith(".svg") || (lower.startsWith("logo-") && isRasterImage(lower))) {
            return "logos/" + artifactName;
        }
        if ((lower.startsWith("icone-") || lower.startsWith("icones-") || lower.startsWith("icon-")) && isRasterImage(lower)) {
            return "icons/" + artifactName;
        }
        if (lower.startsWith("banner-") && isRasterImage(lower)) {
            return "banners/" + artifactName;
        }
        if ((lower.startsWith("social-") || lower.startsWith("direcao-visual-")) && isRasterImage(lower)) {
            return "visuals/" + artifactName;
        }
        if (lower.startsWith("preview-") && isRasterImage(lower)) {
            return "previews/" + artifactName;
        }
        return artifactName;
    }

    private static boolean isRasterImage(String lowerFilename) {
        return lowerFilename.endsWith(".png")
                || lowerFilename.endsWith(".jpg")
                || lowerFilename.endsWith(".jpeg")
                || lowerFilename.endsWith(".webp");
    }

    private static String slugifyBrandName(String brandName) {
        if (brandName == null || brandName.isBlank()) {
            return "marca";
        }
        String normalized = Normalizer.normalize(brandName, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        return normalized.isBlank() ? "marca" : normalized;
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
        Timer.Sample sample = Timer.start(meterRegistry);
        String outcome = "success";

        MDC.put("sessionId", sessionId);
        MDC.put("userId", userId);
        try {
            Flowable<Event> events = runner.runAsync(userId, sessionId, userContent)
                    .timeout(properties.turnTimeoutSeconds(), TimeUnit.SECONDS);
            events.blockingForEach(event -> {
                for (FunctionCall call : event.functionCalls()) {
                    call.name().ifPresent(name -> {
                        if (toolsUsed.add(name)) {
                            meterRegistry.counter("identidade.agent.tool.calls", "tool", name).increment();
                        }
                    });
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
            outcome = "error";
            throw new AgentExecutionException(
                    "Erro ao executar o agente Google ADK (verifique GOOGLE_API_KEY / Vertex AI e conectividade): "
                            + ex.getMessage(),
                    ex
            );
        } finally {
            sample.stop(Timer.builder("identidade.agent.turn.duration")
                    .tag("mode", "sync")
                    .tag("outcome", outcome)
                    .register(meterRegistry));
            MDC.remove("sessionId");
            MDC.remove("userId");
        }

        String replyText = !finalReply.isEmpty() ? finalReply.toString().trim() : fallbackReply.toString().trim();

        return new ChatTurnResult(
                sessionId,
                userId,
                replyText,
                List.copyOf(toolsUsed),
                attachedInTurn.stream().map(StoredReferenceFile::metadata).toList(),
                manualArtifactRegistry.listBySession(userId, sessionId)
        );
    }

    public SseEmitter streamMessage(String sessionId, String rawUserId, String message) {
        String userId = normalizeUserId(rawUserId);
        requireSession(sessionId, userId);

        List<Part> contentParts = new ArrayList<>();
        contentParts.add(Part.fromText(message));
        contentParts.addAll(referenceFileService.consumePendingReferenceParts(sessionId, userId));
        Content userContent = Content.fromParts(contentParts.toArray(Part[]::new));

        long emitterTimeoutMs = TimeUnit.SECONDS.toMillis(properties.turnTimeoutSeconds() + 15L);
        SseEmitter emitter = new SseEmitter(emitterTimeoutMs);

        Thread.ofVirtual().name("adk-sse-" + sessionId).start(() -> {
            Set<String> toolsUsed = new LinkedHashSet<>();
            StringBuilder finalReply = new StringBuilder();
            StringBuilder fallbackReply = new StringBuilder();
            Timer.Sample sample = Timer.start(meterRegistry);
            String outcome = "success";

            MDC.put("sessionId", sessionId);
            MDC.put("userId", userId);
            try {
                Flowable<Event> events = runner.runAsync(userId, sessionId, userContent)
                        .timeout(properties.turnTimeoutSeconds(), TimeUnit.SECONDS);
                events.blockingForEach(event -> {
                    for (FunctionCall call : event.functionCalls()) {
                        call.name().ifPresent(name -> {
                            if (toolsUsed.add(name)) {
                                meterRegistry.counter("identidade.agent.tool.calls", "tool", name).increment();
                            }
                            sendSseEventQuietly(emitter, "tool_call", Map.of("tool", name));
                        });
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
                        sendSseEventQuietly(emitter, "message", Map.of(
                                "text", text,
                                "finalResponse", event.finalResponse()
                        ));
                    }
                });

                String replyText = !finalReply.isEmpty() ? finalReply.toString().trim() : fallbackReply.toString().trim();
                ChatResponse donePayload = new ChatResponse(
                        sessionId,
                        userId,
                        replyText,
                        List.copyOf(toolsUsed),
                        List.of(),
                        manualArtifactRegistry.listBySession(userId, sessionId).stream()
                                .map(ManualArtifactResponse::from)
                                .toList()
                );
                sendSseEventQuietly(emitter, "done", donePayload);
                emitter.complete();
            } catch (Exception ex) {
                outcome = "error";
                log.warn("Falha no streaming SSE do agente ADK: {}", ex.getMessage());
                sendSseEventQuietly(emitter, "error", Map.of(
                        "message", ex.getMessage() != null ? ex.getMessage() : "Falha na execucao do agente ADK."
                ));
                emitter.complete();
            } finally {
                sample.stop(Timer.builder("identidade.agent.turn.duration")
                        .tag("mode", "stream")
                        .tag("outcome", outcome)
                        .register(meterRegistry));
                MDC.remove("sessionId");
                MDC.remove("userId");
            }
        });

        return emitter;
    }

    private static void sendSseEventQuietly(SseEmitter emitter, String eventName, Object data) {
        try {
            emitter.send(SseEmitter.event().name(eventName).data(data));
        } catch (IOException ex) {
            throw new IllegalStateException("Cliente SSE desconectado: " + ex.getMessage(), ex);
        }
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
