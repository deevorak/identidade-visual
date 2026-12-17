package br.com.identidadevisual.controller;

import br.com.identidadevisual.dto.CreateSessionRequest;
import br.com.identidadevisual.dto.ManualArtifactResponse;
import br.com.identidadevisual.dto.ReferenceFileResponse;
import br.com.identidadevisual.dto.SessionResponse;
import br.com.identidadevisual.dto.SkillSummaryResponse;
import br.com.identidadevisual.service.VisualIdentityAgentService;
import br.com.identidadevisual.service.VisualIdentityAgentService.SkillSummary;
import com.google.adk.sessions.Session;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class SessionAndSkillsController {

    private final VisualIdentityAgentService agentService;

    public SessionAndSkillsController(VisualIdentityAgentService agentService) {
        this.agentService = agentService;
    }

    @PostMapping("/sessions")
    @ResponseStatus(HttpStatus.CREATED)
    @Tag(name = "Sessoes")
    @Operation(summary = "Cria uma nova sessao de briefing com o agente")
    public SessionResponse createSession(@RequestBody(required = false) CreateSessionRequest request) {
        String userId = request != null ? request.userId() : null;
        Session session = agentService.createSession(userId);
        List<String> skills = agentService.listLoadedSkills().stream()
                .map(SkillSummary::name)
                .toList();

        return new SessionResponse(
                session.id(),
                session.userId(),
                session.appName(),
                skills,
                List.of(),
                List.of()
        );
    }

    @GetMapping("/sessions/{sessionId}")
    @Tag(name = "Sessoes")
    @Operation(summary = "Consulta detalhes, arquivos de referencia e manuais de uma sessao")
    public SessionResponse getSession(
            @PathVariable String sessionId,
            @RequestParam(defaultValue = VisualIdentityAgentService.DEFAULT_USER_ID) String userId
    ) {
        Session session = agentService.requireSession(sessionId, userId);
        List<String> skills = agentService.listLoadedSkills().stream()
                .map(SkillSummary::name)
                .toList();
        List<ReferenceFileResponse> refs = agentService.listReferences(sessionId, userId).stream()
                .map(ReferenceFileResponse::from)
                .toList();
        List<ManualArtifactResponse> manuals = agentService.listManuals(sessionId, userId).stream()
                .map(ManualArtifactResponse::from)
                .toList();

        return new SessionResponse(
                session.id(),
                session.userId(),
                session.appName(),
                skills,
                refs,
                manuals
        );
    }

    @DeleteMapping("/sessions/{sessionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Tag(name = "Sessoes")
    @Operation(summary = "Remove uma sessao e seus artefatos associados")
    public void deleteSession(
            @PathVariable String sessionId,
            @RequestParam(defaultValue = VisualIdentityAgentService.DEFAULT_USER_ID) String userId
    ) {
        agentService.deleteSession(sessionId, userId);
    }

    @GetMapping("/skills")
    @Tag(name = "Skills")
    @Operation(summary = "Lista as skills locais carregadas pelo agente via ADK SkillToolset")
    public List<SkillSummaryResponse> listSkills() {
        return agentService.listLoadedSkills().stream()
                .map(s -> new SkillSummaryResponse(s.name(), s.description()))
                .toList();
    }
}
