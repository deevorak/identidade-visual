package br.com.identidadevisual.exception;

/**
 * Lancada quando ocorre falha na composicao ou renderizacao do manual em PDF.
 */
public class ManualGenerationException extends RuntimeException {
    public ManualGenerationException(String message, Throwable cause) {
        super(message, cause);
    }
}
