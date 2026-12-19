package br.com.identidadevisual.pdf;

import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * URIs data:image/...;base64,... ja validadas e resolvidas a partir da sessao atual
 * para incorporacao segura no Manual Editorial PDF de 16 paginas.
 */
public record ResolvedBrandAssets(
        String logoSimboloDarkUri,
        String logoSimboloLightUri,
        String logoHorizontalDarkUri,
        String logoHorizontalLightUri,
        List<String> iconUris,
        String direcaoVisualUri,
        String bannerOgUri,
        String socialPostUri
) {
    public static final ResolvedBrandAssets EMPTY = new ResolvedBrandAssets(
            null, null, null, null, List.of(), null, null, null
    );

    public ResolvedBrandAssets {
        iconUris = iconUris == null
                ? List.of()
                : Collections.unmodifiableList(new ArrayList<>(iconUris));
    }

    public boolean hasLogos() {
        return isPresent(logoSimboloDarkUri)
                || isPresent(logoSimboloLightUri)
                || isPresent(logoHorizontalDarkUri)
                || isPresent(logoHorizontalLightUri);
    }

    public boolean hasIcons() {
        return iconUris.stream().anyMatch(ResolvedBrandAssets::isPresent);
    }

    public boolean hasAnyRasterAsset() {
        return hasLogos()
                || hasIcons()
                || isPresent(direcaoVisualUri)
                || isPresent(bannerOgUri)
                || isPresent(socialPostUri);
    }

    public String iconUriAt(int index) {
        if (index < 0 || index >= iconUris.size()) {
            return null;
        }
        String uri = iconUris.get(index);
        return isPresent(uri) ? uri : null;
    }

    public int countResolvedAssets() {
        int count = 0;
        if (isPresent(logoSimboloDarkUri)) count++;
        if (isPresent(logoSimboloLightUri)) count++;
        if (isPresent(logoHorizontalDarkUri)) count++;
        if (isPresent(logoHorizontalLightUri)) count++;
        for (String uri : iconUris) {
            if (isPresent(uri)) count++;
        }
        if (isPresent(direcaoVisualUri)) count++;
        if (isPresent(bannerOgUri)) count++;
        if (isPresent(socialPostUri)) count++;
        return count;
    }

    public static String toDataUri(byte[] bytes, String rawMimeType) {
        if (bytes == null || bytes.length == 0) {
            return null;
        }
        String mime = rawMimeType == null ? "image/png" : rawMimeType.trim().toLowerCase(Locale.ROOT);
        if (!"image/png".equals(mime) && !"image/jpeg".equals(mime) && !"image/webp".equals(mime)) {
            return null;
        }
        return "data:" + mime + ";base64," + Base64.getEncoder().encodeToString(bytes);
    }

    public static boolean isAllowedDataUri(String uri) {
        return uri != null && (uri.startsWith("data:image/png;base64,")
                || uri.startsWith("data:image/jpeg;base64,")
                || uri.startsWith("data:image/webp;base64,"));
    }

    static boolean isPresent(String value) {
        return value != null && !value.isBlank();
    }
}
