package br.com.identidadevisual.tools;

import br.com.identidadevisual.pdf.ColorMath;
import com.google.adk.tools.Annotations.Schema;
import com.google.adk.tools.ToolContext;
import com.google.genai.types.Part;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Ferramenta do Google ADK para extrair estruturalmente conteudo, metadados,
 * JSON-LD, design tokens CSS, fontes, favicon.svg e canais de um site real.
 */
@Component
public class WebsiteExtractionTools {

    private static final int MAX_REDIRECTS = 3;
    private static final int MAX_COMPETITOR_URLS = 4;
    private static final Pattern CSS_VAR_PATTERN = Pattern.compile("(--[a-zA-Z0-9_-]+)\\s*:\\s*([^;}{]+)");
    private static final Pattern HEX_COLOR_PATTERN = Pattern.compile("#(?:[0-9a-fA-F]{6}|[0-9a-fA-F]{3})(?![0-9a-fA-F])");
    private static final Pattern FONT_FAMILY_PATTERN = Pattern.compile("font-family\\s*:\\s*([^;}{]+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern BORDER_RADIUS_PATTERN = Pattern.compile("--(?:bs-)?border-radius[^:]*:\\s*([^;}{]+)");

    private final HttpClient httpClient;

    public WebsiteExtractionTools() {
        this.httpClient = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NEVER)
                .connectTimeout(Duration.ofSeconds(12))
                .build();
    }

    @Schema(
            name = "extrairConteudoSite",
            description = "Extrai HTML, metadados SEO/OG, JSON-LD, secoes, CSS custom properties (cores/fontes/raios), favicon.svg e canais de contato de uma URL publica."
    )
    public Map<String, Object> extrairConteudoSite(
            @Schema(name = "url", description = "URL completa do site (ex: https://rocha-consultoria.tech)")
            String url,
            ToolContext toolContext
    ) {
        Map<String, Object> extracted = extractSiteSnapshot(url);
        if ("success".equals(extracted.get("status")) && toolContext != null) {
            Object rawSvg = extracted.get("faviconSvg");
            if (rawSvg instanceof String svg && !svg.isBlank()) {
                toolContext.saveArtifact(
                        "site-favicon.svg",
                        Part.fromBytes(svg.getBytes(StandardCharsets.UTF_8), "image/svg+xml")
                ).blockingAwait();
                extracted.put("faviconArtifactSaved", "site-favicon.svg");
            }
        }
        return extracted;
    }

    @Schema(
            name = "compararSitesConcorrentes",
            description = "Extrai e compara lado a lado ate 4 URLs publicas de concorrentes (cores, fontes, raios, estrutura e tom), apontando padroes saturados e oportunidades de diferenciacao."
    )
    public Map<String, Object> compararSitesConcorrentes(
            @Schema(name = "urls", description = "Lista de 2 a 4 URLs separadas por virgula ou quebra de linha, ex: 'https://concorrente1.com, https://concorrente2.com'")
            String urls
    ) {
        List<String> normalizedUrls = parseUrlList(urls);
        if (normalizedUrls.isEmpty()) {
            return Map.of(
                    "status", "error",
                    "message", "Informe entre 1 e 4 URLs publicas separadas por virgula ou quebra de linha."
            );
        }

        List<Map<String, Object>> snapshots = new ArrayList<>();
        for (String targetUrl : normalizedUrls) {
            snapshots.add(extractSiteSnapshot(targetUrl));
        }
        return compareExtractedSites(snapshots);
    }

