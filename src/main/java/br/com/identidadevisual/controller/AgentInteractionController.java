package br.com.identidadevisual.controller;

import br.com.identidadevisual.dto.ChatMessageRequest;
import br.com.identidadevisual.dto.ChatResponse;
import br.com.identidadevisual.dto.ManualArtifactResponse;
import br.com.identidadevisual.dto.ReferenceFileResponse;
import br.com.identidadevisual.service.VisualIdentityAgentService;
import br.com.identidadevisual.service.VisualIdentityAgentService.BrandKitBundle;
import br.com.identidadevisual.service.VisualIdentityAgentService.ChatTurnResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

@Validated
@RestController
@RequestMapping("/api/v1/sessions/{sessionId}")
public class AgentInteractionController {

    private final VisualIdentityAgentService agentService;

    public AgentInteractionController(VisualIdentityAgentService agentService) {
        this.agentService = agentService;
    }

    @PostMapping(value = "/messages", consumes = MediaType.APPLICATION_JSON_VALUE)
    @Tag(name = "Conversa com o Agente")
    @Operation(summary = "Envia uma mensagem JSON para o agente")
    public ChatResponse sendTextMessage(
            @PathVariable String sessionId,
            @Valid @RequestBody ChatMessageRequest request
    ) {
        ChatTurnResult result = agentService.sendMessage(
                sessionId,
                request.userId(),
                request.message(),
                List.of(),
                List.of()
        );
        return toChatResponse(result);
    }

    @PostMapping(
            value = "/messages/stream",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.TEXT_EVENT_STREAM_VALUE
    )
    @Tag(name = "Conversa com o Agente")
    @Operation(summary = "Envia uma mensagem JSON e recebe eventos progressivos via Server-Sent Events (SSE)")
    public SseEmitter streamTextMessage(
            @PathVariable String sessionId,
            @Valid @RequestBody ChatMessageRequest request
    ) {
        return agentService.streamMessage(sessionId, request.userId(), request.message());
    }

    @PostMapping(value = "/messages/multipart", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Tag(name = "Conversa com o Agente")
    @Operation(summary = "Envia mensagem acompanhada de arquivos de referencia (imagens, PDFs, SVGs, textos, tokens)")
    public ChatResponse sendMultipartMessage(
            @PathVariable String sessionId,
            @RequestPart("message") @NotBlank(message = "A mensagem nao pode estar em branco.") String message,
            @RequestPart(value = "files", required = false) List<MultipartFile> files,
            @RequestParam(value = "userId", defaultValue = VisualIdentityAgentService.DEFAULT_USER_ID) String userId,
            @RequestParam(value = "descriptions", required = false) List<String> descriptions
    ) {
        ChatTurnResult result = agentService.sendMessage(
                sessionId,
                userId,
                message,
                files != null ? files : List.of(),
                descriptions != null ? descriptions : List.of()
        );
        return toChatResponse(result);
    }

    @PostMapping(value = "/references", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @Tag(name = "Arquivos de Referencia")
    @Operation(summary = "Faz upload previo de arquivos de referencia para a sessao")
    public List<ReferenceFileResponse> uploadReferences(
            @PathVariable String sessionId,
            @RequestPart("files") List<MultipartFile> files,
            @RequestParam(value = "userId", defaultValue = VisualIdentityAgentService.DEFAULT_USER_ID) String userId,
            @RequestParam(value = "descriptions", required = false) List<String> descriptions
    ) {
        return agentService.uploadReferences(sessionId, userId, files, descriptions).stream()
                .map(ReferenceFileResponse::from)
                .toList();
    }

    @GetMapping("/references")
    @Tag(name = "Arquivos de Referencia")
    @Operation(summary = "Lista os arquivos de referencia anexados a sessao")
    public List<ReferenceFileResponse> listReferences(
            @PathVariable String sessionId,
            @RequestParam(defaultValue = VisualIdentityAgentService.DEFAULT_USER_ID) String userId
    ) {
        return agentService.listReferences(sessionId, userId).stream()
                .map(ReferenceFileResponse::from)
                .toList();
    }

    @GetMapping("/manuals")
    @Tag(name = "Manuais PDF")
    @Operation(summary = "Lista os manuais de identidade visual em PDF gerados na sessao")
    public List<ManualArtifactResponse> listManuals(
            @PathVariable String sessionId,
            @RequestParam(required = false) String userId
    ) {
        return agentService.listManuals(sessionId, userId).stream()
                .map(ManualArtifactResponse::from)
                .toList();
    }

    @GetMapping(value = "/manuals/bundle.zip", produces = "application/zip")
    @Tag(name = "Manuais PDF")
    @Operation(summary = "Baixa todo o Brand Kit da sessao empacotado em um unico arquivo ZIP")
    public ResponseEntity<byte[]> downloadBrandKitBundle(
            @PathVariable String sessionId,
            @RequestParam(required = false) String userId
    ) {
        BrandKitBundle bundle = agentService.buildManualsBundleZip(sessionId, userId);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("application/zip"));
        headers.setContentDisposition(ContentDisposition.attachment().filename(bundle.filename()).build());
        return new ResponseEntity<>(bundle.zipBytes(), headers, HttpStatus.OK);
    }

    @GetMapping(value = "/manuals/{artifactName}")
    @Tag(name = "Manuais PDF")
    @Operation(summary = "Baixa o arquivo gerado do manual (PDF, CSS tokens, W3C tokens.json, DESIGN.md, SVG ou imagens PNG/JPEG/WebP)")
    public ResponseEntity<byte[]> downloadManual(
            @PathVariable String sessionId,
            @PathVariable String artifactName,
            @RequestParam(required = false) String userId
    ) {
        byte[] fileBytes = agentService.loadManualPdf(sessionId, userId, artifactName);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(resolveMediaType(artifactName));
        headers.setContentDisposition(ContentDisposition.attachment().filename(artifactName).build());
        return new ResponseEntity<>(fileBytes, headers, HttpStatus.OK);
    }

    private static MediaType resolveMediaType(String artifactName) {
        String lower = artifactName == null ? "" : artifactName.toLowerCase(java.util.Locale.ROOT);
        if (lower.endsWith(".css")) {
            return MediaType.parseMediaType("text/css;charset=UTF-8");
        }
        if (lower.endsWith(".json")) {
            return MediaType.APPLICATION_JSON;
        }
        if (lower.endsWith(".md")) {
            return MediaType.parseMediaType("text/markdown;charset=UTF-8");
        }
        if (lower.endsWith(".svg")) {
            return MediaType.parseMediaType("image/svg+xml");
        }
        if (lower.endsWith(".png")) {
            return MediaType.IMAGE_PNG;
        }
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
            return MediaType.IMAGE_JPEG;
        }
        if (lower.endsWith(".webp")) {
            return MediaType.parseMediaType("image/webp");
        }
        if (lower.endsWith(".zip")) {
            return MediaType.parseMediaType("application/zip");
        }
        return MediaType.APPLICATION_PDF;
    }

    private static ChatResponse toChatResponse(ChatTurnResult result) {
        return new ChatResponse(
                result.sessionId(),
                result.userId(),
                result.reply(),
                result.toolsUsed(),
                result.attachedReferences().stream().map(ReferenceFileResponse::from).toList(),
                result.generatedManuals().stream().map(ManualArtifactResponse::from).toList()
        );
    }
}
