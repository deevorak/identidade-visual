package br.com.identidadevisual.image;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Tipos de ativos visuais suportados na geracao via Nano Banana 3.
 */
public enum BrandAssetType {
    LOGO_SYMBOL_DARK("logo_simbolo_dark", "1:1", "logo-simbolo-dark", "logos"),
    LOGO_SYMBOL_LIGHT("logo_simbolo_light", "1:1", "logo-simbolo-light", "logos"),
    LOGO_HORIZONTAL_DARK("logo_horizontal_dark", "16:9", "logo-horizontal-dark", "logos"),
    LOGO_HORIZONTAL_LIGHT("logo_horizontal_light", "16:9", "logo-horizontal-light", "logos"),
    ICON("icone", "1:1", "icone", "icons"),
    BANNER_OG("banner_og", "16:9", "banner-og", "banners"),
    BANNER_HERO("banner_hero", "16:9", "banner-hero", "banners"),
    SOCIAL_POST("social_post", "4:5", "social-post", "visuals"),
    BRAND_VISUAL("direcao_visual", "16:9", "direcao-visual", "visuals");

    private final String code;
    private final String defaultAspectRatio;
    private final String filePrefix;
    private final String zipFolder;

    BrandAssetType(String code, String defaultAspectRatio, String filePrefix, String zipFolder) {
        this.code = code;
        this.defaultAspectRatio = defaultAspectRatio;
        this.filePrefix = filePrefix;
        this.zipFolder = zipFolder;
    }

    public String code() {
        return code;
    }

    public String defaultAspectRatio() {
        return defaultAspectRatio;
    }

    public String filePrefix() {
        return filePrefix;
    }

    public String zipFolder() {
        return zipFolder;
    }

    public boolean isLogo() {
        return this == LOGO_SYMBOL_DARK
                || this == LOGO_SYMBOL_LIGHT
                || this == LOGO_HORIZONTAL_DARK
                || this == LOGO_HORIZONTAL_LIGHT;
    }

    public boolean isDarkDefault() {
        return this == LOGO_SYMBOL_DARK
                || this == LOGO_HORIZONTAL_DARK
                || this == BANNER_OG
                || this == BANNER_HERO;
    }

    public static BrandAssetType fromCode(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("tipoAtivo nao pode ser vazio.");
        }
        String normalized = Normalizer.normalize(raw.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[\\s-]+", "_");

        for (BrandAssetType type : values()) {
            if (type.code.equals(normalized) || type.name().toLowerCase(Locale.ROOT).equals(normalized)) {
                return type;
            }
        }

        return switch (normalized) {
            case "logo", "logotipo", "logo_simbolo", "simbolo", "monograma", "favicon", "symbol", "mark" -> LOGO_SYMBOL_DARK;
            case "logo_light", "simbolo_light", "monograma_light", "logo_claro" -> LOGO_SYMBOL_LIGHT;
            case "logo_horizontal", "horizontal", "wordmark", "wordmark_dark" -> LOGO_HORIZONTAL_DARK;
            case "wordmark_light", "horizontal_light" -> LOGO_HORIZONTAL_LIGHT;
            case "icon", "icons", "icones", "icone_ui" -> ICON;
            case "banner", "og", "opengraph", "linkedin_banner", "banner_linkedin" -> BANNER_OG;
            case "hero", "hero_banner", "capa_site" -> BANNER_HERO;
            case "instagram", "post", "carrossel", "social", "slide" -> SOCIAL_POST;
            case "foto", "fotografia", "moodboard", "visual", "imagem", "brand_visual" -> BRAND_VISUAL;
            default -> throw new IllegalArgumentException(
                    "tipoAtivo desconhecido: '%s'. Use um de: logo_simbolo_dark, logo_simbolo_light, "
                            .formatted(raw)
                            + "logo_horizontal_dark, logo_horizontal_light, icone, banner_og, banner_hero, social_post, direcao_visual."
            );
        };
    }
}
