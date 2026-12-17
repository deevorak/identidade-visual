package br.com.identidadevisual.tools;

import com.google.adk.tools.Annotations.Schema;
import com.google.adk.tools.ToolContext;
import com.google.genai.types.Part;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Component;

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
    private static final Pattern CSS_VAR_PATTERN = Pattern.compile("(--[a-zA-Z0-9_-]+)\\s*:\\s*([^;}{]+)");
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
        URI uri;
        try {
            uri = validatePublicUri(url);
        } catch (IllegalArgumentException ex) {
            return Map.of("status", "error", "message", ex.getMessage());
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

            Map<String, Object> extracted = extractFromHtmlAndCss(uri.toString(), html, cssCollector.toString(), faviconSvg);
            if (faviconSvg != null && toolContext != null) {
                toolContext.saveArtifact(
                        "site-favicon.svg",
                        Part.fromBytes(faviconSvg.getBytes(StandardCharsets.UTF_8), "image/svg+xml")
                ).blockingAwait();
                extracted.put("faviconArtifactSaved", "site-favicon.svg");
            }
            return extracted;
        } catch (Exception ex) {
            return Map.of(
                    "status", "error",
                    "url", uri.toString(),
                    "message", "Falha ao extrair site: " + ex.getMessage()
            );
        }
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
            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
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
            String body = resp.body() != null ? resp.body() : "";
            return body.length() > maxChars ? body.substring(0, maxChars) : body;
        }
        throw new IllegalStateException("Falha ao acessar " + uri);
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
