package br.com.identidadevisual.pdf;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Extrai deterministicamente as cores dominantes de imagens raster (PNG, JPEG, WebP, GIF)
 * via quantizacao Median Cut e de arquivos vetoriais SVG por frequencia cromatica.
 */
public final class ColorPaletteExtractor {

    private static final Pattern SVG_HEX_ATTR_PATTERN = Pattern.compile(
            "(?:fill|stroke|stop-color|color)\\s*(?:=\\s*['\"]|:\\s*)(#[0-9a-fA-F]{3,6})\\b",
            Pattern.CASE_INSENSITIVE
    );
    private static final int MAX_SAMPLED_PIXELS = 12_000;

    private ColorPaletteExtractor() {
    }

    public record ExtractedColor(
            String hex,
            String rgb,
            String cmyk,
            double percentual,
            double luminanciaRelativa,
            double contrasteContraBranco,
            double contrasteContraPreto,
            String wcagContraBranco,
            String wcagContraPreto,
            boolean clara
    ) {
    }

    public record ExtractionResult(
            int width,
            int height,
            String sourceType,
            List<ExtractedColor> colors
    ) {
    }

    public static ExtractionResult extractFromBytes(byte[] bytes, String mimeType, int maxColors) {
        if (bytes == null || bytes.length == 0) {
            throw new IllegalArgumentException("Arquivo de imagem vazio.");
        }
        int clampedMax = Math.max(3, Math.min(8, maxColors));
        String safeMime = mimeType == null ? "" : mimeType.toLowerCase(Locale.ROOT);

        if (isSvgContent(safeMime, bytes)) {
            return extractFromSvg(new String(bytes, StandardCharsets.UTF_8), clampedMax);
        }
        return extractFromRasterImage(bytes, clampedMax);
    }

    private static boolean isSvgContent(String mimeType, byte[] bytes) {
        if (mimeType.contains("svg")) {
            return true;
        }
        String head = new String(bytes, 0, Math.min(bytes.length, 256), StandardCharsets.UTF_8)
                .trim()
                .toLowerCase(Locale.ROOT);
        return head.startsWith("<svg") || (head.startsWith("<?xml") && head.contains("<svg"));
    }

    private static ExtractionResult extractFromSvg(String svgContent, int maxColors) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        Matcher matcher = SVG_HEX_ATTR_PATTERN.matcher(svgContent);
        int total = 0;
        while (matcher.find()) {
            String normalized = ColorMath.parseHex(matcher.group(1));
            if (normalized != null) {
                counts.merge(normalized, 1, Integer::sum);
                total++;
            }
        }
        if (counts.isEmpty()) {
            throw new IllegalArgumentException("Nenhuma cor hexadecimal identificavel foi encontrada no SVG.");
        }

