package br.com.identidadevisual.pdf;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Attribute;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.parser.Parser;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Gera os artefatos complementares do Design System a partir de BrandManualSpec:
 * design-tokens.css, DESIGN.md e logotipos SVG vetoriais.
 */
@Component
public class BrandArtifactsGenerator {

    private static final Pattern EXTERNAL_CSS_URL_PATTERN = Pattern.compile("url\\(\\s*['\"]?(?!#)", Pattern.CASE_INSENSITIVE);

    public String generateDesignTokensCss(BrandManualSpec raw) {
        BrandManualSpec s = raw.resolved();
        String dispFallback = "serif".equalsIgnoreCase(s.estiloDisplay())
                ? "Georgia, 'Times New Roman', serif"
                : "system-ui, -apple-system, BlinkMacSystemFont, 'Segoe UI', sans-serif";
        String bodyFallback = "system-ui, -apple-system, BlinkMacSystemFont, 'Segoe UI', sans-serif";
        int r = s.raioBordaPx();

        return """
                /* ==========================================================================
                   %s — Design System Tokens
                   Sistema: %s | Padrao: %s Mode
                   Versao: %s | %s
                   ========================================================================== */

                :root {
                  color-scheme: %s;

                  /* Tipografia */
                  --font-display: '%s', %s;
                  --font-body: '%s', %s;
                  --font-mono: 'JetBrains Mono', ui-monospace, SFMono-Regular, Menlo, monospace;

                  /* Escala Tipografica */
                  --text-display: clamp(2.25rem, 4.5vw, 3.75rem);
                  --text-h1: clamp(2rem, 3.2vw, 2.75rem);
                  --text-h2: clamp(1.625rem, 2.4vw, 2.25rem);
                  --text-h3: 1.5rem;
                  --text-body: 1.0625rem;
                  --text-sm: 0.875rem;
                  --text-xs: 0.75rem;

                  /* Espacamento Base (4px / 8px) */
                  --space-xs: 0.25rem;
                  --space-sm: 0.5rem;
                  --space-md: 1rem;
                  --space-lg: 1.5rem;
                  --space-xl: 2.5rem;
                  --space-2xl: 4rem;

                  /* Geometria */
                  --radius-sm: %dpx;
                  --radius-md: %dpx;
                  --radius-lg: %dpx;

                  /* Paleta Light */
                  --brand-primary-light: %s;
                  --brand-secondary-light: %s;
                  --accent-primary-light: %s;
                  --accent-secondary-light: %s;
                  --bg-canvas-light: %s;
                  --bg-surface-light: %s;
                  --ink-primary-light: %s;
                  --ink-muted-light: %s;
                  --status-success-light: %s;
                  --status-error-light: %s;

                  /* Paleta Dark */
                  --brand-primary-dark: %s;
                  --brand-secondary-dark: %s;
                  --accent-primary-dark: %s;
                  --accent-secondary-dark: %s;
                  --bg-canvas-dark: %s;
                  --bg-surface-dark: %s;
                  --bg-card-dark: %s;
                  --ink-primary-dark: %s;
                  --ink-muted-dark: %s;
                  --status-success-dark: %s;
                  --status-error-dark: %s;

                  /* Tokens Ativos (Modo Padrao: %s) */
                  --bg-canvas: %s;
                  --bg-surface: %s;
                  --ink-primary: %s;
                  --ink-muted: %s;
                  --accent-primary: %s;
                  --accent-secondary: %s;
                  --status-success: %s;
                  --status-error: %s;
                }

                @supports (color: light-dark(white, black)) {
                  :root {
                    --bg-canvas: light-dark(var(--bg-canvas-light), var(--bg-canvas-dark));
                    --bg-surface: light-dark(var(--bg-surface-light), var(--bg-surface-dark));
                    --ink-primary: light-dark(var(--ink-primary-light), var(--ink-primary-dark));
                    --ink-muted: light-dark(var(--ink-muted-light), var(--ink-muted-dark));
                    --accent-primary: light-dark(var(--accent-primary-light), var(--accent-primary-dark));
                    --accent-secondary: light-dark(var(--accent-secondary-light), var(--accent-secondary-dark));
                    --status-success: light-dark(var(--status-success-light), var(--status-success-dark));
                    --status-error: light-dark(var(--status-error-light), var(--status-error-dark));
                  }
                }

                .light, [data-theme="light"] {
                  color-scheme: light;
                  --bg-canvas: var(--bg-canvas-light);
                  --bg-surface: var(--bg-surface-light);
                  --ink-primary: var(--ink-primary-light);
                  --ink-muted: var(--ink-muted-light);
                  --accent-primary: var(--accent-primary-light);
                  --accent-secondary: var(--accent-secondary-light);
                  --status-success: var(--status-success-light);
                  --status-error: var(--status-error-light);
                }

                .dark, [data-theme="dark"] {
                  color-scheme: dark;
                  --bg-canvas: var(--bg-canvas-dark);
                  --bg-surface: var(--bg-surface-dark);
                  --ink-primary: var(--ink-primary-dark);
                  --ink-muted: var(--ink-muted-dark);
                  --accent-primary: var(--accent-primary-dark);
                  --accent-secondary: var(--accent-secondary-dark);
                  --status-success: var(--status-success-dark);
                  --status-error: var(--status-error-dark);
                }

                /* Tailwind v4 (@theme inline)
                @theme inline {
                  --color-canvas: var(--bg-canvas);
                  --color-surface: var(--bg-surface);
                  --color-ink: var(--ink-primary);
                  --color-accent: var(--accent-primary);
                  --font-display: var(--font-display);
                  --font-sans: var(--font-body);
                }
                */
                """.formatted(
                s.nomeMarca(), s.bigIdea(), s.modoPadrao().toUpperCase(Locale.ROOT),
                s.versao(), s.data(),
                s.modoPadrao().toLowerCase(Locale.ROOT),
                s.fonteDisplay(), dispFallback,
                s.fonteCorpo(), bodyFallback,
                r, r, r,
                s.primaria(), s.secundaria(), s.destaqueLight(), s.accentSecundarioLight(),
                s.bgCanvasLight(), s.bgSurfaceLight(), s.textoLight(), s.mutedLight(),
                s.sucessoLight(), s.erroLight(),
                s.primaria(), s.secundaria(), s.destaqueDark(), s.accentSecundarioDark(),
                s.bgCanvasDark(), s.bgSurfaceDark(), s.bgCardDark(), s.textoDark(), s.mutedDark(),
                s.sucessoDark(), s.erroDark(),
                s.modoPadrao().toUpperCase(Locale.ROOT),
                "dark".equalsIgnoreCase(s.modoPadrao()) ? "var(--bg-canvas-dark)" : "var(--bg-canvas-light)",
                "dark".equalsIgnoreCase(s.modoPadrao()) ? "var(--bg-surface-dark)" : "var(--bg-surface-light)",
                "dark".equalsIgnoreCase(s.modoPadrao()) ? "var(--ink-primary-dark)" : "var(--ink-primary-light)",
                "dark".equalsIgnoreCase(s.modoPadrao()) ? "var(--ink-muted-dark)" : "var(--ink-muted-light)",
                "dark".equalsIgnoreCase(s.modoPadrao()) ? "var(--accent-primary-dark)" : "var(--accent-primary-light)",
                "dark".equalsIgnoreCase(s.modoPadrao()) ? "var(--accent-secondary-dark)" : "var(--accent-secondary-light)",
                "dark".equalsIgnoreCase(s.modoPadrao()) ? "var(--status-success-dark)" : "var(--status-success-light)",
                "dark".equalsIgnoreCase(s.modoPadrao()) ? "var(--status-error-dark)" : "var(--status-error-light)"
        );
    }

