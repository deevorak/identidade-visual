package br.com.identidadevisual.image;

/**
 * Contrato para servicos de geracao de imagens de identidade visual.
 */
public interface BrandImageGenerator {

    GeneratedImage generate(ImageGenerationRequest request);

    boolean isEnabled();

    String modelName();
}
