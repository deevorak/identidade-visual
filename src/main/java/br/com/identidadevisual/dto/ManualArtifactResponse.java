package br.com.identidadevisual.dto;

import br.com.identidadevisual.service.ManualArtifactRegistry.GeneratedManualMetadata;

import java.time.Instant;

public record ManualArtifactResponse(
        String artifactName,
        String brandName,
        String version,
        long sizeBytes,
        String downloadUrl,
        Instant generatedAt
) {
    public static ManualArtifactResponse from(GeneratedManualMetadata meta) {
        return new ManualArtifactResponse(
                meta.artifactName(),
                meta.brandName(),
                meta.version(),
                meta.sizeBytes(),
                meta.downloadUrl(),
                meta.generatedAt()
        );
    }
}
