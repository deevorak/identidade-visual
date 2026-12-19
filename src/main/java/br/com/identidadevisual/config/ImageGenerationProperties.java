package br.com.identidadevisual.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Locale;
import java.util.Set;

/**
 * Propriedades de configuracao da geracao de imagens (Nano Banana 3).
 */
@ConfigurationProperties(prefix = "app.image")
public record ImageGenerationProperties(
        String model,
        boolean enabled,
        String defaultSize,
        long timeoutSeconds
) {
    private static final Set<String> VALID_SIZES = Set.of("1K", "2K", "4K");

    public ImageGenerationProperties {
        if (model == null || model.isBlank()) {
            model = "gemini-nano-banana-3";
        }
        defaultSize = normalizeSize(defaultSize);
        if (timeoutSeconds <= 0) {
            timeoutSeconds = 60L;
        }
    }

    public static String normalizeSize(String rawSize) {
        if (rawSize == null || rawSize.isBlank()) {
            return "1K";
        }
        String upper = rawSize.trim().toUpperCase(Locale.ROOT);
        return VALID_SIZES.contains(upper) ? upper : "1K";
    }
}
