package br.com.identidadevisual.image;

/**
 * Requisicao de geracao de imagem para o modelo Nano Banana 3.
 */
public record ImageGenerationRequest(
        BrandAssetType assetType,
        String brandName,
        String visualPrompt,
        String aspectRatio,
        String imageSize,
        byte[] referenceImageBytes,
        String referenceMimeType
) {
    public boolean hasReferenceImage() {
        return referenceImageBytes != null && referenceImageBytes.length > 0;
    }

    public String resolvedAspectRatio() {
        if (aspectRatio != null && !aspectRatio.isBlank()) {
            return aspectRatio.trim();
        }
        return assetType != null ? assetType.defaultAspectRatio() : "1:1";
    }
}
