package br.com.identidadevisual.tools;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WebsiteExtractionToolsTest {

    private final WebsiteExtractionTools tools = new WebsiteExtractionTools();

    @Test
    void shouldExtractMetadataTokensSectionsFaviconAndChannels() {
        String html = """
                <!DOCTYPE html>
                <html lang="pt-BR">
                <head>
                  <title>Consultoria Exemplo | TI</title>
                  <meta name="description" content="Automacao e sistemas sob medida.">
                  <meta name="color-scheme" content="dark">
                  <meta property="og:site_name" content="Exemplo TI">
                  <link rel="canonical" href="https://exemplo.tech/">
                  <script type="application/ld+json">{"@type":"ProfessionalService","name":"Exemplo TI"}</script>
                </head>
                <body>
                  <header><nav><a href="#inicio">Inicio</a><a href="#solucoes">Solucoes</a></nav></header>
                  <main>
                    <section id="inicio">
                      <h1>Consultoria em TI e IA</h1>
                      <p>Mais de 20 anos em engenharia corporativa.</p>
                      <a class="btn" href="https://wa.me/5551999990000">Falar no WhatsApp</a>
                    </section>
                  </main>
                  <footer>
                    <a href="mailto:contato@exemplo.tech">contato@exemplo.tech</a>
                    <a href="https://www.instagram.com/exemplo_ti/">Instagram</a>
                  </footer>
                </body>
                </html>
                """;
        String css = """
                :root {
                  --font-display: "Sora", sans-serif;
                  --font-body: "Plus Jakarta Sans", sans-serif;
                  --bg-canvas-dark: #060d1a;
                  --accent-primary-dark: #38bdf8;
                  --bs-border-radius: 0px;
                }
                """;
        String favicon = "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 64 64\"><rect width=\"64\" height=\"64\" fill=\"#0B1324\"/></svg>";

        Map<String, Object> result = tools.extractFromHtmlAndCss("https://exemplo.tech/", html, css, favicon);

        assertThat(result.get("status")).isEqualTo("success");
        @SuppressWarnings("unchecked")
        Map<String, String> meta = (Map<String, String>) result.get("metadados");
        assertThat(meta.get("title")).isEqualTo("Consultoria Exemplo | TI");
        assertThat(meta.get("colorScheme")).isEqualTo("dark");

        @SuppressWarnings("unchecked")
        Map<String, String> tokens = (Map<String, String>) result.get("cssTokens");
        assertThat(tokens).containsEntry("--bg-canvas-dark", "#060d1a");
        assertThat(tokens).containsEntry("--accent-primary-dark", "#38bdf8");

        @SuppressWarnings("unchecked")
        List<String> canais = (List<String>) result.get("canaisContato");
        assertThat(canais).anyMatch(c -> c.contains("wa.me"))
                .anyMatch(c -> c.contains("mailto:contato@exemplo.tech"))
                .anyMatch(c -> c.contains("instagram.com/exemplo_ti"));

        assertThat((String) result.get("faviconSvg")).contains("#0B1324");
    }

    @Test
    void shouldRejectLocalAndPrivateAddresses() {
        assertThatThrownBy(() -> WebsiteExtractionTools.validatePublicUri("http://localhost:8080"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> WebsiteExtractionTools.validatePublicUri("http://127.0.0.1/admin"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> WebsiteExtractionTools.validatePublicUri("http://192.168.1.1"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> WebsiteExtractionTools.validatePublicUri("http://169.254.169.254/latest/meta-data/"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> WebsiteExtractionTools.validatePublicUri("http://100.64.0.1/internal"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> WebsiteExtractionTools.validatePublicUri("http://[::1]:8080/"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> WebsiteExtractionTools.validatePublicUri("http://[fc00::1]/"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldValidateRedirectTargetsAgainstSsrf() {
        URI origin = URI.create("https://93.184.216.34/start");

        assertThatThrownBy(() -> WebsiteExtractionTools.resolveAndValidateRedirect(origin, "http://127.0.0.1/secret"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> WebsiteExtractionTools.resolveAndValidateRedirect(origin, "http://169.254.169.254/latest/meta-data/"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> WebsiteExtractionTools.resolveAndValidateRedirect(origin, "   "))
                .isInstanceOf(IllegalArgumentException.class);

        URI allowed = WebsiteExtractionTools.resolveAndValidateRedirect(origin, "https://93.184.216.34/next");
        assertThat(allowed.toString()).isEqualTo("https://93.184.216.34/next");
    }

    @Test
    void shouldBoundStreamReadingToMaxChars() throws IOException {
        byte[] largePayload = "A".repeat(20_000).getBytes(StandardCharsets.UTF_8);
        String result = WebsiteExtractionTools.readBoundedUtf8(new ByteArrayInputStream(largePayload), 1200);

        assertThat(result).hasSize(1200);
    }

    @Test
    @SuppressWarnings("unchecked")
    void shouldCompareMultipleCompetitorsAndIdentifySharedPatterns() {
        Map<String, Object> comp1 = tools.extractFromHtmlAndCss(
                "https://concorrente-a.com/",
                "<html><head><title>Concorrente A</title><meta name='color-scheme' content='light'></head>"
                        + "<body><h1>Consultoria Cloud</h1><a class='btn'>Agendar</a></body></html>",
                ":root { --primary: #1D4ED8; --bg: #FFFFFF; font-family: 'Inter', sans-serif; }",
                null
        );
        Map<String, Object> comp2 = tools.extractFromHtmlAndCss(
                "https://concorrente-b.com/",
                "<html><head><title>Concorrente B</title><meta name='color-scheme' content='light'></head>"
                        + "<body><h1>Engenharia Digital</h1><a class='btn'>Falar agora</a></body></html>",
                ":root { --primary: #1D4ED8; --accent: #0EA5E9; font-family: 'Inter', sans-serif; }",
                null
        );

        Map<String, Object> comparison = WebsiteExtractionTools.compareExtractedSites(List.of(comp1, comp2));
        assertThat(comparison).containsEntry("status", "success");

        Map<String, Object> sintese = (Map<String, Object>) comparison.get("sinteseComparativa");
        assertThat(sintese).containsEntry("totalAnalisados", 2);
        assertThat(sintese).containsEntry("totalSucesso", 2);
        assertThat((List<String>) sintese.get("coresComuns")).contains("#1D4ED8");
        assertThat((List<String>) sintese.get("fontesComuns")).contains("Inter");
        assertThat((List<String>) sintese.get("oportunidadesDiferenciacao")).isNotEmpty();

        Map<String, Object> blocked = tools.compararSitesConcorrentes("http://127.0.0.1:8080, http://169.254.169.254/");
        assertThat(blocked).containsEntry("status", "error");
    }
}