        final int totalFinal = Math.max(1, total);
        List<ExtractedColor> extracted = counts.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(maxColors)
                .map(entry -> buildExtractedColor(
                        entry.getKey(),
                        roundOneDecimal((entry.getValue() * 100.0) / totalFinal)
                ))
                .toList();
        return new ExtractionResult(0, 0, "svg", extracted);
    }

    private static ExtractionResult extractFromRasterImage(byte[] bytes, int maxColors) {
        BufferedImage image;
        try {
            image = ImageIO.read(new ByteArrayInputStream(bytes));
        } catch (IOException ex) {
            throw new IllegalArgumentException("Nao foi possivel decodificar a imagem: " + ex.getMessage(), ex);
        }
        if (image == null || image.getWidth() <= 0 || image.getHeight() <= 0) {
            throw new IllegalArgumentException("Formato de imagem nao suportado ou arquivo corrompido.");
        }

        int width = image.getWidth();
        int height = image.getHeight();
        int stride = Math.max(1, (int) Math.sqrt((double) width * height / MAX_SAMPLED_PIXELS));

        List<int[]> pixels = new ArrayList<>();
        for (int y = 0; y < height; y += stride) {
            for (int x = 0; x < width; x += stride) {
                int argb = image.getRGB(x, y);
                int alpha = (argb >>> 24) & 0xFF;
                if (alpha < 128) {
                    continue;
                }
                int r = (argb >>> 16) & 0xFF;
                int g = (argb >>> 8) & 0xFF;
                int b = argb & 0xFF;
                pixels.add(new int[]{r, g, b});
            }
        }

        if (pixels.isEmpty()) {
            throw new IllegalArgumentException("A imagem nao possui pixels opacos suficientes para extracao.");
        }

        List<List<int[]>> buckets = medianCut(pixels, maxColors);
        int totalPixels = pixels.size();

        List<ColorBucketSummary> summaries = new ArrayList<>();
        for (List<int[]> bucket : buckets) {
            if (bucket.isEmpty()) {
                continue;
            }
            long sumR = 0;
            long sumG = 0;
            long sumB = 0;
            for (int[] p : bucket) {
                sumR += p[0];
                sumG += p[1];
                sumB += p[2];
            }
            int avgR = (int) Math.round((double) sumR / bucket.size());
            int avgG = (int) Math.round((double) sumG / bucket.size());
            int avgB = (int) Math.round((double) sumB / bucket.size());
            summaries.add(new ColorBucketSummary(avgR, avgG, avgB, bucket.size()));
        }

        List<ColorBucketSummary> merged = mergeNearDuplicates(summaries, 18.0);
        merged.sort(Comparator.comparingInt(ColorBucketSummary::count).reversed());

        List<ExtractedColor> extracted = merged.stream()
                .limit(maxColors)
                .map(summary -> buildExtractedColor(
                        ColorMath.rgbToHex(summary.r(), summary.g(), summary.b()),
                        roundOneDecimal((summary.count() * 100.0) / totalPixels)
                ))
                .toList();

        return new ExtractionResult(width, height, "raster", extracted);
    }

    private record ColorBucketSummary(int r, int g, int b, int count) {
    }

    private static List<List<int[]>> medianCut(List<int[]> pixels, int targetBuckets) {
        List<List<int[]>> buckets = new ArrayList<>();
        buckets.add(new ArrayList<>(pixels));

        while (buckets.size() < targetBuckets) {
            int splitIndex = -1;
            int maxRange = 0;
            int splitChannel = 0;

            for (int i = 0; i < buckets.size(); i++) {
                List<int[]> bucket = buckets.get(i);
                if (bucket.size() < 2) {
                    continue;
                }
                int[] ranges = channelRanges(bucket);
                int bestChannel = 0;
                int bestRange = ranges[0];
                if (ranges[1] > bestRange) {
                    bestRange = ranges[1];
                    bestChannel = 1;
                }
                if (ranges[2] > bestRange) {
                    bestRange = ranges[2];
                    bestChannel = 2;
                }
                if (bestRange > maxRange) {
                    maxRange = bestRange;
                    splitIndex = i;
                    splitChannel = bestChannel;
                }
            }

            if (splitIndex == -1 || maxRange < 6) {
                break;
            }

            List<int[]> toSplit = buckets.remove(splitIndex);
            final int channel = splitChannel;
            toSplit.sort(Comparator.comparingInt(p -> p[channel]));
            int mid = toSplit.size() / 2;
            buckets.add(new ArrayList<>(toSplit.subList(0, mid)));
            buckets.add(new ArrayList<>(toSplit.subList(mid, toSplit.size())));
        }
        return buckets;
    }

    private static int[] channelRanges(List<int[]> bucket) {
        int minR = 255, minG = 255, minB = 255;
        int maxR = 0, maxG = 0, maxB = 0;
        for (int[] p : bucket) {
            minR = Math.min(minR, p[0]);
            maxR = Math.max(maxR, p[0]);
            minG = Math.min(minG, p[1]);
            maxG = Math.max(maxG, p[1]);
            minB = Math.min(minB, p[2]);
            maxB = Math.max(maxB, p[2]);
        }
        return new int[]{maxR - minR, maxG - minG, maxB - minB};
    }

    private static List<ColorBucketSummary> mergeNearDuplicates(List<ColorBucketSummary> input, double threshold) {
        List<ColorBucketSummary> sorted = new ArrayList<>(input);
        sorted.sort(Comparator.comparingInt(ColorBucketSummary::count).reversed());
        List<ColorBucketSummary> result = new ArrayList<>();

        for (ColorBucketSummary candidate : sorted) {
            boolean merged = false;
            for (int i = 0; i < result.size(); i++) {
                ColorBucketSummary existing = result.get(i);
                if (rgbDistance(candidate, existing) < threshold) {
                    int totalCount = existing.count() + candidate.count();
                    int r = (existing.r() * existing.count() + candidate.r() * candidate.count()) / totalCount;
                    int g = (existing.g() * existing.count() + candidate.g() * candidate.count()) / totalCount;
                    int b = (existing.b() * existing.count() + candidate.b() * candidate.count()) / totalCount;
                    result.set(i, new ColorBucketSummary(r, g, b, totalCount));
                    merged = true;
                    break;
                }
            }
            if (!merged) {
                result.add(candidate);
            }
        }
        return result;
    }

    private static double rgbDistance(ColorBucketSummary a, ColorBucketSummary b) {
        double dr = a.r() - b.r();
        double dg = a.g() - b.g();
        double db = a.b() - b.b();
        return Math.sqrt(dr * dr + dg * dg + db * db);
    }

    private static ExtractedColor buildExtractedColor(String hex, double percentual) {
        int[] rgb = ColorMath.toRgb(hex);
        double lum = Math.round(ColorMath.relativeLuminance(rgb) * 10000.0) / 10000.0;
        double contrastWhite = ColorMath.contrastRatio(hex, "#FFFFFF");
        double contrastBlack = ColorMath.contrastRatio(hex, "#000000");
        return new ExtractedColor(
                hex,
                ColorMath.formatRgbCss(hex),
                ColorMath.formatCmykLabel(hex),
                percentual,
                lum,
                contrastWhite,
                contrastBlack,
                ColorMath.wcagBadge(contrastWhite),
                ColorMath.wcagBadge(contrastBlack),
                ColorMath.isLight(hex)
        );
    }

    private static double roundOneDecimal(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}
