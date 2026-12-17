package br.com.identidadevisual.exception;

import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Manipulador global de excecoes padronizado em RFC 7807 (ProblemDetail).
 */
@RestControllerAdvice(basePackages = "br.com.identidadevisual.controller")
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final String ERROR_TYPE_PREFIX = "urn:identidade-visual:error:";

    @ExceptionHandler(SessionNotFoundException.class)
    public ProblemDetail handleSessionNotFound(SessionNotFoundException ex) {
        return createProblem(HttpStatus.NOT_FOUND, "session-not-found", "Sessao nao encontrada", ex.getMessage());
    }

    @ExceptionHandler(ArtifactNotFoundException.class)
    public ProblemDetail handleArtifactNotFound(ArtifactNotFoundException ex) {
        return createProblem(HttpStatus.NOT_FOUND, "artifact-not-found", "Artefato nao encontrado", ex.getMessage());
    }

    @ExceptionHandler(InvalidReferenceFileException.class)
    public ProblemDetail handleInvalidReferenceFile(InvalidReferenceFileException ex) {
        return createProblem(HttpStatus.BAD_REQUEST, "invalid-reference-file", "Arquivo de referencia invalido", ex.getMessage());
    }

    @ExceptionHandler(ManualGenerationException.class)
    public ProblemDetail handleManualGeneration(ManualGenerationException ex) {
        return createProblem(HttpStatus.INTERNAL_SERVER_ERROR, "manual-generation-error", "Erro ao gerar manual PDF", ex.getMessage());
    }

    @ExceptionHandler(AgentExecutionException.class)
    public ProblemDetail handleAgentExecution(AgentExecutionException ex) {
        return createProblem(HttpStatus.BAD_GATEWAY, "agent-execution-error", "Falha na execucao do agente ADK", ex.getMessage());
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ProblemDetail handleConstraintViolation(ConstraintViolationException ex) {
        ProblemDetail detail = createProblem(
                HttpStatus.BAD_REQUEST,
                "constraint-violation",
                "Parametros da requisicao invalidos",
                ex.getMessage()
        );
        List<Map<String, String>> violations = ex.getConstraintViolations().stream()
                .map(v -> Map.of(
                        "field", v.getPropertyPath().toString(),
                        "message", v.getMessage()
                ))
                .toList();
        detail.setProperty("errors", violations);
        return detail;
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail handleIllegalArgument(IllegalArgumentException ex) {
        return createProblem(HttpStatus.BAD_REQUEST, "invalid-argument", "Requisicao invalida", ex.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleGenericException(Exception ex) {
        return createProblem(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "internal-error",
                "Erro interno inesperado",
                ex.getMessage() != null ? ex.getMessage() : "Ocorreu um erro inesperado ao processar a requisicao."
        );
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request
    ) {
        ProblemDetail detail = createProblem(
                HttpStatus.BAD_REQUEST,
                "validation-error",
                "Erro de validacao nos dados enviados",
                "Um ou mais campos contem valores invalidos."
        );
        List<Map<String, String>> fieldErrors = ex.getBindingResult().getFieldErrors().stream()
                .map(err -> Map.of(
                        "field", err.getField(),
                        "message", err.getDefaultMessage() != null ? err.getDefaultMessage() : "Valor invalido"
                ))
                .toList();
        detail.setProperty("errors", fieldErrors);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(detail);
    }

    @Override
    protected ResponseEntity<Object> handleMaxUploadSizeExceededException(
            MaxUploadSizeExceededException ex,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request
    ) {
        ProblemDetail detail = createProblem(
                HttpStatus.PAYLOAD_TOO_LARGE,
                "file-too-large",
                "Arquivo excede o tamanho maximo permitido",
                "O tamanho do upload excede o limite configurado na aplicacao."
        );
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE).body(detail);
    }

    private ProblemDetail createProblem(HttpStatus status, String code, String title, String detailMessage) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detailMessage);
        problem.setType(URI.create(ERROR_TYPE_PREFIX + code));
        problem.setTitle(title);
        problem.setProperty("timestamp", Instant.now());
        return problem;
    }
}