    private Map<String, Object> extractSiteSnapshot(String url) {
        URI uri;
        try {
            uri = validatePublicUri(url);
        } catch (IllegalArgumentException ex) {
            return Map.of("status", "error", "url", url != null ? url : "", "message", ex.getMessage());
        }

        try {
            String html = fetchText(uri, 450_000);
            Document doc = Jsoup.parse(html, uri.toString());

            // Coleta CSS inline + folha de estilo principal do mesmo dominio
            StringBuilder cssCollector = new StringBuilder();
            for (Element styleEl : doc.select("style")) {
                cssCollector.append(styleEl.data()).append('\n');
            }
            for (Element linkEl : doc.select("link[rel=stylesheet][href]")) {
                String absHref = linkEl.absUrl("href");
                if (isSameHost(uri, absHref)) {
                    try {
                        URI cssUri = validatePublicUri(absHref);
                        cssCollector.append(fetchText(cssUri, 220_000)).append('\n');
                        break; // folha principal do app
                    } catch (Exception ignored) {
                    }
                }
            }

            // Busca favicon.svg se houver
            String faviconSvg = null;
            Element svgIcon = doc.selectFirst("link[rel*=icon][type*=svg][href], link[rel*=icon][href$=.svg]");
            String iconUrl = svgIcon != null ? svgIcon.absUrl("href") : uri.resolve("/favicon.svg").toString();
            if (isSameHost(uri, iconUrl)) {
                try {
                    URI safeIconUri = validatePublicUri(iconUrl);
                    String candidate = fetchText(safeIconUri, 50_000);
                    if (candidate != null && candidate.contains("<svg")) {
                        faviconSvg = candidate.trim();
                    }
                } catch (Exception ignored) {
                }
            }

            return extractFromHtmlAndCss(uri.toString(), html, cssCollector.toString(), faviconSvg);
        } catch (Exception ex) {
            return Map.of(
                    "status", "error",
                    "url", uri.toString(),
                    "message", "Falha ao extrair site: " + ex.getMessage()
            );
        }
    }

    @SuppressWarnings("unchecked")
    static Map<String, Object> compareExtractedSites(List<Map<String, Object>> snapshots) {
        List<Map<String, Object>> competitors = new ArrayList<>();
        Map<String, Integer> colorFrequency = new LinkedHashMap<>();
        Map<String, Integer> fontFrequency = new LinkedHashMap<>();
        Map<String, Integer> themeDistribution = new LinkedHashMap<>();
        themeDistribution.put("dark", 0);
        themeDistribution.put("light", 0);
        themeDistribution.put("indefinido", 0);

        int successCount = 0;
        for (Map<String, Object> snap : snapshots) {
            Map<String, Object> summary = new LinkedHashMap<>();
            String url = String.valueOf(snap.getOrDefault("url", ""));
            String status = String.valueOf(snap.getOrDefault("status", "error"));
            summary.put("url", url);
            summary.put("status", status);

            if (!"success".equals(status)) {
                summary.put("erro", String.valueOf(snap.getOrDefault("message", "Erro desconhecido")));
                competitors.add(summary);
                continue;
            }
            successCount++;

            Map<String, String> meta = (Map<String, String>) snap.getOrDefault("metadados", Map.of());
            String title = meta.getOrDefault("title", "");
            String description = meta.getOrDefault("description", "");
            String colorScheme = normalizeThemeBucket(meta.getOrDefault("colorScheme", ""));
            themeDistribution.merge(colorScheme, 1, Integer::sum);

            Map<String, String> cssTokens = (Map<String, String>) snap.getOrDefault("cssTokens", Map.of());
            Set<String> detectedColors = extractNormalizedHexColors(cssTokens);
            for (String hex : detectedColors) {
                colorFrequency.merge(hex, 1, Integer::sum);
            }

            List<String> rawFonts = (List<String>) snap.getOrDefault("fontesDetectadas", List.of());
            List<String> normalizedFonts = normalizeFontNames(rawFonts);
            for (String font : new LinkedHashSet<>(normalizedFonts)) {
                fontFrequency.merge(font, 1, Integer::sum);
            }

            List<String> radii = (List<String>) snap.getOrDefault("raiosDetectados", List.of());
            List<String> nav = (List<String>) snap.getOrDefault("navegacao", List.of());
            List<Map<String, Object>> sections = (List<Map<String, Object>>) snap.getOrDefault("secoes", List.of());

            List<String> heroHeadings = new ArrayList<>();
            List<String> ctas = new ArrayList<>();
            for (Map<String, Object> sec : sections) {
                if (heroHeadings.size() < 3) {
                    heroHeadings.addAll((List<String>) sec.getOrDefault("headings", List.of()));
                }
                if (ctas.size() < 6) {
                    ctas.addAll((List<String>) sec.getOrDefault("ctas", List.of()));
                }
            }
            heroHeadings = heroHeadings.stream().distinct().limit(4).toList();
            ctas = ctas.stream().distinct().limit(6).toList();

            summary.put("titulo", title);
            summary.put("descricao", truncate(description, 180));
            summary.put("temaDetectado", colorScheme);
            summary.put("coresDetectadas", List.copyOf(detectedColors));
            summary.put("fontesPrincipais", normalizedFonts.stream().distinct().limit(5).toList());
            summary.put("raiosDetectados", radii);
            summary.put("navegacao", nav);
            summary.put("heroHeadings", heroHeadings);
            summary.put("ctasPrincipais", ctas);
            competitors.add(summary);
        }

        List<String> sharedColors = colorFrequency.entrySet().stream()
                .filter(e -> e.getValue() >= 2)
                .map(Map.Entry::getKey)
                .toList();
        List<String> sharedFonts = fontFrequency.entrySet().stream()
                .filter(e -> e.getValue() >= 2)
                .map(Map.Entry::getKey)
                .toList();

        List<String> opportunities = buildDifferentiationOpportunities(
                successCount, sharedColors, sharedFonts, themeDistribution
        );

        Map<String, Object> sintese = new LinkedHashMap<>();
        sintese.put("totalAnalisados", snapshots.size());
        sintese.put("totalSucesso", successCount);
        sintese.put("coresComuns", sharedColors);
        sintese.put("fontesComuns", sharedFonts);
        sintese.put("distribuicaoTema", themeDistribution);
        sintese.put("oportunidadesDiferenciacao", opportunities);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("status", successCount > 0 ? "success" : "error");
        result.put("concorrentes", competitors);
        result.put("sinteseComparativa", sintese);
        return result;
    }

