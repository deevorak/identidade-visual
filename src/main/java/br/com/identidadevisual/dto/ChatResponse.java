package br.com.identidadevisual.dto;

import java.util.List;

public record ChatResponse(
        String sessionId,
        String userId,
        String reply,
        List<String> toolsUsed,
        List<ReferenceFileResponse> attachedReferences,
        List<ManualArtifactResponse> generatedManuals
) {
}
