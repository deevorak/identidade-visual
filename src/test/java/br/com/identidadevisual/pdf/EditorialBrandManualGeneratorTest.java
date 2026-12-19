package br.com.identidadevisual.pdf;

import br.com.identidadevisual.pdf.BrandManualSpec.ItemAlvo;
import br.com.identidadevisual.pdf.BrandManualSpec.ItemDesc;
import br.com.identidadevisual.pdf.BrandManualSpec.MicrocopyRow;
import br.com.identidadevisual.pdf.BrandManualSpec.RotaItem;
import br.com.identidadevisual.pdf.BrandManualSpec.SecaoHomeItem;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDResources;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class EditorialBrandManualGeneratorTest {

    private final BrandArtifactsGenerator artifactsGenerator = new BrandArtifactsGenerator();
    private final EditorialBrandManualGenerator generator = new EditorialBrandManualGenerator(artifactsGenerator);

    @Test
    void shouldGenerateExact16PageLandscapeManualAndDesignArtifacts() throws Exception {
        String faviconSvg = """
                <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 64 64">
                  <rect width="64" height="64" fill="#0B1324" />
                  <rect x="0.75" y="0.75" width="62.5" height="62.5" fill="none" stroke="#334155" stroke-width="1.5" />
                  <rect x="0" y="0" width="64" height="2.5" fill="#38BDF8" />
                  <path d="M28.5 21A11.5 11.5 0 1 0 28.5 43" fill="none" stroke="#38BDF8" stroke-width="5.5" stroke-linecap="square" />
                  <path d="M35.5 43.5V20.5h9a6.75 6.75 0 0 1 0 13.5h-9m8 0 7.5 9.5" fill="none" stroke="#F8FAFC" stroke-width="5.5" stroke-linecap="square" stroke-linejoin="miter" />
                  <rect x="51" y="11" width="5" height="5" fill="#2DD4BF" />
                </svg>
                """;

        BrandManualSpec spec = new BrandManualSpec(
                "Carlos Rocha Consultoria em TI",
                "Manual de Identidade Visual e Diretrizes Web",
                "1.0",
                "Dezembro de 2026",
                "Carlos Rocha",
                "Engenharia de Precisao (+20 anos)",
                "Brand Style Guide + Design System Web (Dark/Light)",
                "Engenharia corporativa para destravar atendimento e operacao.",
                "rocha-consultoria.tech",
                "contato@rocha-consultoria.tech",
                "+55 51 99242-9952",
                "@rocha_consultoria_ti",
                "github.com/deevorak",
                "Porto Alegre/RS · Atendimento Remoto",
                "dark",
                "sans",
                0,
                "Engenharia de Precisao",
                "Cantos retos 0px, grades de 1px e alto contraste comunicam software feito para durar, sem ruido visual.",
                List.of(
                        new ItemDesc("01 · Precisao Geometrica (0px)", "Zero border-radius em cards, botoes e inputs com filete superior de 2px."),
                        new ItemDesc("02 · Profundidade Dark-First", "Abyss Navy (#060D1A) nativo com paridade clara em Ice White (#F8FAFC)."),
                        new ItemDesc("03 · Clareza Operacional", "Blocos Antes vs. Depois, metricas tabulares e telas reais (Synapse).")
                ),
                List.of(
                        new ItemAlvo("Contra agencias lentas", "Atendimento direto com o engenheiro e entregas enxutas em 1 a 3 semanas."),
                        new ItemAlvo("Contra gurus de IA", "API Oficial WhatsApp Business, base validada e zero vendor lock-in.")
                ),
                "Simplificar o trabalho das equipes com IA controlada, automacoes n8n e sistemas sob medida.",
                "Ser referencia em engenharia e IA aplicada para PMEs com rigor corporativo e agilidade.",
                "Agentes de IA, automacao n8n, sites rapidos e sistemas proprios sem aprisionamento.",
                List.of(
                        new ItemDesc("Engenharia sem atalhos", "codigo estavel desde o dia 1."),
                        new ItemDesc("Atendimento direto", "sem intermediarios comerciais."),
                        new ItemDesc("Zero vendor lock-in", "codigo e VPS pertencem ao cliente."),
                        new ItemDesc("Clareza sem jargoes", "foco em resultado operacional."),
                        new ItemDesc("LGPD por padrao", "dados isolados e auditoria completa.")
                ),
                "Clinicas, escritorios, prestadores de servicos, software houses e operacoes B2B.",
                List.of("PMEs MULTI-SETOR", "PORTO ALEGRE & REMOTO BR"),
                List.of("Demora no WhatsApp fora do horario.", "Retrabalho entre formularios e planilhas.", "Planilhas frageis sem controle de acesso."),
                List.of("Triagem 24/7 via API Oficial Meta.", "Infraestrutura self-hosted sem taxas por tarefa.", "Evolucao modular por etapas."),
                "Site oficial, WhatsApp direto, E-mail e Instagram (@rocha_consultoria_ti).",
                "Engenheiro Sabio + Parceiro",
                "Autoridade tecnica de +20 anos traduzida em linguagem objetiva e entregas previsiveis.",
                List.of("Tecnica", "Direta", "Confiavel", "Transparente", "Pragmatica"),
                List.of(
                        new ItemDesc("Foco no problema real", "Comecar pelo gargalo da rotina antes da stack."),
                        new ItemDesc("Zero jargoes gratuitos", "Explicar RAG e n8n pelo beneficio pratico."),
                        new ItemDesc("Transparencia contratual", "Escopo fechado, propriedade do codigo e RPA."),
                        new ItemDesc("Evidencia em producao", "Provar capacidade com telas reais (Case Synapse).")
                ),
                List.of(
                        new MicrocopyRow("Hero (H1)", "IA magica no piloto automatico.", "Consultoria em TI: Agentes de IA, Automacao e Sistemas sob Medida"),
                        new MicrocopyRow("Botao CTA", "Falar com robo", "Conversar no WhatsApp"),
                        new MicrocopyRow("IA WhatsApp", "Bot sem limites", "API Oficial da Meta, base validada e transferencia humana."),
                        new MicrocopyRow("Propriedade", "Mensalidade por usuario", "Codigo-fonte e automacoes n8n na VPS propria da empresa.")
                ),
                "Atendimento direto como autonomo com contrato fechado, recibo/RPA e entrega integral do codigo.",
                "GOVERNANCA TECNICA, API OFICIAL & LGPD",
                "Agentes de IA utilizam exclusivamente a API Oficial do WhatsApp Business (Meta) sobre base validada, com isolamento multi-empresa e aderencia a LGPD.",
                "CR",
                faviconSvg,
                List.of("CARLOS", "ROCHA"),
                "CONSULTORIA EM TI",
                "Moldura 0px (#0B1324), barra superior ciano, C em arco tecnico, R branco e no #2DD4BF.",
                "Wordmark em 3 linhas empilhadas (CARLOS / ROCHA / CONSULTORIA EM TI) com alta legibilidade.",
                "Logos da stack (Java, Spring, Keycloak, n8n, Kafka, Docker) exibidos com aviso de propriedade no rodape.",
                "#060D1A", "#334155", "#0284C7", "#38BDF8", "#0F766E", "#2DD4BF",
                "#F8FAFC", "#F1F5F9", "#060D1A", "#0D1628", "#132038",
                "#0F172A", "#F8FAFC", "#475569", "#94A3B8",
                "#0F766E", "#2DD4BF", "#B91C1C", "#FFB4AB",
                "Pantone 289 C", "Pantone 432 C", "Pantone 2995 C", "Pantone 298 C",
                "Sora", "600 · 700", "Geometrica contemporanea para titulos e KPIs.",
                "Plus Jakarta Sans", "400 · 500 · 600 · 700", "Alta legibilidade em UI e metricas tabulares.",
                "Ambas sob SIL Open Font License 1.1, servidas localmente em /fonts/*.woff2.",
                null,
                "Cantos retos 0px com filete superior de 2px em Ciano (#38BDF8 / #0284C7) ou Turquesa (#2DD4BF / #0F766E).",
                "Icones lineares 1.5px em caixas quadradas 0px (40x40px).",
                List.of("Agentes IA", "Automacao", "Sistemas", "Seguranca", "SLA / Painel", "WhatsApp"),
                null,
                List.of("Telas reais do Synapse Help Desk B2B.", "Diagramas tecnicos limpos em fundo Navy."),
                List.of("Robos 3D brilhantes ou hologramas cliches.", "Fotos genericas de banco de imagem."),
                List.of("Impacto", "Solucoes", "Synapse", "Processo", "Contato"),
                "Consultoria em TI: Agentes de IA, Automacao e Sistemas sob Medida",
                "Mais de 20 anos de engenharia corporativa aplicados para acelerar o atendimento e escalar a operacao.",
                "Conversar no WhatsApp",
                "Ver case em producao (Synapse)",
                List.of("+20 anos em TI", "Atendimento direto", "IA e codigo proprio", "Porto Alegre/RS"),
                null,
                List.of(
                        new RotaItem("/#inicio", "Hero Stage, CTAs e 4 provas."),
                        new RotaItem("/#solucoes", "4 frentes: IA, Sites, n8n e Sistemas."),
                        new RotaItem("/#case-synapse", "Case Help Desk B2B com 6 telas."),
                        new RotaItem("/privacidade", "Politica de Privacidade e LGPD.")
                ),
                List.of(
                        new SecaoHomeItem("01 · Header + Hero Stage", "Proposta, CTAs e 4 provas", true),
                        new SecaoHomeItem("02 · Impacto (Antes vs. Depois)", "4 abas: IA, n8n, Sistema e Site", false),
                        new SecaoHomeItem("03 · Solucoes (4 Frentes)", "WhatsApp Meta, Sites, n8n, Sob Medida", false),
                        new SecaoHomeItem("04 · Case Synapse B2B", "4 metricas + 6 telas + implantacao", true),
                        new SecaoHomeItem("05 · Diferenciais (+20 anos)", "TI corporativa + atendimento publico", false),
                        new SecaoHomeItem("06 · Tecnologias & Arquitetura", "Java 25, Spring, Keycloak, n8n, pgvector", false),
                        new SecaoHomeItem("07 · Processo + Entrada", "4 etapas + diagnostico gratuito", false),
                        new SecaoHomeItem("08 · FAQ + WhatsApp + Footer", "7 duvidas + compositor + LGPD", true)
                ),
                null,
                "Compativel com CSS (:root / light-dark()), Angular, Bootstrap 5 (0px) e Tailwind CSS.",
                "Agentes de IA, Automacao e Sistemas sob Medida",
                "Engenharia corporativa (+20 anos) para PMEs e B2B",
                "@rocha_consultoria_ti",
                "AGENTES DE IA · WHATSAPP",
                "Seu WhatsApp perde leads fora do horario?",
                "Triagem 24/7 pela API Oficial da Meta sem bloqueios.",
                "Triagem com base validada",
                "Antes: espera de horas. Depois: resposta imediata e transferencia para humano.",
                "Diagnostico gratuito para sua operacao.",
                "Link na bio · WhatsApp",
                null,
                "Porto Alegre/RS · Atendimento remoto para todo o Brasil (LGPD)."
        );

        byte[] pdf = generator.generateEditorial16PagesPdf(spec);
        assertThat(pdf).isNotEmpty();

        try (PDDocument doc = Loader.loadPDF(pdf)) {
            assertThat(doc.getNumberOfPages()).isEqualTo(16);
            PDRectangle box = doc.getPage(0).getMediaBox();
            assertThat(box.getWidth()).isGreaterThan(box.getHeight());
            assertThat(box.getWidth()).isBetween(840f, 845f);
            assertThat(box.getHeight()).isBetween(593f, 598f);
        }

        String css = artifactsGenerator.generateDesignTokensCss(spec);
        assertThat(css).contains("--bg-canvas-dark: #060D1A").contains("--radius-sm: 0px");

        String md = artifactsGenerator.generateDesignMarkdown(spec);
        assertThat(md).contains("# DESIGN.md — Carlos Rocha Consultoria em TI").contains("AAA");

        String svg = artifactsGenerator.generateMonogramSvg(spec, true);
        assertThat(svg).contains("<svg").contains("#0B1324");
    }

    @Test
    void shouldEscapeCssAndYamlFrontmatterInGeneratedArtifacts() {
        BrandManualSpec dirty = new BrandManualSpec(
                "Marca */ \"Injetada\"\ncolorMode: DARK",
                null, "1.0\n", "Dez*/2026", null, null, null, null,
                null, null, null, null, null, null,
                "dark", "sans", 4,
                "Big */ \"Idea\"\nevil: true", null, null, null,
                null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null, null, null,
                "Sora'; } body { display: none; }", null, null,
                "Plus Jakarta\\Sans'", null, null, null, null,
                null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null, null, null
        );

        String css = artifactsGenerator.generateDesignTokensCss(dirty);
        assertThat(css)
                .doesNotContain("Marca */")
                .doesNotContain("body { display: none; }")
                .contains("Sora\\'  body  display: none");

        String md = artifactsGenerator.generateDesignMarkdown(dirty);
        String frontmatter = md.substring(0, md.indexOf("\n---\n") + 5);
        assertThat(frontmatter)
                .contains("name: \"Marca */ \\\"Injetada\\\" colorMode: DARK — Big */ \\\"Idea\\\" evil: true\"")
                .doesNotContain("\nevil: true");
    }

    @Test
    void shouldStripDangerousSvgElementsAndExternalAttributes() {
        String maliciousSvg = """
                <svg xmlns="http://www.w3.org/2000/svg" xmlns:xlink="http://www.w3.org/1999/xlink" xml:base="http://169.254.169.254/" onload="alert(1)" viewBox="0 0 64 64">
                  <defs>
                    <linearGradient id="grad"><stop offset="0%" stop-color="#38BDF8"/></linearGradient>
                  </defs>
                  <script>alert('xss')</script>
                  <color-profile name="ssrf" xlink:href="http://127.0.0.1:8080/profile.icc"/>
                  <image href="https://evil.example/track.png" width="10" height="10"/>
                  <font><font-face font-family="Evil"/></font>
                  <style>@import url('https://evil.example/steal.css');</style>
                  <rect width="64" height="64" fill="url(#grad)" style="background-image:url(http://evil.example/a.png)"/>
                  <use xlink:href="#grad"/>
                  <use xlink:href="https://evil.example/other.svg#icon"/>
                </svg>
                """;

        String sanitized = artifactsGenerator.normalizeInlineSvg(maliciousSvg, 128, 128);

        assertThat(sanitized)
                .doesNotContain("<script")
                .doesNotContain("<color-profile")
                .doesNotContain("<image")
                .doesNotContain("<font")
                .doesNotContain("xml:base")
                .doesNotContain("onload")
                .doesNotContain("@import")
                .doesNotContain("evil.example")
                .doesNotContain("169.254.169.254")
                .doesNotContain("127.0.0.1")
                .contains("fill=\"url(#grad)\"")
                .contains("xlink:href=\"#grad\"");
    }

    @Test
    void shouldGenerateExact16PageManualWithEmbeddedRasterBrandAssetsAndKeepExternalUrisBlocked() throws Exception {
        String logoDarkUri = createDataUri(128, 128, new Color(0x06, 0x0D, 0x1A));
        String logoLightUri = createDataUri(128, 128, new Color(0xF8, 0xFA, 0xFC));
        String horizDarkUri = createDataUri(320, 96, new Color(0x0D, 0x16, 0x28));
        String horizLightUri = createDataUri(320, 96, new Color(0xF1, 0xF5, 0xF9));
        String iconUri = createDataUri(64, 64, new Color(0x38, 0xBD, 0xF8));
        String visualUri = createDataUri(320, 180, new Color(0x0F, 0x76, 0x6E));
        String bannerUri = createDataUri(320, 180, new Color(0x02, 0x84, 0xC7));
        String socialUri = createDataUri(160, 200, new Color(0x13, 0x20, 0x38));

        ResolvedBrandAssets assets = new ResolvedBrandAssets(
                logoDarkUri,
                logoLightUri,
                horizDarkUri,
                horizLightUri,
                List.of(iconUri, iconUri, iconUri, iconUri, iconUri, iconUri),
                visualUri,
                bannerUri,
                socialUri
        );

        BrandManualSpec spec = new BrandManualSpec(
                "Rocha Tech",
                null, "1.0", "Dezembro de 2026", null, null, null, null,
                null, null, null, null, null, null,
                "dark", "sans", 0, "Engenharia de Precisao", null, null, null,
                null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null,
                null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null, null, null
        );

        byte[] pdfWithoutImages = generator.generateEditorial16PagesPdf(spec);
        byte[] pdfWithImages = generator.generateEditorial16PagesPdf(spec, assets);

        int imagesWithoutAssets = countEmbeddedImages(pdfWithoutImages);
        int imagesWithAssets = countEmbeddedImages(pdfWithImages);
        assertThat(imagesWithAssets).isGreaterThan(imagesWithoutAssets);
        assertThat(imagesWithAssets).isGreaterThanOrEqualTo(10);

        try (PDDocument doc = Loader.loadPDF(pdfWithImages)) {
            assertThat(doc.getNumberOfPages()).isEqualTo(16);
            PDRectangle box = doc.getPage(0).getMediaBox();
            assertThat(box.getWidth()).isGreaterThan(box.getHeight());

            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setStartPage(16);
            stripper.setEndPage(16);
            String page16Text = stripper.getText(doc);
            assertThat(page16Text).contains("Ativos Raster Nano Banana 3");
            assertThat(page16Text).contains("13 arquivo(s) PNG");
        }

        assertThat(ResolvedBrandAssets.isAllowedDataUri(logoDarkUri)).isTrue();
        assertThat(ResolvedBrandAssets.isAllowedDataUri("http://169.254.169.254/metadata")).isFalse();
        assertThat(ResolvedBrandAssets.isAllowedDataUri("https://evil.example/logo.png")).isFalse();
        assertThat(ResolvedBrandAssets.isAllowedDataUri("file:///etc/passwd")).isFalse();
        assertThat(ResolvedBrandAssets.isAllowedDataUri("data:image/svg+xml;base64,PHN2Zz4=")).isFalse();
    }

    private static int countEmbeddedImages(byte[] pdfBytes) throws Exception {
        int count = 0;
        try (PDDocument doc = Loader.loadPDF(pdfBytes)) {
            for (PDPage page : doc.getPages()) {
                PDResources res = page.getResources();
                if (res == null) {
                    continue;
                }
                for (COSName name : res.getXObjectNames()) {
                    if (res.getXObject(name) instanceof PDImageXObject) {
                        count++;
                    }
                }
            }
        }
        return count;
    }

    private static String createDataUri(int w, int h, Color fill) throws Exception {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(fill);
        g.fillRect(0, 0, w, h);
        g.setColor(Color.WHITE);
        g.fillOval(w / 4, h / 4, Math.max(8, w / 2), Math.max(8, h / 2));
        g.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "png", out);
        return ResolvedBrandAssets.toDataUri(out.toByteArray(), "image/png");
    }
}
