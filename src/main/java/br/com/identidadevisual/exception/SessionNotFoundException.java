package br.com.identidadevisual.exception;

/**
 * Lancada quando a sessao solicitada nao existe para o usuario informado.
 */
public class SessionNotFoundException extends RuntimeException {
    public SessionNotFoundException(String sessionId, String userId) {
        super("Sessao '%s' nao encontrada para o usuario '%s'.".formatted(sessionId, userId));
    }
}
