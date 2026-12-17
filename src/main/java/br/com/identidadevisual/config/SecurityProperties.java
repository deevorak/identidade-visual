package br.com.identidadevisual.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Propriedades de autenticacao por API Key e controle de taxa (Rate Limiting).
 */
@ConfigurationProperties(prefix = "app.security")
public record SecurityProperties(
        boolean apiKeyEnabled,
        String apiKey,
        boolean rateLimitEnabled,
        int requestsPerMinute,
        int chatRequestsPerMinute
) {
    public SecurityProperties {
        if (apiKey == null) {
            apiKey = "";
        }
        if (requestsPerMinute <= 0) {
            requestsPerMinute = 60;
        }
        if (chatRequestsPerMinute <= 0) {
            chatRequestsPerMinute = 15;
        }
    }
}
