package br.com.identidadevisual.exception;

/**
 * Lancada quando um arquivo de referencia enviado e invalido, vazio ou possui formato nao suportado.
 */
public class InvalidReferenceFileException extends RuntimeException {
    public InvalidReferenceFileException(String message) {
        super(message);
    }
}
