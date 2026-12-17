package br.com.identidadevisual.pdf;

import java.util.Locale;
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
        return luminance > 0.42;
    }

    private static double linearizeChannel(double c) {
        return c <= 0.03928 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    }
}
