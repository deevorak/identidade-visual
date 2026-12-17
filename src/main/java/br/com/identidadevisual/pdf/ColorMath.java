package br.com.identidadevisual.pdf;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Utilitario deterministico para normalizacao de cores HEX, conversao RGB/CMYK,
 * calculo de luminancia relativa e razao de contraste WCAG 2.1.
 */
public final class ColorMath {

    private static final Pattern HEX_6 = Pattern.compile("^#?[0-9a-fA-F]{6}$");
    private static final Pattern HEX_3 = Pattern.compile("^#?[0-9a-fA-F]{3}$");

    private ColorMath() {
    }

    public static String parseHex(String rawHex) {
        if (rawHex == null) {
            return null;
        }
        String trimmed = rawHex.trim();
        if (HEX_6.matcher(trimmed).matches()) {
            return (trimmed.startsWith("#") ? trimmed : "#" + trimmed).toUpperCase(Locale.ROOT);
        }
        if (HEX_3.matcher(trimmed).matches()) {
            String d = trimmed.startsWith("#") ? trimmed.substring(1) : trimmed;
            return ("#" + d.charAt(0) + d.charAt(0)
                    + d.charAt(1) + d.charAt(1)
                    + d.charAt(2) + d.charAt(2)).toUpperCase(Locale.ROOT);
        }
        return null;
    }

    public static String normalizeHex(String rawHex, String fallbackHex) {
        String parsed = parseHex(rawHex);
        if (parsed != null) {
            return parsed;
        }
        String fallbackParsed = parseHex(fallbackHex);
        return fallbackParsed != null ? fallbackParsed : "#000000";
    }

    public static int[] toRgb(String normalizedHex) {
        String clean = normalizeHex(normalizedHex, "#000000").substring(1);
        return new int[]{
                Integer.parseInt(clean.substring(0, 2), 16),
                Integer.parseInt(clean.substring(2, 4), 16),
                Integer.parseInt(clean.substring(4, 6), 16)
        };
    }

    public static String formatRgbNumbers(String hex) {
        int[] rgb = toRgb(hex);
        return "%d, %d, %d".formatted(rgb[0], rgb[1], rgb[2]);
    }

    public static String formatRgbCss(String hex) {
        int[] rgb = toRgb(hex);
        return "rgb(%d, %d, %d)".formatted(rgb[0], rgb[1], rgb[2]);
    }

    public static int[] toCmyk(int r, int g, int b) {
        double rf = r / 255.0;
        double gf = g / 255.0;
        double bf = b / 255.0;
        double k = 1.0 - Math.max(rf, Math.max(gf, bf));
        if (k >= 0.9999) {
            return new int[]{0, 0, 0, 100};
        }
        double c = (1.0 - rf - k) / (1.0 - k);
        double m = (1.0 - gf - k) / (1.0 - k);
        double y = (1.0 - bf - k) / (1.0 - k);
        return new int[]{
                (int) Math.round(c * 100),
                (int) Math.round(m * 100),
                (int) Math.round(y * 100),
                (int) Math.round(k * 100)
        };
    }

    public static String formatCmykNumbers(String hex) {
        int[] rgb = toRgb(hex);
        int[] cmyk = toCmyk(rgb[0], rgb[1], rgb[2]);
        return "%d, %d, %d, %d".formatted(cmyk[0], cmyk[1], cmyk[2], cmyk[3]);
    }

    public static String formatCmykLabel(String hex) {
        int[] rgb = toRgb(hex);
        int[] cmyk = toCmyk(rgb[0], rgb[1], rgb[2]);
        return "C%d M%d Y%d K%d".formatted(cmyk[0], cmyk[1], cmyk[2], cmyk[3]);
    }

    public static double relativeLuminance(int[] rgb) {
        double r = linearizeChannel(rgb[0] / 255.0);
        double g = linearizeChannel(rgb[1] / 255.0);
        double b = linearizeChannel(rgb[2] / 255.0);
        return 0.2126 * r + 0.7152 * g + 0.0722 * b;
    }

    public static double contrastRatio(String fgHex, String bgHex) {
        int[] fg = toRgb(fgHex);
        int[] bg = toRgb(bgHex);
        double l1 = relativeLuminance(fg);
        double l2 = relativeLuminance(bg);
        double ratio = (Math.max(l1, l2) + 0.05) / (Math.min(l1, l2) + 0.05);
        return Math.round(ratio * 100.0) / 100.0;
    }

    public static String formatRatioPt(double ratio) {
        return String.format(Locale.ROOT, "%.2f : 1", ratio).replace('.', ',');
    }

    public static String wcagBadge(double ratio) {
        if (ratio >= 7.0) {
            return "AAA";
        }
        if (ratio >= 4.5) {
            return "AA";
        }
        if (ratio >= 3.0) {
            return "AA Large";
        }
        return "Falha";
    }

    public static boolean isLight(String hex) {
        int[] rgb = toRgb(hex);
        double luminance = relativeLuminance(rgb);
        return luminance > 0.179;
    }

    public static String rgbToHex(int r, int g, int b) {
        return "#%02X%02X%02X".formatted(clampRgb(r), clampRgb(g), clampRgb(b));
    }

