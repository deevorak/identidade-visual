package br.com.identidadevisual.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Propriedades de configuracao do agente de identidade visual.
 */
@ConfigurationProperties(prefix = "app.agent")
public record AgentProperties(
        String appName,
        String model,
        String skillsPath,
        String storagePath,
        long maxFileSizeBytes,
        long turnTimeoutSeconds
) {
    public AgentProperties {
        if (appName == null || appName.isBlank()) {
            appName = "identidade-visual";
        }
        if (model == null || model.isBlank()) {
            model = "gemini-3.8-flash";
        }
        if (skillsPath == null || skillsPath.isBlank()) {
            skillsPath = "skills";
        }
        if (storagePath == null || storagePath.isBlank()) {
            storagePath = "storage/manuals";
        }
        if (maxFileSizeBytes <= 0) {
            maxFileSizeBytes = 15L * 1024 * 1024;
        }
        if (turnTimeoutSeconds <= 0) {
            turnTimeoutSeconds = 120L;
        }
    }
}