    private static List<String> parseUrlList(String rawUrls) {
        if (rawUrls == null || rawUrls.isBlank()) {
            return List.of();
        }
        Set<String> unique = new LinkedHashSet<>();
        for (String token : rawUrls.split("[,;\\r\\n]+")) {
            String trimmed = token.trim();
            if (!trimmed.isEmpty()) {
                unique.add(trimmed);
            }
            if (unique.size() >= MAX_COMPETITOR_URLS) {
                break;
            }
        }
        return List.copyOf(unique);
    }

    private static Set<String> extractNormalizedHexColors(Map<String, String> cssTokens) {
        Set<String> colors = new LinkedHashSet<>();
        for (String value : cssTokens.values()) {
            Matcher matcher = HEX_COLOR_PATTERN.matcher(value);
            while (matcher.find() && colors.size() < 12) {
                String parsed = ColorMath.parseHex(matcher.group());
                if (parsed != null) {
                    colors.add(parsed);
                }
            }
        }
        return colors;
    }

    private static List<String> normalizeFontNames(List<String> rawFonts) {
        List<String> clean = new ArrayList<>();
        for (String font : rawFonts) {
            if (font == null || font.isBlank() || font.startsWith("http")) {
                continue;
            }
            String firstFamily = font.split(",")[0].replace("\"", "").replace("'", "").trim();
            if (!firstFamily.isBlank()) {
                clean.add(firstFamily);
            }
        }
        return clean;
    }

    private static String normalizeThemeBucket(String rawScheme) {
        String lower = rawScheme == null ? "" : rawScheme.toLowerCase(Locale.ROOT);
        if (lower.contains("dark")) {
            return "dark";
        }
        if (lower.contains("light")) {
            return "light";
        }
        return "indefinido";
    }

    private static List<String> buildDifferentiationOpportunities(
            int successCount,
            List<String> sharedColors,
            List<String> sharedFonts,
            Map<String, Integer> themeDistribution
    ) {
        if (successCount == 0) {
            return List.of("Nenhum concorrente acessivel para comparacao direta; basear a diferenciacao no briefing do usuario.");
        }
        List<String> opportunities = new ArrayList<>();
        if (!sharedColors.isEmpty()) {
            opportunities.add("Evitar repetir as cores recorrentes dos concorrentes (" + String.join(", ", sharedColors)
                    + ") como cor primaria ou CTA principal.");
        } else {
            opportunities.add("Concorrentes nao compartilham uma unica cor dominante; escolha uma assinatura cromatica propria com alto contraste.");
        }
        if (!sharedFonts.isEmpty()) {
            opportunities.add("Diferenciar a tipografia evitando as familias ja repetidas no setor ("
                    + String.join(", ", sharedFonts) + ").");
        }
        int darkCount = themeDistribution.getOrDefault("dark", 0);
        int lightCount = themeDistribution.getOrDefault("light", 0);
        if (lightCount > darkCount) {
            opportunities.add("Maioria usa tema claro; considerar sistema dual com destaque em Dark Mode editorial se alinhado ao posicionamento.");
        } else if (darkCount > lightCount) {
            opportunities.add("Maioria usa tema escuro; um Light Mode editorial luminoso e de alta legibilidade cria contraste imediato.");
        }
        return opportunities;
    }

