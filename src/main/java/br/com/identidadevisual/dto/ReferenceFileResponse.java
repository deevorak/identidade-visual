package br.com.identidadevisual.dto;

import br.com.identidadevisual.service.ReferenceFileRegistry.ReferenceFileMetadata;

import java.time.Instant;

public record ReferenceFileResponse(
        String artifactName,
        String originalFilename,
        String mimeType,
        long sizeBytes,
        String description,
        Instant uploadedAt
) {
    public static ReferenceFileResponse from(ReferenceFileMetadata meta) {
        return new ReferenceFileResponse(
                meta.artifactName(),
                meta.originalFilename(),
                meta.mimeType(),
                meta.sizeBytes(),
                meta.description(),
                meta.uploadedAt()
        );
    }
}