    public String generateDesignMarkdown(BrandManualSpec raw) {
        BrandManualSpec s = raw.resolved();
        double ratioDarkText = ColorMath.contrastRatio(s.textoDark(), s.bgCanvasDark());
        double ratioLightText = ColorMath.contrastRatio(s.textoLight(), s.bgCanvasLight());
        String ctaDarkText = ColorMath.isLight(s.destaqueDark()) ? s.bgCanvasDark() : "#FFFFFF";
        String ctaLightText = ColorMath.isLight(s.destaqueLight()) ? s.textoLight() : "#FFFFFF";
        double ratioCtaDark = ColorMath.contrastRatio(ctaDarkText, s.destaqueDark());
        double ratioCtaLight = ColorMath.contrastRatio(ctaLightText, s.destaqueLight());

        StringBuilder sb = new StringBuilder();
        sb.append("---\n");
        sb.append("name: \"").append(s.nomeMarca()).append(" — ").append(s.bigIdea()).append("\"\n");
        sb.append("version: \"").append(s.versao()).append("\"\n");
        sb.append("colorMode: \"").append(s.modoPadrao().toUpperCase(Locale.ROOT)).append("\"\n");
        sb.append("headlineFont: \"").append(s.fonteDisplay()).append("\"\n");
        sb.append("bodyFont: \"").append(s.fonteCorpo()).append("\"\n");
        sb.append("borderRadius: \"").append(s.raioBordaPx()).append("px\"\n");
        sb.append("colors:\n");
        sb.append("  primary: \"").append(s.primaria()).append("\"\n");
        sb.append("  secondary: \"").append(s.secundaria()).append("\"\n");
        sb.append("  accentLight: \"").append(s.destaqueLight()).append("\"\n");
        sb.append("  accentDark: \"").append(s.destaqueDark()).append("\"\n");
        sb.append("---\n\n");
        sb.append("# DESIGN.md — ").append(s.nomeMarca()).append("\n\n");
        sb.append("## 1. Posicionamento & Big Idea\n");
        sb.append("- **Big Idea:** ").append(s.bigIdea()).append(" — ").append(s.descricaoBigIdea()).append("\n");
        sb.append("- **Tagline:** ").append(s.tagline()).append("\n");
        sb.append("- **Arquétipo:** ").append(s.arquetipo()).append(" — ").append(s.arquetipoResumo()).append("\n\n");
        sb.append("## 2. Paleta & Contraste WCAG 2.1\n");
        sb.append("| Contexto | Par (Frente / Fundo) | Razão | Nível |\n");
        sb.append("| :--- | :--- | :--- | :--- |\n");
        sb.append("| Dark Body | `").append(s.textoDark()).append("` / `").append(s.bgCanvasDark()).append("` | ")
                .append(ColorMath.formatRatioPt(ratioDarkText)).append(" | ").append(ColorMath.wcagBadge(ratioDarkText)).append(" |\n");
        sb.append("| Dark CTA | `").append(ctaDarkText).append("` / `").append(s.destaqueDark()).append("` | ")
                .append(ColorMath.formatRatioPt(ratioCtaDark)).append(" | ").append(ColorMath.wcagBadge(ratioCtaDark)).append(" |\n");
        sb.append("| Light Body | `").append(s.textoLight()).append("` / `").append(s.bgCanvasLight()).append("` | ")
                .append(ColorMath.formatRatioPt(ratioLightText)).append(" | ").append(ColorMath.wcagBadge(ratioLightText)).append(" |\n");
        sb.append("| Light CTA | `").append(ctaLightText).append("` / `").append(s.destaqueLight()).append("` | ")
                .append(ColorMath.formatRatioPt(ratioCtaLight)).append(" | ").append(ColorMath.wcagBadge(ratioCtaLight)).append(" |\n\n");
        sb.append("## 3. Tipografia\n");
        sb.append("- **Display / Títulos:** ").append(s.fonteDisplay()).append(" (").append(s.fonteDisplayPesos()).append(")\n");
        sb.append("- **Corpo / UI:** ").append(s.fonteCorpo()).append(" (").append(s.fonteCorpoPesos()).append(")\n\n");
        sb.append("## 4. Above the Fold & Rotas\n");
        sb.append("- **H1:** ").append(s.heroH1()).append("\n");
        sb.append("- **Subtítulo:** ").append(s.heroSubtitulo()).append("\n");
        sb.append("- **CTA Primário:** ").append(s.ctaPrimario()).append(" | **CTA Secundário:** ").append(s.ctaSecundario()).append("\n");
        return sb.toString();
    }