    public static double[] rgbToHsl(int r, int g, int b) {
        double rf = clampRgb(r) / 255.0;
        double gf = clampRgb(g) / 255.0;
        double bf = clampRgb(b) / 255.0;

        double max = Math.max(rf, Math.max(gf, bf));
        double min = Math.min(rf, Math.min(gf, bf));
        double l = (max + min) / 2.0;
        double d = max - min;

        if (d < 1e-6) {
            return new double[]{0.0, 0.0, l};
        }

        double s = l > 0.5 ? d / (2.0 - max - min) : d / (max + min);
        double h;
        if (max == rf) {
            h = (gf - bf) / d + (gf < bf ? 6.0 : 0.0);
        } else if (max == gf) {
            h = (bf - rf) / d + 2.0;
        } else {
            h = (rf - gf) / d + 4.0;
        }
        h = (h * 60.0) % 360.0;
        if (h < 0) {
            h += 360.0;
        }
        return new double[]{h, Math.min(1.0, Math.max(0.0, s)), Math.min(1.0, Math.max(0.0, l))};
    }

    public static int[] hslToRgb(double h, double s, double l) {
        double hue = ((h % 360.0) + 360.0) % 360.0;
        double sat = Math.min(1.0, Math.max(0.0, s));
        double lum = Math.min(1.0, Math.max(0.0, l));

        if (sat <= 1e-6) {
            int gray = clampRgb((int) Math.round(lum * 255.0));
            return new int[]{gray, gray, gray};
        }

        double q = lum < 0.5 ? lum * (1.0 + sat) : lum + sat - lum * sat;
        double p = 2.0 * lum - q;
        double hk = hue / 360.0;

        int r = clampRgb((int) Math.round(hueToChannel(p, q, hk + 1.0 / 3.0) * 255.0));
        int g = clampRgb((int) Math.round(hueToChannel(p, q, hk) * 255.0));
        int b = clampRgb((int) Math.round(hueToChannel(p, q, hk - 1.0 / 3.0) * 255.0));
        return new int[]{r, g, b};
    }

    public static String rotateHue(String hex, double degrees) {
        int[] rgb = toRgb(hex);
        double[] hsl = rgbToHsl(rgb[0], rgb[1], rgb[2]);
        int[] rotated = hslToRgb(hsl[0] + degrees, hsl[1], hsl[2]);
        return rgbToHex(rotated[0], rotated[1], rotated[2]);
    }

    public static Map<String, String> generateTonalScale(String baseHex) {
        int[] rgb = toRgb(baseHex);
        double[] hsl = rgbToHsl(rgb[0], rgb[1], rgb[2]);

        String[] steps = {"50", "100", "200", "300", "400", "500", "600", "700", "800", "900", "950"};
        double[] lightnessTargets = {0.97, 0.92, 0.84, 0.74, 0.62, 0.50, 0.41, 0.32, 0.23, 0.15, 0.09};
        double[] satMultipliers = {0.82, 0.88, 0.94, 0.98, 1.00, 1.00, 1.00, 0.96, 0.92, 0.88, 0.82};

        Map<String, String> scale = new LinkedHashMap<>();
        for (int i = 0; i < steps.length; i++) {
            double targetSat = Math.min(1.0, hsl[1] * satMultipliers[i]);
            int[] stepRgb = hslToRgb(hsl[0], targetSat, lightnessTargets[i]);
            scale.put(steps[i], rgbToHex(stepRgb[0], stepRgb[1], stepRgb[2]));
        }
        return scale;
    }

    public static String ensureContrast(String fgHex, String bgHex, double minRatio) {
        String safeFg = normalizeHex(fgHex, "#0F172A");
        String safeBg = normalizeHex(bgHex, "#FFFFFF");
        if (contrastRatio(safeFg, safeBg) >= minRatio) {
            return safeFg;
        }

        int[] fgRgb = toRgb(safeFg);
        double[] hsl = rgbToHsl(fgRgb[0], fgRgb[1], fgRgb[2]);
        boolean darkenFirst = isLight(safeBg);

        String candidate = searchLightnessForContrast(hsl, safeBg, minRatio, darkenFirst);
        if (candidate != null) {
            return candidate;
        }
        String oppositeCandidate = searchLightnessForContrast(hsl, safeBg, minRatio, !darkenFirst);
        if (oppositeCandidate != null) {
            return oppositeCandidate;
        }
        return contrastRatio("#0F172A", safeBg) >= contrastRatio("#FFFFFF", safeBg) ? "#0F172A" : "#FFFFFF";
    }

    private static String searchLightnessForContrast(double[] hsl, String bgHex, double minRatio, boolean darken) {
        for (int step = 1; step <= 45; step++) {
            double nextLum = darken
                    ? Math.max(0.01, hsl[2] - step * 0.022)
                    : Math.min(0.99, hsl[2] + step * 0.022);
            int[] candidateRgb = hslToRgb(hsl[0], hsl[1], nextLum);
            String candidate = rgbToHex(candidateRgb[0], candidateRgb[1], candidateRgb[2]);
            if (contrastRatio(candidate, bgHex) >= minRatio) {
                return candidate;
            }
        }
        return null;
    }

    private static double hueToChannel(double p, double q, double t) {
        double v = t;
        if (v < 0.0) {
            v += 1.0;
        }
        if (v > 1.0) {
            v -= 1.0;
        }
        if (v < 1.0 / 6.0) {
            return p + (q - p) * 6.0 * v;
        }
        if (v < 0.5) {
            return q;
        }
        if (v < 2.0 / 3.0) {
            return p + (q - p) * (2.0 / 3.0 - v) * 6.0;
        }
        return p;
    }

    private static int clampRgb(int value) {
        return Math.max(0, Math.min(255, value));
    }

    private static double linearizeChannel(double c) {
        return c <= 0.04045 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    }
}
