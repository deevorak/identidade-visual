package br.com.identidadevisual.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Propriedades de ciclo de vida e expiracao (TTL) de sessoes e artefatos.
 */
@ConfigurationProperties(prefix = "app.session")
public record SessionLifecycleProperties(
        long ttlMinutes,
        long cleanupIntervalMs,
        boolean cleanupEnabled
) {
    public SessionLifecycleProperties {
        if (ttlMinutes <= 0) {
            ttlMinutes = 120L;
        }
        if (cleanupIntervalMs <= 0) {
            cleanupIntervalMs = 300_000L;
        }
    }
}