    public String generateMonogramSvg(BrandManualSpec raw, boolean dark) {
        BrandManualSpec s = raw.resolved();
        if (dark && s.monogramaSvgInline() != null && s.monogramaSvgInline().contains("<svg")) {
            return normalizeInlineSvg(s.monogramaSvgInline(), 128, 128);
        }
        String bg = dark ? s.bgCanvasDark() : s.bgCanvasLight();
        String border = dark ? s.secundaria() : "#CBD5E1";
        String topBar = dark ? s.destaqueDark() : s.destaqueLight();
        String fg = dark ? s.textoDark() : s.primaria();
        String node = dark ? s.accentSecundarioDark() : s.accentSecundarioLight();
        int r = s.raioBordaPx();

        return """
                <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 64 64" width="128" height="128" role="img" aria-label="%s">
                  <rect x="0" y="0" width="64" height="64" rx="%d" fill="%s"/>
                  <rect x="1" y="1" width="62" height="62" rx="%d" fill="none" stroke="%s" stroke-width="1.5"/>
                  <rect x="0" y="0" width="64" height="3.5" fill="%s"/>
                  <rect x="52" y="10" width="5" height="5" fill="%s"/>
                  <text x="30" y="42" text-anchor="middle" font-family="Helvetica, Arial, sans-serif" font-size="25" font-weight="bold" letter-spacing="1" fill="%s">%s</text>
                </svg>
                """.formatted(
                escapeXml(s.nomeMarca()),
                r, bg, r, border, topBar, node, fg, escapeXml(s.monogramaLetras())
        );
    }

