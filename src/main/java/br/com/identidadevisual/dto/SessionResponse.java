package br.com.identidadevisual.dto;

import java.util.List;

public record SessionResponse(
        String sessionId,
        String userId,
        String appName,
        List<String> availableSkills,
        List<ReferenceFileResponse> referenceFiles,
        List<ManualArtifactResponse> generatedManuals
) {
}
