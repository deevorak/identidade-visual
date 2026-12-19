package br.com.identidadevisual.image;

import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Constroi prompts estruturados de direcao de arte para o modelo Nano Banana 3,
 * especializados por tipo de ativo visual (logotipos, icones, banners, social e fotografia).
 */
@Component
public class BrandImagePromptBuilder {

    public record PromptContext(
            BrandAssetType assetType,
            String brandName,
            String visualDescription,
            String colorsHex,
            String backgroundMode,
            Integer borderRadiusPx,
            String styleNotes,
            String restrictions,
            boolean hasReferenceImage
    ) {
        public PromptContext {
            if (assetType == null) {
                throw new IllegalArgumentException("assetType obrigatorio.");
            }
            if (brandName == null || brandName.isBlank()) {
                brandName = "Brand";
            }
            if (visualDescription == null || visualDescription.isBlank()) {
                visualDescription = "Modern, crisp visual identity asset aligned with brand positioning.";
            }
        }
    }

    public String build(PromptContext ctx) {
        StringBuilder sb = new StringBuilder();
        String bgDirective = resolveBackgroundDirective(ctx.assetType(), ctx.backgroundMode());

        switch (ctx.assetType()) {
            case LOGO_SYMBOL_DARK, LOGO_SYMBOL_LIGHT -> {
                sb.append("Design a refined, production-ready brand LOGO SYMBOL / MONOGRAM for \"")
                        .append(ctx.brandName()).append("\".\n");
                sb.append("Art direction: ").append(ctx.visualDescription()).append("\n");
                sb.append("Composition: Single iconic symbol centered with generous clear margin (at least 18% padding on all sides), clean geometric construction, balanced optical weight, instantly legible at 16x16px favicon size.\n");
                sb.append("Style rules: Flat crisp vector-grade graphic design, clean sharp edges, solid colors or subtle disciplined tonal accents, zero 3D mockups, zero paper/wall/office background textures, zero photorealistic shadows, zero bevels, zero watermarks.\n");
                sb.append("Background: ").append(bgDirective).append("\n");
                if (ctx.hasReferenceImage()) {
                    sb.append("Reference fidelity: Preserve the EXACT geometry, proportions, and iconic silhouette of the provided reference logo image; adapt only the color contrast and background surface as instructed.\n");
                }
            }
            case LOGO_HORIZONTAL_DARK, LOGO_HORIZONTAL_LIGHT -> {
                sb.append("Design a refined, production-ready HORIZONTAL BRAND LOGO (symbol on the left + exact wordmark text \"")
                        .append(ctx.brandName()).append("\" on the right) in a wide lockup.\n");
                sb.append("Art direction: ").append(ctx.visualDescription()).append("\n");
                sb.append("Composition: Balanced horizontal lockup centered with generous padding, symbol on the left separated by clean breathing space from the wordmark typography on the right. Spell the brand name EXACTLY as written: \"")
                        .append(ctx.brandName()).append("\".\n");
                sb.append("Style rules: Flat crisp vector-grade corporate identity design, razor-sharp typography, uniform optical alignment, zero 3D mockups, zero wall/stationery photos, zero drop shadows, zero watermarks.\n");
                sb.append("Background: ").append(bgDirective).append("\n");
                if (ctx.hasReferenceImage()) {
                    sb.append("Reference fidelity: Reuse the EXACT symbol/mark from the provided reference image on the left side of the horizontal lockup and pair it with clean matching typography for \"")
                            .append(ctx.brandName()).append("\".\n");
                }
            }
            case ICON -> {
                sb.append("Design a single minimalist UI BRAND ICON representing: ")
                        .append(ctx.visualDescription()).append(" (for brand \"").append(ctx.brandName()).append("\").\n");
                sb.append("Composition: One single centered icon on a clean 1:1 square canvas with generous padding (20% margin on all sides). NO text, NO letters, NO labels inside the icon.\n");
                sb.append("Style rules: Clean modern linear or geometric icon design, consistent stroke weight (1.5px-2px visual feel), crisp rounded or sharp terminals matching the brand geometry, cohesive color contrast, zero 3D renders, zero clutter, zero watermarks.\n");
                sb.append("Background: ").append(bgDirective).append("\n");
                if (ctx.hasReferenceImage()) {
                    sb.append("Reference fidelity: Match the visual language, stroke weight, and aesthetic polish of the provided reference asset.\n");
                }
            }
            case BANNER_OG -> {
                sb.append("Design a polished editorial OpenGraph / LinkedIn brand banner (16:9 widescreen) for \"")
                        .append(ctx.brandName()).append("\".\n");
                sb.append("Art direction: ").append(ctx.visualDescription()).append("\n");
                sb.append("Composition: Executive widescreen layout with strong visual hierarchy, clean focal point, generous negative space (calm area/scrim suitable for headlines), crisp modern brand graphics or authentic editorial imagery. No cluttered text walls, no watermarks, no cheesy stock photo tropes.\n");
                sb.append("Background: ").append(bgDirective).append("\n");
                if (ctx.hasReferenceImage()) {
                    sb.append("Reference fidelity: Harmonize colors, geometry, and visual identity with the provided brand reference image.\n");
                }
            }
            case BANNER_HERO -> {
                sb.append("Design a high-craft website HERO banner visual (16:9) for \"")
                        .append(ctx.brandName()).append("\".\n");
                sb.append("Art direction: ").append(ctx.visualDescription()).append("\n");
                sb.append("Composition: Above-the-fold hero visual with clear focal subject on one side and calm breathable surface/scrim on the opposite side for H1 headline and CTA readability. Authentic, contemporary, anti-cliche art direction. Zero watermarks.\n");
                sb.append("Background: ").append(bgDirective).append("\n");
                if (ctx.hasReferenceImage()) {
                    sb.append("Reference fidelity: Keep strict visual consistency with the provided brand reference image.\n");
                }
            }
            case SOCIAL_POST -> {
                sb.append("Design an editorial Instagram portrait social post visual (4:5 ratio) for \"")
                        .append(ctx.brandName()).append("\".\n");
                sb.append("Art direction: ").append(ctx.visualDescription()).append("\n");
                sb.append("Composition: Clean 4:5 vertical editorial grid with safe outer margins (8%), strong contrast, modern typography-ready negative space, crisp brand accents. Avoid clutter, cliches, or watermarks.\n");
                sb.append("Background: ").append(bgDirective).append("\n");
                if (ctx.hasReferenceImage()) {
                    sb.append("Reference fidelity: Align the visual style and palette strictly with the provided brand reference image.\n");
                }
            }
            case BRAND_VISUAL -> {
                sb.append("Create an authentic editorial brand photography / visual direction reference (16:9) for \"")
                        .append(ctx.brandName()).append("\".\n");
                sb.append("Art direction: ").append(ctx.visualDescription()).append("\n");
                sb.append("Composition: Natural balanced lighting, realistic textures, refined color grading strictly harmonized with the brand palette, generous breathing room for editorial overlay/scrim. No cheesy stock poses, no neon sci-fi cliches, no 3D glowing robots, no text overlays, no watermarks.\n");
                if (ctx.hasReferenceImage()) {
                    sb.append("Reference fidelity: Match the color mood and aesthetic cues of the provided brand reference image.\n");
                }
            }
        }

        if (ctx.colorsHex() != null && !ctx.colorsHex().isBlank()) {
            sb.append("Official color palette (use strictly): ").append(ctx.colorsHex().trim()).append(".\n");
        }
        if (ctx.borderRadiusPx() != null) {
            if (ctx.borderRadiusPx() == 0) {
                sb.append("Geometry cue: Sharp architectural 0px corners, clean rectilinear precision.\n");
            } else {
                sb.append("Geometry cue: Controlled corner radius around ").append(ctx.borderRadiusPx()).append("px.\n");
            }
        }
        if (ctx.styleNotes() != null && !ctx.styleNotes().isBlank()) {
            sb.append("Additional style guidance: ").append(ctx.styleNotes().trim()).append(".\n");
        }
        if (ctx.restrictions() != null && !ctx.restrictions().isBlank()) {
            sb.append("Strictly avoid: ").append(ctx.restrictions().trim()).append(".\n");
        }
        return sb.toString().trim();
    }

    private static String resolveBackgroundDirective(BrandAssetType assetType, String rawMode) {
        String mode = rawMode == null ? "" : rawMode.trim().toLowerCase(Locale.ROOT);
        if (mode.contains("transp")) {
            return "Clean solid flat neutral background with crisp isolated subject edges suitable for transparent cutout.";
        }
        if (mode.contains("light") || mode.contains("claro") || mode.contains("branco")) {
            return "Solid clean crisp light background (e.g. off-white / brand light canvas) with high contrast foreground.";
        }
        if (mode.contains("dark") || mode.contains("escuro") || mode.contains("preto")) {
            return "Solid deep clean dark background (brand dark canvas) with high contrast luminous foreground.";
        }
        return assetType.isDarkDefault()
                ? "Solid deep clean dark background (brand dark canvas) with high contrast foreground."
                : "Solid clean crisp light background (brand light canvas) with high contrast foreground.";
    }
}