    public String generateHorizontalLogoSvg(BrandManualSpec raw, boolean dark, String monoOverride) {
        BrandManualSpec s = raw.resolved();
        int markSize = 64;
        String markBody = extractInnerSvgOrFallback(s, dark, monoOverride);
        String nameColor = monoOverride != null ? monoOverride : (dark ? s.textoDark() : s.textoLight());
        String descColor = monoOverride != null ? monoOverride : (dark ? s.destaqueDark() : s.destaqueLight());

        List<String> lines = s.wordmarkLinhas();
        StringBuilder textSvg = new StringBuilder();
        if (lines.size() >= 2) {
            textSvg.append("""
                    <text x="84" y="24" font-family="Helvetica, Arial, sans-serif" font-size="20" font-weight="bold" letter-spacing="2.8" fill="%s">%s</text>
                    <text x="84" y="46" font-family="Helvetica, Arial, sans-serif" font-size="20" font-weight="bold" letter-spacing="3.2" fill="%s">%s</text>
                    <text x="84" y="61" font-family="Helvetica, Arial, sans-serif" font-size="9.5" font-weight="bold" letter-spacing="1.6" fill="%s">%s</text>
                    """.formatted(
                    nameColor, escapeXml(lines.get(0)),
                    nameColor, escapeXml(lines.get(1)),
                    descColor, escapeXml(s.wordmarkDescritor().toUpperCase(Locale.ROOT))
            ));
        } else {
            textSvg.append("""
                    <text x="84" y="34" font-family="Helvetica, Arial, sans-serif" font-size="20" font-weight="bold" letter-spacing="2.5" fill="%s">%s</text>
                    <text x="84" y="54" font-family="Helvetica, Arial, sans-serif" font-size="9.5" font-weight="bold" letter-spacing="1.8" fill="%s">%s</text>
                    """.formatted(
                    nameColor, escapeXml(lines.get(0)),
                    descColor, escapeXml(s.wordmarkDescritor().toUpperCase(Locale.ROOT))
            ));
        }

        return """
                <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 360 %d" width="360" height="%d">
                  <g transform="translate(0, 0)">%s</g>
                  %s
                </svg>
                """.formatted(markSize, markSize, markBody, textSvg.toString());
    }

    public String normalizeInlineSvg(String rawSvg, int widthPx, int heightPx) {
        Document doc = Jsoup.parse(rawSvg, "", Parser.xmlParser());
        sanitizeSvgDocument(doc);
        Element svg = doc.selectFirst("svg");
        if (svg == null) {
            return "";
        }
        if (!svg.hasAttr("xmlns")) {
            svg.attr("xmlns", "http://www.w3.org/2000/svg");
        }
        if (!svg.hasAttr("viewBox")) {
            svg.attr("viewBox", "0 0 64 64");
        }
        svg.attr("width", String.valueOf(widthPx));
        svg.attr("height", String.valueOf(heightPx));
        doc.outputSettings().syntax(Document.OutputSettings.Syntax.xml).prettyPrint(false);
        return svg.outerHtml();
    }