    Map<String, Object> extractFromHtmlAndCss(String baseUrl, String html, String cssText, String faviconSvg) {
        Document doc = Jsoup.parse(html != null ? html : "", baseUrl != null ? baseUrl : "");

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("status", "success");
        result.put("url", baseUrl);

        // 1. Metadados & OpenGraph
        Map<String, String> meta = new LinkedHashMap<>();
        meta.put("title", doc.title());
        putMetaIfPresent(doc, meta, "description", "meta[name=description]");
        putMetaIfPresent(doc, meta, "colorScheme", "meta[name=color-scheme]");
        putMetaIfPresent(doc, meta, "ogSiteName", "meta[property=og:site_name]");
        putMetaIfPresent(doc, meta, "ogTitle", "meta[property=og:title]");
        putMetaIfPresent(doc, meta, "ogDescription", "meta[property=og:description]");
        putMetaIfPresent(doc, meta, "ogImage", "meta[property=og:image]");
        Element canonical = doc.selectFirst("link[rel=canonical][href]");
        if (canonical != null) {
            meta.put("canonical", canonical.absUrl("href"));
        }
        result.put("metadados", meta);

        // 2. JSON-LD
        List<String> jsonLdBlocks = new ArrayList<>();
        for (Element script : doc.select("script[type=application/ld+json]")) {
            String raw = script.data().trim();
            if (!raw.isEmpty()) {
                jsonLdBlocks.add(truncate(raw, 3200));
            }
        }
        result.put("jsonLd", jsonLdBlocks);

        // 3. Navegacao e estrutura de secoes
        Set<String> navLinks = new LinkedHashSet<>();
        for (Element a : doc.select("header nav a, nav a")) {
            String t = a.text().trim();
            if (!t.isBlank() && t.length() <= 40) {
                navLinks.add(t);
            }
        }
        result.put("navegacao", List.copyOf(navLinks));

        List<Map<String, Object>> sections = new ArrayList<>();
        Elements sectionEls = doc.select("main section, section, footer");
        if (sectionEls.isEmpty()) {
            sectionEls = doc.select("body");
        }
        int secCount = 0;
        for (Element sec : sectionEls) {
            if (secCount >= 12) {
                break;
            }
            Map<String, Object> secMap = new LinkedHashMap<>();
            String id = sec.id();
            if (!id.isBlank()) {
                secMap.put("id", id);
            }
            List<String> headings = sec.select("h1, h2, h3, h4").stream()
                    .map(Element::text)
                    .map(String::trim)
                    .filter(s -> !s.isBlank())
                    .distinct()
                    .limit(10)
                    .toList();
            List<String> textos = sec.select("p, li").stream()
                    .map(Element::text)
                    .map(String::trim)
                    .filter(s -> s.length() > 3)
                    .distinct()
                    .limit(16)
                    .map(s -> truncate(s, 240))
                    .toList();
            List<String> ctas = sec.select("a.btn, button").stream()
                    .map(Element::text)
                    .map(String::trim)
                    .filter(s -> !s.isBlank() && s.length() <= 70)
                    .distinct()
                    .limit(10)
                    .toList();
            if (!headings.isEmpty() || !textos.isEmpty()) {
                secMap.put("headings", headings);
                secMap.put("textos", textos);
                if (!ctas.isEmpty()) {
                    secMap.put("ctas", ctas);
                }
                sections.add(secMap);
                secCount++;
            }
        }
        result.put("secoes", sections);

        // 4. Tokens CSS, fontes e raios
        String css = cssText != null ? cssText : "";
        Map<String, String> cssTokens = new LinkedHashMap<>();
        Matcher vm = CSS_VAR_PATTERN.matcher(css);
        while (vm.find() && cssTokens.size() < 90) {
            String key = vm.group(1).trim();
            String val = vm.group(2).trim();
            if (key.startsWith("--bs-") && !key.contains("border-radius")) {
                continue;
            }
            if (val.length() <= 90) {
                cssTokens.put(key, val);
            }
        }
        result.put("cssTokens", cssTokens);

        Set<String> fontsDetected = new LinkedHashSet<>();
        Matcher fm = FONT_FAMILY_PATTERN.matcher(css);
        while (fm.find() && fontsDetected.size() < 12) {
            fontsDetected.add(truncate(fm.group(1).trim(), 80));
        }
        for (Element preloadFont : doc.select("link[rel=preload][as=font][href], link[href*=fonts.googleapis]")) {
            fontsDetected.add(preloadFont.attr("href"));
        }
        result.put("fontesDetectadas", List.copyOf(fontsDetected));

        Set<String> radii = new LinkedHashSet<>();
        Matcher rm = BORDER_RADIUS_PATTERN.matcher(css);
        while (rm.find() && radii.size() < 8) {
            radii.add(rm.group(0).trim());
        }
        result.put("raiosDetectados", List.copyOf(radii));

        // 5. Canais & logos
        Set<String> canais = new LinkedHashSet<>();
        for (Element a : doc.select("a[href]")) {
            String href = a.attr("href").trim();
            if (href.startsWith("mailto:") || href.startsWith("tel:")
                    || href.contains("wa.me") || href.contains("whatsapp")
                    || href.contains("instagram.com") || href.contains("linkedin.com")
                    || href.contains("github.com")) {
                canais.add(href);
            }
        }
        result.put("canaisContato", List.copyOf(canais));

        Set<String> logoUrls = new LinkedHashSet<>();
        for (Element img : doc.select("img[src], source[srcset]")) {
            String src = img.hasAttr("src") ? img.absUrl("src") : img.absUrl("srcset");
            if (src.toLowerCase(Locale.ROOT).contains("logo") || src.toLowerCase(Locale.ROOT).contains("brand")) {
                logoUrls.add(src);
            }
        }
        result.put("logosEncontrados", List.copyOf(logoUrls));
        if (faviconSvg != null && !faviconSvg.isBlank()) {
            result.put("faviconSvg", truncate(faviconSvg, 4000));
        }
        return result;
    }

