package br.com.identidadevisual.exception;

/**
 * Excecao lancada quando a geracao de imagem via modelo generativo falha ou esta desabilitada.
 */
public class ImageGenerationException extends RuntimeException {

    public ImageGenerationException(String message) {
        super(message);
    }

    public ImageGenerationException(String message, Throwable cause) {
        super(message, cause);
    }
}