    private String extractInnerSvgOrFallback(BrandManualSpec s, boolean dark, String monoOverride) {
        if (monoOverride == null && dark && s.monogramaSvgInline() != null && s.monogramaSvgInline().contains("<svg")) {
            Document doc = Jsoup.parse(s.monogramaSvgInline(), "", Parser.xmlParser());
            sanitizeSvgDocument(doc);
            Element svg = doc.selectFirst("svg");
            if (svg != null) {
                if (!svg.hasAttr("xmlns")) {
                    svg.attr("xmlns", "http://www.w3.org/2000/svg");
                }
                svg.attr("width", "64");
                svg.attr("height", "64");
                doc.outputSettings().syntax(Document.OutputSettings.Syntax.xml).prettyPrint(false);
                return svg.outerHtml();
            }
        }
        String bg = monoOverride != null ? "none" : (dark ? s.bgCanvasDark() : s.bgCanvasLight());
        String border = monoOverride != null ? monoOverride : (dark ? s.secundaria() : "#CBD5E1");
        String topBar = monoOverride != null ? monoOverride : (dark ? s.destaqueDark() : s.destaqueLight());
        String fg = monoOverride != null ? monoOverride : (dark ? s.textoDark() : s.primaria());
        String node = monoOverride != null ? monoOverride : (dark ? s.accentSecundarioDark() : s.accentSecundarioLight());
        int r = s.raioBordaPx();

        return """
                <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 64 64" width="64" height="64">
                  <rect x="0" y="0" width="64" height="64" rx="%d" fill="%s"/>
                  <rect x="1" y="1" width="62" height="62" rx="%d" fill="none" stroke="%s" stroke-width="1.5"/>
                  <rect x="0" y="0" width="64" height="3.5" fill="%s"/>
                  <rect x="52" y="10" width="5" height="5" fill="%s"/>
                  <text x="30" y="42" text-anchor="middle" font-family="Helvetica, Arial, sans-serif" font-size="25" font-weight="bold" fill="%s">%s</text>
                </svg>
                """.formatted(r, bg, r, border, topBar, node, fg, escapeXml(s.monogramaLetras()));
    }

    static String escapeXml(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    private static void sanitizeSvgDocument(Document doc) {
        doc.select("script, foreignObject, color-profile, image, feImage, font, font-face, font-face-src, font-face-uri, iframe, object, embed, a, handler, set, animate, animateTransform, animateMotion").remove();
        for (Element styleEl : doc.select("style")) {
            String css = styleEl.data() + styleEl.text();
            if (hasUnsafeCssValue(css)) {
                styleEl.remove();
            }
        }
        for (Element el : doc.getAllElements()) {
            for (Attribute attr : List.copyOf(el.attributes().asList())) {
                String key = attr.getKey().toLowerCase(Locale.ROOT);
                String val = attr.getValue() != null ? attr.getValue().trim() : "";
                String lowerVal = val.toLowerCase(Locale.ROOT);

                if (key.equals("xml:base") || key.endsWith(":base") || key.startsWith("on")) {
                    el.removeAttr(attr.getKey());
                } else if (key.equals("href") || key.equals("xlink:href")) {
                    if (!val.startsWith("#")) {
                        el.removeAttr(attr.getKey());
                    }
                } else if (key.equals("style")) {
                    if (hasUnsafeCssValue(val)) {
                        el.removeAttr(attr.getKey());
                    }
                } else if (lowerVal.startsWith("javascript:")) {
                    el.removeAttr(attr.getKey());
                }
            }
        }
    }

    private static boolean hasUnsafeCssValue(String css) {
        if (css == null || css.isBlank()) {
            return false;
        }
        String lower = css.toLowerCase(Locale.ROOT);
        return lower.contains("@import")
                || lower.contains("javascript:")
                || EXTERNAL_CSS_URL_PATTERN.matcher(css).find();
    }
}
