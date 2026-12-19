package br.com.identidadevisual.image;

/**
 * Resultado da geracao de imagem contendo os bytes validados e metadados.
 */
public record GeneratedImage(
        byte[] bytes,
        String mimeType,
        int width,
        int height,
        String modelUsed,
        String textNotes
) {
}
