package br.com.identidadevisual.exception;

/**
 * Lancada quando ha erro ao invocar o agente ADK ou o provedor Gemini.
 */
public class AgentExecutionException extends RuntimeException {
    public AgentExecutionException(String message, Throwable cause) {
        super(message, cause);
    }
}