    static URI validatePublicUri(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            throw new IllegalArgumentException("Informe uma URL valida (ex: https://exemplo.com.br).");
        }
        String trimmed = rawUrl.trim();
        if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
            trimmed = "https://" + trimmed;
        }
        URI uri = URI.create(trimmed);
        String scheme = uri.getScheme() != null ? uri.getScheme().toLowerCase(Locale.ROOT) : "";
        if (!scheme.equals("http") && !scheme.equals("https")) {
            throw new IllegalArgumentException("Apenas URLs http/https sao permitidas.");
        }
        String host = uri.getHost();
        if (host == null || host.isBlank()) {
            throw new IllegalArgumentException("URL sem host valido.");
        }
        String lowerHost = host.toLowerCase(Locale.ROOT);
        if (lowerHost.equals("localhost") || lowerHost.endsWith(".local") || lowerHost.endsWith(".internal")) {
            throw new IllegalArgumentException("Hosts locais nao sao permitidos.");
        }
        try {
            InetAddress[] addresses = InetAddress.getAllByName(host);
            for (InetAddress addr : addresses) {
                if (isPrivateOrReservedAddress(addr)) {
                    throw new IllegalArgumentException("Enderecos de rede privada/local nao sao permitidos.");
                }
            }
        } catch (IllegalArgumentException ex) {
            throw ex;
        } catch (Exception ignored) {
            // Se DNS falhar aqui, a requisicao HTTP reportara o erro adequado
        }
        return uri;
    }

    static URI resolveAndValidateRedirect(URI currentUri, String locationHeader) {
        if (locationHeader == null || locationHeader.isBlank()) {
            throw new IllegalArgumentException("Redirecionamento HTTP sem cabecalho Location valido.");
        }
        URI nextUri = currentUri.resolve(locationHeader.trim());
        return validatePublicUri(nextUri.toString());
    }

    private static boolean isPrivateOrReservedAddress(InetAddress addr) {
        if (addr.isAnyLocalAddress()
                || addr.isLoopbackAddress()
                || addr.isSiteLocalAddress()
                || addr.isLinkLocalAddress()
                || addr.isMulticastAddress()) {
            return true;
        }
        byte[] bytes = addr.getAddress();
        if (bytes.length == 4) {
            int b0 = bytes[0] & 0xFF;
            int b1 = bytes[1] & 0xFF;
            if (b0 == 0 || b0 == 10 || b0 == 127) {
                return true;
            }
            if (b0 == 100 && (b1 & 0xC0) == 64) {
                return true; // CGNAT 100.64.0.0/10
            }
            if (b0 == 169 && b1 == 254) {
                return true; // Link-local / Cloud metadata 169.254.0.0/16
            }
            if (b0 == 172 && b1 >= 16 && b1 <= 31) {
                return true;
            }
            if (b0 == 192 && b1 == 168) {
                return true;
            }
        } else if (bytes.length == 16) {
            int b0 = bytes[0] & 0xFF;
            int b1 = bytes[1] & 0xFF;
            if ((b0 & 0xFE) == 0xFC) {
                return true; // IPv6 Unique Local fc00::/7
            }
            if (b0 == 0xFE && (b1 & 0xC0) == 0x80) {
                return true; // IPv6 Link-Local fe80::/10
            }
            boolean allZero = true;
            for (int i = 0; i < 15; i++) {
                if (bytes[i] != 0) {
                    allZero = false;
                    break;
                }
            }
            if (allZero && (bytes[15] == 0 || bytes[15] == 1)) {
                return true; // :: ou ::1
            }
        }
        return false;
    }

    private String fetchText(URI uri, int maxChars) throws Exception {
        URI currentUri = uri;
        for (int redirectCount = 0; redirectCount <= MAX_REDIRECTS; redirectCount++) {
            HttpRequest req = HttpRequest.newBuilder(currentUri)
                    .timeout(Duration.ofSeconds(15))
                    .header("User-Agent", "Mozilla/5.0 (compatible; IdentidadeVisualAgent/1.0)")
                    .GET()
                    .build();
            HttpResponse<InputStream> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofInputStream());
            try (InputStream bodyStream = resp.body()) {
                int status = resp.statusCode();
                if (status == 301 || status == 302 || status == 303 || status == 307 || status == 308) {
                    if (redirectCount == MAX_REDIRECTS) {
                        throw new IllegalStateException("Numero maximo de redirecionamentos excedido ao acessar " + currentUri);
                    }
                    String location = resp.headers().firstValue("Location").orElse(null);
                    if (location == null || location.isBlank()) {
                        throw new IllegalStateException("Redirecionamento HTTP sem cabecalho Location em " + currentUri);
                    }
                    currentUri = resolveAndValidateRedirect(currentUri, location);
                    continue;
                }
                if (status < 200 || status >= 400) {
                    throw new IllegalStateException("HTTP " + status + " ao acessar " + currentUri);
                }
                return readBoundedUtf8(bodyStream, maxChars);
            }
        }
        throw new IllegalStateException("Falha ao acessar " + uri);
    }

    static String readBoundedUtf8(InputStream input, int maxChars) throws IOException {
        if (input == null || maxChars <= 0) {
            return "";
        }
        int maxBytes = Math.max(1024, maxChars * 4);
        ByteArrayOutputStream buffer = new ByteArrayOutputStream(Math.min(maxBytes, 16_384));
        byte[] chunk = new byte[8192];
        int totalRead = 0;
        while (totalRead < maxBytes) {
            int toRead = Math.min(chunk.length, maxBytes - totalRead);
            int read = input.read(chunk, 0, toRead);
            if (read == -1) {
                break;
            }
            buffer.write(chunk, 0, read);
            totalRead += read;
        }
        String text = buffer.toString(StandardCharsets.UTF_8);
        return text.length() > maxChars ? text.substring(0, maxChars) : text;
    }

    private static boolean isSameHost(URI base, String candidateUrl) {
        if (candidateUrl == null || candidateUrl.isBlank()) {
            return false;
        }
        try {
            URI c = URI.create(candidateUrl);
            return base.getHost() != null && base.getHost().equalsIgnoreCase(c.getHost());
        } catch (Exception ex) {
            return false;
        }
    }

    private static void putMetaIfPresent(Document doc, Map<String, String> target, String key, String selector) {
        Element el = doc.selectFirst(selector);
        if (el != null) {
            String val = el.attr("content").trim();
            if (!val.isBlank()) {
                target.put(key, val);
            }
        }
    }

    private static String truncate(String s, int max) {
        if (s == null) {
            return "";
        }
        return s.length() <= max ? s : s.substring(0, max) + "...";
    }
}
