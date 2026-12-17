package br.com.identidadevisual.pdf;

import br.com.identidadevisual.exception.ManualGenerationException;
import br.com.identidadevisual.pdf.BrandManualSpec.ItemAlvo;
import br.com.identidadevisual.pdf.BrandManualSpec.ItemDesc;
import br.com.identidadevisual.pdf.BrandManualSpec.MicrocopyRow;
import br.com.identidadevisual.pdf.BrandManualSpec.RotaItem;
import br.com.identidadevisual.pdf.BrandManualSpec.ScaleRow;
import br.com.identidadevisual.pdf.BrandManualSpec.SecaoHomeItem;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import com.openhtmltopdf.svgsupport.BatikSVGDrawer;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.Locale;

/**
 * Gerador editorial de 16 paginas em formato A4 Paisagem (297mm x 210mm)
 * utilizando OpenHTMLtoPDF + Batik SVG + fontes TrueType embutidas.
 */
@Component
public class EditorialBrandManualGenerator {

    private final BrandArtifactsGenerator artifactsGenerator;

    public EditorialBrandManualGenerator(BrandArtifactsGenerator artifactsGenerator) {
        this.artifactsGenerator = artifactsGenerator;
    }

    public byte[] generateEditorial16PagesPdf(BrandManualSpec rawSpec) {
        if (rawSpec == null) {
            throw new IllegalArgumentException("BrandManualSpec nao pode ser nulo.");
        }
        BrandManualSpec s = rawSpec.resolved();
        String xhtml = buildDocument(s);

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.useFastMode();
            builder.useUriResolver((baseUri, uri) -> null);
            BundledFontsRegistrar.registerAll(builder);
            builder.useSVGDrawer(new BatikSVGDrawer());
            builder.withHtmlContent(xhtml, null);
            builder.toStream(out);
            builder.run();

            byte[] pdfBytes = out.toByteArray();
            if (pdfBytes.length < 5 || pdfBytes[0] != '%' || pdfBytes[1] != 'P') {
                throw new ManualGenerationException("Saida gerada nao possui assinatura PDF valida.", null);
            }
            return pdfBytes;
        } catch (ManualGenerationException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ManualGenerationException("Erro ao renderizar manual editorial 16 paginas: " + ex.getMessage(), ex);
        }
    }

    private String buildDocument(BrandManualSpec s) {
        boolean darkFirst = "dark".equalsIgnoreCase(s.modoPadrao());
        String displayFamily = "serif".equalsIgnoreCase(s.estiloDisplay())
                ? "\"BrandDisplaySerif\", Georgia, serif"
                : "\"BrandDisplaySans\", Ubuntu, sans-serif";
        int r = s.raioBordaPx();

        String coverBg = darkFirst ? s.bgCanvasDark() : s.primaria();
        String coverAccent = darkFirst ? s.destaqueDark() : s.destaqueLight();
        String coverSecAccent = darkFirst ? s.accentSecundarioDark() : s.destaqueLight();
        String coverText = "#F8FAFC";
        String coverMuted = "#CBD5E1";

        String pageBg = s.bgCanvasLight();
        String surfaceBg = s.bgSurfaceLight();
        String borderCol = "#CBD5E1";
        String inkMain = s.textoLight();
        String inkMuted = s.mutedLight();
        String accLight = s.destaqueLight();
        String accLightReadable = ColorMath.contrastRatio(accLight, pageBg) >= 4.5 ? accLight : "#0369A1";
        String accSecLight = s.accentSecundarioLight();

        String css = """
                @page { size: 297mm 210mm; margin: 0; }
                * { box-sizing: border-box; }
                body {
                    margin: 0; padding: 0;
                    font-family: "BrandBody", Roboto, Helvetica, Arial, sans-serif;
                    font-size: 8.4pt; line-height: 1.38;
                    color: %s; background-color: %s;
                }
                .slide {
                    width: 297mm; height: 209mm;
                    position: relative; overflow: hidden;
                    page-break-after: always;
                    background-color: %s;
                    padding: 10mm 13mm 11mm 13mm;
                }
                .slide-last { page-break-after: auto; }
                .cover-slide {
                    background-color: %s;
                    color: %s;
                    padding: 14mm 15mm 12mm 15mm;
                }
                .top-accent-strip {
                    position: absolute; top: 0; left: 0; width: 297mm; height: 1.4mm;
                    background-color: %s;
                }
                .hdr {
                    border-bottom: 0.6pt solid %s;
                    padding-bottom: 2.2mm; margin-bottom: 3.2mm;
                }
                .hdr-table { width: 100%%; border-collapse: collapse; table-layout: fixed; }
                .hdr-left { font-size: 6.8pt; font-weight: bold; color: %s; letter-spacing: 0.7pt; text-transform: uppercase; }
                .hdr-right { font-size: 6.8pt; font-weight: bold; color: %s; letter-spacing: 0.8pt; text-transform: uppercase; text-align: right; }
                .pg-title {
                    font-family: %s;
                    font-size: 17.5pt; font-weight: bold; color: %s;
                    margin: 0 0 1.4mm 0; line-height: 1.15;
                }
                .pg-sub {
                    font-size: 8.4pt; color: %s; margin: 0 0 3.8mm 0; line-height: 1.32;
                }
                .ftr {
                    position: absolute; left: 13mm; right: 13mm; bottom: 5.5mm;
                    border-top: 0.6pt solid %s; padding-top: 2mm;
                }
                .ftr-table { width: 100%%; border-collapse: collapse; table-layout: fixed; }
                .ftr-left { font-size: 6.9pt; color: %s; }
                .ftr-right { font-size: 6.9pt; font-weight: bold; color: %s; text-align: right; }

                table.grid { width: 100%%; border-collapse: separate; border-spacing: 3.6mm 0; margin: 0 -3.6mm; table-layout: fixed; }
                table.grid td.col { vertical-align: top; padding: 0; }
                table.grid-tight { width: 100%%; border-collapse: separate; border-spacing: 2.6mm 0; margin: 0 -2.6mm; table-layout: fixed; }
                table.grid-tight td.col { vertical-align: top; padding: 0; }

                .card {
                    background-color: #FFFFFF;
                    border: 0.7pt solid %s;
                    border-radius: %dpx;
                    padding: 3.5mm 4mm;
                    margin-bottom: 3.2mm;
                }
                .card-surface { background-color: %s; }
                .card-dark {
                    background-color: %s; color: %s;
                    border: 0.7pt solid #263449;
                    border-radius: %dpx;
                    padding: 3.5mm 4mm;
                    margin-bottom: 3.2mm;
                }
                .bar-top-prim { border-top: 2.2pt solid %s; }
                .bar-top-sec { border-top: 2.2pt solid %s; }
                .bar-top-cyan { border-top: 2.2pt solid %s; }

                .card-title {
                    font-size: 7.5pt; font-weight: bold; letter-spacing: 0.5pt;
                    text-transform: uppercase; color: %s;
                    border-bottom: 0.5pt solid %s;
                    padding-bottom: 1.6mm; margin: 0 0 2.5mm 0;
                }
                .card-title-dark {
                    font-size: 7.5pt; font-weight: bold; letter-spacing: 0.5pt;
                    text-transform: uppercase; color: %s;
                    border-bottom: 0.5pt solid #263449;
                    padding-bottom: 1.6mm; margin: 0 0 2.5mm 0;
                }
                .eyebrow {
                    font-size: 6.8pt; font-weight: bold; letter-spacing: 0.7pt;
                    text-transform: uppercase; color: %s; margin: 0 0 0.8mm 0;
                }
                .mono { font-family: "BrandMono", monospace; }
                .display { font-family: %s; }
                .badge {
                    display: inline-block; padding: 0.8mm 2.2mm;
                    font-size: 6.6pt; font-weight: bold;
                    background-color: %s; color: %s;
                    border: 0.5pt solid %s; border-radius: %dpx;
                    margin-right: 1.5mm; margin-bottom: 1mm;
                }
                .badge-ok { background-color: #E6F4F1; color: %s; border: 0.5pt solid %s; }
                .badge-err { background-color: #FEF2F2; color: %s; border: 0.5pt solid %s; }

                table.data { width: 100%%; border-collapse: collapse; font-size: 7.3pt; }
                table.data th {
                    background-color: %s; color: %s;
                    text-align: left; padding: 1.8mm 2.4mm; font-size: 6.8pt;
                    text-transform: uppercase; letter-spacing: 0.4pt;
                }
                table.data td { padding: 1.7mm 2.4mm; border-bottom: 0.4pt solid %s; vertical-align: top; }
                table.data tr.alt td { background-color: %s; }

                .code-box {
                    background-color: %s; color: %s;
                    border: 0.7pt solid #263449; border-top: 2.2pt solid %s;
                    border-radius: %dpx; padding: 3mm 3.5mm;
                    font-family: "BrandMono", monospace; font-size: 6.5pt; line-height: 1.38;
                    white-space: pre-wrap;
                }
                .btn-sim {
                    display: inline-block; padding: 1.4mm 3.2mm;
                    font-size: 7pt; font-weight: bold; border-radius: %dpx;
                    margin-right: 1.8mm;
                }
                .input-sim {
                    border: 0.8pt solid %s; border-radius: %dpx;
                    padding: 1.3mm 2.2mm; font-size: 7pt; background-color: #FFFFFF;
                }
                ul.clean { margin: 0; padding-left: 3.6mm; }
                ul.clean li { margin-bottom: 1.2mm; }
                p.tight { margin: 0 0 1.8mm 0; }
                """.formatted(
                inkMain, pageBg, pageBg,
                coverBg, coverText, coverAccent,
                borderCol, inkMuted, accLightReadable,
                displayFamily, inkMain, inkMuted,
                borderCol, inkMuted, inkMain,
                borderCol, r, surfaceBg,
                s.bgCanvasDark(), s.textoDark(), r,
                accLight, accSecLight, s.destaqueDark(),
                inkMain, borderCol,
                s.destaqueDark(),
                accLightReadable,
                displayFamily,
                surfaceBg, accLightReadable, borderCol, r,
                accSecLight, accSecLight, s.erroLight(), s.erroLight(),
                s.bgCanvasDark(), s.textoDark(), borderCol, surfaceBg,
                s.bgCanvasDark(), s.textoDark(), s.destaqueDark(), r,
                r,
                borderCol, r
        );

        StringBuilder pages = new StringBuilder();
        pages.append(buildPage01(s, coverBg, coverAccent, coverSecAccent, coverText, coverMuted));
        pages.append(buildPage02(s, accLightReadable));
        pages.append(buildPage03(s, accLightReadable, accSecLight));
        pages.append(buildPage04(s, accLightReadable));
        pages.append(buildPage05(s, accLightReadable));
        pages.append(buildPage06(s, accLightReadable));
        pages.append(buildPage07(s, accLightReadable));
        pages.append(buildPage08(s, accLightReadable));
        pages.append(buildPage09(s, accLightReadable));
        pages.append(buildPage10(s, accLightReadable));
        pages.append(buildPage11(s, accLightReadable));
        pages.append(buildPage12(s, accLightReadable));
        pages.append(buildPage13(s, accLightReadable));
        pages.append(buildPage14(s, accLightReadable));
        pages.append(buildPage15(s, accLightReadable));
        pages.append(buildPage16(s, accLightReadable));

        return """
                <?xml version="1.0" encoding="UTF-8"?>
                <!DOCTYPE html PUBLIC "-//W3C//DTD XHTML 1.0 Strict//EN"
                  "http://www.w3.org/TR/xhtml1/DTD/xhtml1-strict.dtd">
                <html xmlns="http://www.w3.org/1999/xhtml" xml:lang="pt-BR" lang="pt-BR">
                <head>
                    <meta http-equiv="Content-Type" content="text/html; charset=UTF-8" />
                    <title>%s - Manual de Identidade Visual e Diretrizes Web</title>
                    <style type="text/css">
                /*<![CDATA[*/
                %s
                /*]]>*/
                    </style>
                </head>
                <body>
                %s
                </body>
                </html>
                """.formatted(esc(s.nomeMarca()), css, pages.toString());
    }

    private String chromeStart(BrandManualSpec s, int pageNum, String sectionTag, String title, String sub, boolean isLast) {
        String cls = isLast ? "slide slide-last" : "slide";
        return """
                <div class="%s">
                    <div class="hdr">
                        <table class="hdr-table"><tr>
                            <td class="hdr-left">%s  ·  MANUAL DE IDENTIDADE VISUAL &amp; DIRETRIZES WEB</td>
                            <td class="hdr-right">%s</td>
                        </tr></table>
                    </div>
                    <h1 class="pg-title">%s</h1>
                    <p class="pg-sub">%s</p>
                """.formatted(cls, esc(s.nomeMarca().toUpperCase(Locale.ROOT)), esc(sectionTag), esc(title), esc(sub));
    }

    private String chromeEnd(BrandManualSpec s, int pageNum) {
        return """
                    <div class="ftr">
                        <table class="ftr-table"><tr>
                            <td class="ftr-left">%s  |  %s  ·  Versão %s  ·  %s</td>
                            <td class="ftr-right">Página %02d / 16</td>
                        </tr></table>
                    </div>
                </div>
                """.formatted(esc(s.bigIdea()), esc(s.dominio()), esc(s.versao()), esc(s.data()), pageNum);
    }

    // -----------------------------------------------------------------------
    // PAGINA 1 — Capa & Ficha Tecnica
    // -----------------------------------------------------------------------
    private String buildPage01(BrandManualSpec s, String bg, String acc, String secAcc, String txtCol, String muted) {
        String logoSvg = scaleSvg(artifactsGenerator.generateHorizontalLogoSvg(s, true, null), 260, 48);
        String monoWater = scaleSvg(artifactsGenerator.generateMonogramSvg(s, true), 195, 195);
        return """
                <div class="slide cover-slide">
                    <div class="top-accent-strip"></div>
                    <table style="width:100%%; border-collapse:collapse; table-layout:fixed; margin-top:4mm;">
                        <tr>
                            <td style="width:62%%; vertical-align:top; padding-right:8mm;">
                                <div style="margin-bottom:16mm;">%s</div>
                                <div style="font-size:7.5pt; font-weight:bold; letter-spacing:1.4pt; color:%s; text-transform:uppercase; margin-bottom:3mm;">
                                    DOCUMENTO OFICIAL DE MARCA &amp; DESIGN SYSTEM
                                </div>
                                <div class="display" style="font-size:31pt; font-weight:bold; line-height:1.08; color:%s; margin-bottom:5mm;">
                                    Manual de Identidade<br/>Visual e Diretrizes Web
                                </div>
                                <div style="margin-bottom:6mm;">
                                    <span style="display:inline-block; width:22mm; height:1mm; background-color:%s;"></span><span style="display:inline-block; width:9mm; height:1mm; background-color:%s;"></span>
                                </div>
                                <div class="display" style="font-size:13pt; font-weight:bold; color:%s; margin-bottom:4mm;">
                                    “%s”
                                </div>
                                <p style="font-size:9pt; line-height:1.48; color:%s; max-width:130mm;">
                                    %s
                                </p>
                            </td>
                            <td style="width:38%%; vertical-align:middle; text-align:center;">
                                <div style="border:0.7pt solid #263449; padding:8mm; background-color:%s; display:inline-block;">
                                    <div style="opacity:0.30;">%s</div>
                                    <div class="mono" style="font-size:7pt; color:%s; margin-top:3mm;">MALHA 8x × 8x · SISTEMA OFICIAL</div>
                                </div>
                            </td>
                        </tr>
                    </table>
                    <div style="position:absolute; left:15mm; right:15mm; bottom:18mm; border-top:0.7pt solid #263449; padding-top:4.5mm;">
                        <table style="width:100%%; border-collapse:collapse; table-layout:fixed;">
                            <tr>
                                <td style="vertical-align:top; padding-right:4mm;">
                                    <div style="font-size:6.8pt; font-weight:bold; letter-spacing:1pt; color:%s; margin-bottom:1.2mm;">TITULAR DA MARCA</div>
                                    <div style="font-size:8.2pt; color:%s;">%s<br/>%s</div>
                                </td>
                                <td style="vertical-align:top; padding-right:4mm;">
                                    <div style="font-size:6.8pt; font-weight:bold; letter-spacing:1pt; color:%s; margin-bottom:1.2mm;">POSICIONAMENTO</div>
                                    <div style="font-size:8.2pt; color:%s;">%s<br/>%s</div>
                                </td>
                                <td style="vertical-align:top; padding-right:4mm;">
                                    <div style="font-size:6.8pt; font-weight:bold; letter-spacing:1pt; color:%s; margin-bottom:1.2mm;">ESCOPO DO MANUAL</div>
                                    <div style="font-size:8.2pt; color:%s;">%s</div>
                                </td>
                                <td style="vertical-align:top;">
                                    <div style="font-size:6.8pt; font-weight:bold; letter-spacing:1pt; color:%s; margin-bottom:1.2mm;">VERSÃO &amp; DATA</div>
                                    <div style="font-size:8.2pt; color:%s;">Versão %s (Oficial)<br/>%s</div>
                                </td>
                            </tr>
                        </table>
                    </div>
                    <div style="position:absolute; left:15mm; right:15mm; bottom:7mm;">
                        <table style="width:100%%; border-collapse:collapse;">
                            <tr>
                                <td style="font-size:7pt; color:%s;">Documento normativo para designers, desenvolvedores front-end e parceiros de comunicação.</td>
                                <td style="font-size:7pt; font-weight:bold; color:%s; text-align:right;">Página 01 / 16</td>
                            </tr>
                        </table>
                    </div>
                </div>
                """.formatted(
                logoSvg, acc, txtCol, acc, secAcc, txtCol, esc(s.tagline()), muted, esc(s.descricaoBigIdea()),
                s.bgSurfaceDark(), monoWater, muted,
                secAcc, txtCol, esc(s.titular()), esc(s.localizacao()),
                secAcc, txtCol, esc(s.posicionamento()), esc(s.bigIdea()),
                secAcc, txtCol, esc(s.escopo()),
                secAcc, txtCol, esc(s.versao()), esc(s.data()),
                muted, acc
        );
    }

    // -----------------------------------------------------------------------
    // PAGINA 2 — Sumario, Proposito e Governanca
    // -----------------------------------------------------------------------
    private String buildPage02(BrandManualSpec s, String acc) {
        StringBuilder tocRows = new StringBuilder();
        String[][] toc = {
                {"01", "Capa e Ficha Técnica", "Pág. 01"},
                {"02", "Introdução, Governança e Compliance", "Pág. 02"},
                {"03", "Plataforma de Marca, Persona e Identidade Verbal", "Págs. 03–04"},
                {"04", "Logotipo, Malha Construtiva, Respiro e Proibições", "Págs. 05–07"},
                {"05", "Sistema Cromático (Dark/Light) e Matriz WCAG", "Págs. 08–09"},
                {"06", "Sistema Tipográfico e Escala Web", "Pág. 10"},
                {"07", "Elementos Secundários, Iconografia e Imagem", "Pág. 11"},
                {"08", "Diretrizes do Site, UX, Estados e Design Tokens", "Págs. 12–14"},
                {"09", "Aplicações Práticas, Checklist e Gate Final", "Págs. 15–16"}
        };
        for (int i = 0; i < toc.length; i++) {
            String rowCls = i % 2 == 1 ? " class=\"alt\"" : "";
            tocRows.append("<tr%s><td class=\"mono\" style=\"width:12%%; font-weight:bold; color:%s;\">%s</td><td style=\"width:68%%;\">%s</td><td class=\"mono\" style=\"width:20%%; text-align:right;\">%s</td></tr>"
                    .formatted(rowCls, acc, toc[i][0], esc(toc[i][1]), toc[i][2]));
        }

        return chromeStart(s, 2, "02 · Introdução e Governança",
                "Sumário, Propósito e Governança",
                "Guia único que integra identidade visual de marca e sistema de interface web, garantindo coerência técnica e editorial.", false)
                + """
                <table class="grid">
                    <tr>
                        <td class="col" style="width:45%%;">
                            <div class="card" style="height:132mm;">
                                <div class="card-title">ÍNDICE DO MANUAL (16 PÁGINAS)</div>
                                <table class="data" style="margin-bottom:4mm;">%s</table>
                                <p class="tight" style="font-size:7.6pt; color:%s; border-top:0.5pt solid #CBD5E1; padding-top:2.5mm;">
                                    <strong>Nota de Governança:</strong> %s
                                </p>
                            </div>
                        </td>
                        <td class="col" style="width:55%%;">
                            <div class="card bar-top-prim">
                                <div class="card-title">PROPÓSITO E QUANDO CONSULTAR</div>
                                <ul class="clean" style="font-size:7.8pt;">
                                    <li><strong>Novas peças comerciais e sociais:</strong> consultar seções 04, 05, 06 e 07 antes de diagramar apresentações ou carrosséis.</li>
                                    <li><strong>Desenvolvimento e evolução do site:</strong> consultar seções 05, 06 e 08 utilizando os Design Tokens CSS (:root) para manter contraste WCAG.</li>
                                    <li><strong>Redação de copys e atendimento:</strong> consultar a seção 03 para alinhar tom de voz e microcopy.</li>
                                    <li><strong>Regra de alteração:</strong> nenhuma variação de cor, proporção ou raio fora deste documento deve ser aplicada sem revisão.</li>
                                </ul>
                            </div>
                            <div class="card">
                                <div class="card-title">BRAND STYLE GUIDE VS. DESIGN SYSTEM (WEB)</div>
                                <table class="data">
                                    <tr><th>DIMENSÃO</th><th>STYLE GUIDE (MARCA)</th><th>DESIGN SYSTEM (WEB)</th></tr>
                                    <tr><td><strong>Foco</strong></td><td>Logotipo, voz e direção visual</td><td>Tokens CSS, estados UI e Dark/Light</td></tr>
                                    <tr class="alt"><td><strong>Cores</strong></td><td>HEX, RGB, CMYK e Pantone</td><td>Tokens semânticos (--bg-canvas, CTA)</td></tr>
                                    <tr><td><strong>Tipografia</strong></td><td>%s + %s</td><td>Escala fluida (clamp) e tabular-nums</td></tr>
                                    <tr class="alt"><td><strong>Aplicação</strong></td><td>Propostas, social e e-mail</td><td>%s</td></tr>
                                </table>
                            </div>
                            <div class="card card-surface bar-top-sec">
                                <div class="eyebrow" style="color:%s;">%s</div>
                                <p class="tight" style="font-size:7.8pt;">%s</p>
                            </div>
                        </td>
                    </tr>
                </table>
                """.formatted(
                tocRows.toString(), s.mutedLight(), esc(s.notaGovernanca()),
                esc(s.fonteDisplay()), esc(s.fonteCorpo()), esc(s.frameworkIntegracao()),
                s.accentSecundarioLight(), esc(s.tituloCompliance()), esc(s.textoCompliance())
        )
                + chromeEnd(s, 2);
    }

    // -----------------------------------------------------------------------
    // PAGINA 3 — Plataforma de Marca, Pilares Esteticos e Persona
    // -----------------------------------------------------------------------
    private String buildPage03(BrandManualSpec s, String acc, String accSec) {
        StringBuilder valsHtml = new StringBuilder("<ul class=\"clean\" style=\"font-size:7.7pt;\">");
        for (ItemDesc v : limit(s.valores(), 5)) {
            valsHtml.append("<li><strong>").append(esc(v.titulo())).append(":</strong> ").append(esc(v.descricao())).append("</li>");
        }
        valsHtml.append("</ul>");

        StringBuilder pilaresHtml = new StringBuilder();
        for (ItemDesc p : limit(s.pilaresEsteticos(), 3)) {
            pilaresHtml.append("<p class=\"tight\" style=\"font-size:7.6pt;\"><strong>").append(esc(p.titulo()))
                    .append("</strong><br/>").append(esc(p.descricao())).append("</p>");
        }

        StringBuilder diffHtml = new StringBuilder();
        for (ItemAlvo d : limit(s.diferenciacao(), 2)) {
            diffHtml.append("<p class=\"tight\" style=\"font-size:7.6pt;\"><strong>").append(esc(d.alvo()))
                    .append(":</strong> ").append(esc(d.texto())).append("</p>");
        }

        StringBuilder badgesHtml = new StringBuilder();
        for (String b : limit(s.personaBadges(), 3)) {
            badgesHtml.append("<span class=\"badge\">").append(esc(b)).append("</span>");
        }

        StringBuilder doresHtml = new StringBuilder("<ul class=\"clean\" style=\"font-size:7.6pt;\">");
        for (String d : limit(s.personaDores(), 4)) {
            doresHtml.append("<li>").append(esc(d)).append("</li>");
        }
        doresHtml.append("</ul>");

        StringBuilder desejosHtml = new StringBuilder("<ul class=\"clean\" style=\"font-size:7.6pt;\">");
        for (String d : limit(s.personaDesejos(), 4)) {
            desejosHtml.append("<li>").append(esc(d)).append("</li>");
        }
        desejosHtml.append("</ul>");

        return chromeStart(s, 3, "03 · Plataforma de Marca",
                "Estratégia, Pilares Estéticos e Persona",
                "Antes da estética vem a clareza de posicionamento: traduzir a proposta da marca em decisões visuais coerentes.", false)
                + """
                <table class="grid">
                    <tr>
                        <td class="col" style="width:33%%;">
                            <div class="card bar-top-prim">
                                <div class="card-title">MISSÃO, VISÃO E PROPOSTA DE VALOR</div>
                                <div class="eyebrow">MISSÃO</div>
                                <p class="tight" style="font-size:7.7pt;">%s</p>
                                <div class="eyebrow">VISÃO</div>
                                <p class="tight" style="font-size:7.7pt;">%s</p>
                                <div class="eyebrow">PROPOSTA DE VALOR</div>
                                <p class="tight" style="font-size:7.7pt;">%s</p>
                            </div>
                            <div class="card">
                                <div class="card-title">VALORES INEGOCIÁVEIS</div>
                                %s
                            </div>
                        </td>
                        <td class="col" style="width:33%%;">
                            <div class="card-dark bar-top-cyan">
                                <div class="eyebrow" style="color:%s;">BIG IDEA VISUAL</div>
                                <div class="display" style="font-size:14pt; font-weight:bold; color:%s; margin-bottom:2mm;">%s</div>
                                <p class="tight" style="font-size:7.7pt; color:%s;">%s</p>
                            </div>
                            <div class="card">
                                <div class="card-title">3 PILARES ESTÉTICOS</div>
                                %s
                            </div>
                            <div class="card card-surface">
                                <div class="card-title">DIFERENCIAÇÃO COMPETITIVA</div>
                                %s
                            </div>
                        </td>
                        <td class="col" style="width:34%%;">
                            <div class="card bar-top-sec" style="height:132mm;">
                                <div class="card-title">PERSONA IDEAL &amp; PÚBLICO-ALVO</div>
                                <div style="margin-bottom:2mm;">%s</div>
                                <div class="eyebrow">PERFIL</div>
                                <p class="tight" style="font-size:7.7pt;">%s</p>
                                <div class="eyebrow">PRINCIPAIS DORES</div>
                                %s
                                <div class="eyebrow" style="margin-top:2mm;">DESEJOS E OBJETIVOS</div>
                                %s
                                <div class="eyebrow" style="margin-top:2mm;">CANAIS DE ENCONTRO</div>
                                <p class="tight" style="font-size:7.7pt;">%s</p>
                            </div>
                        </td>
                    </tr>
                </table>
                """.formatted(
                esc(s.missao()), esc(s.visao()), esc(s.propostaValor()), valsHtml.toString(),
                s.destaqueDark(), s.textoDark(), esc(s.bigIdea()), s.mutedDark(), esc(s.descricaoBigIdea()),
                pilaresHtml.toString(), diffHtml.toString(),
                badgesHtml.toString(), esc(s.personaPerfil()), doresHtml.toString(), desejosHtml.toString(), esc(s.personaCanais())
        )
                + chromeEnd(s, 3);
    }

    // -----------------------------------------------------------------------
    // PAGINA 4 — Arquetipo, Tom de Voz e Microcopy Web
    // -----------------------------------------------------------------------
    private String buildPage04(BrandManualSpec s, String acc) {
        StringBuilder adjsHtml = new StringBuilder();
        for (String a : limit(s.adjetivos(), 5)) {
            adjsHtml.append("<span class=\"badge\">").append(esc(a)).append("</span>");
        }
        StringBuilder voiceHtml = new StringBuilder("<ul class=\"clean\" style=\"font-size:7.8pt;\">");
        for (ItemDesc r : limit(s.regrasVoz(), 4)) {
            voiceHtml.append("<li><strong>").append(esc(r.titulo())).append(":</strong> ").append(esc(r.descricao())).append("</li>");
        }
        voiceHtml.append("</ul>");

        StringBuilder microRows = new StringBuilder();
        int idx = 0;
        for (MicrocopyRow m : limit(s.microcopy(), 6)) {
            String alt = idx++ % 2 == 1 ? " class=\"alt\"" : "";
            microRows.append("""
                    <tr%s>
                        <td style="width:18%%;"><strong>%s</strong></td>
                        <td style="width:41%%;"><span class="badge badge-err">X</span> %s</td>
                        <td style="width:41%%;"><span class="badge badge-ok">OK</span> <strong>%s</strong></td>
                    </tr>
                    """.formatted(alt, esc(m.contexto()), esc(m.evitar()), esc(m.usar())));
        }

        return chromeStart(s, 4, "03 · Identidade Verbal",
                "Arquétipo, Tom de Voz e Microcopy Web",
                "Diretrizes verbais da marca para headlines, CTAs, formulários e mensagens de conformidade.", false)
                + """
                <table class="grid">
                    <tr>
                        <td class="col" style="width:36%%;">
                            <div class="card-dark bar-top-cyan">
                                <div class="eyebrow" style="color:%s;">ARQUÉTIPO COMBINADO</div>
                                <div class="display" style="font-size:13.5pt; font-weight:bold; color:%s; margin-bottom:2mm;">%s</div>
                                <p class="tight" style="font-size:7.8pt; color:%s;">%s</p>
                            </div>
                            <div class="card">
                                <div class="card-title">ADJETIVOS DA PERSONALIDADE</div>
                                <div style="margin-bottom:2mm;">%s</div>
                                <p class="tight" style="font-size:7.9pt; color:%s;"><strong>Tagline oficial:</strong> “%s”</p>
                            </div>
                            <div class="card">
                                <div class="card-title">DIRETRIZES DE TOM DE VOZ</div>
                                %s
                            </div>
                        </td>
                        <td class="col" style="width:64%%;">
                            <div class="card bar-top-prim" style="height:132mm;">
                                <div class="card-title">GUIA PRÁTICO DE MICROCOPY PARA O SITE (EVITAR VS. USAR)</div>
                                <table class="data">
                                    <tr><th>CONTEXTO UI</th><th>EVITAR (GENÉRICO / CLICHÊ)</th><th>USAR (VOZ OFICIAL)</th></tr>
                                    %s
                                </table>
                            </div>
                        </td>
                    </tr>
                </table>
                """.formatted(
                s.destaqueDark(), s.textoDark(), esc(s.arquetipo()), s.mutedDark(), esc(s.arquetipoResumo()),
                adjsHtml.toString(), acc, esc(s.tagline()),
                voiceHtml.toString(),
                microRows.toString()
        )
                + chromeEnd(s, 4);
    }

    // -----------------------------------------------------------------------
    // PAGINA 5 — Conceito do Logotipo e Versoes Obrigatorias
    // -----------------------------------------------------------------------
    private String buildPage05(BrandManualSpec s, String acc) {
        String monoSmallCentered = scaleSvg(artifactsGenerator.generateMonogramSvg(s, true), 34, 34);
        String vertName = String.join(" ", s.wordmarkLinhas()).toUpperCase(Locale.ROOT);
        String monoLight = scaleSvg(artifactsGenerator.generateMonogramSvg(s, false), 50, 50);
        String monoSmall = scaleSvg(artifactsGenerator.generateMonogramSvg(s, true), 26, 26);

        String hDark = scaleSvg(artifactsGenerator.generateHorizontalLogoSvg(s, true, null), 240, 44);
        String hLight = scaleSvg(artifactsGenerator.generateHorizontalLogoSvg(s, false, null), 240, 44);
        String hMonoPos = scaleSvg(artifactsGenerator.generateHorizontalLogoSvg(s, false, s.textoLight()), 200, 36);
        String hMonoNeg = scaleSvg(artifactsGenerator.generateHorizontalLogoSvg(s, true, "#FFFFFF"), 200, 36);

        return chromeStart(s, 5, "04 · Logotipo e Normas",
                "Conceito do Logotipo e Versões Obrigatórias",
                "O monograma e o wordmark oficial garantem presença consistente do favicon 16×16px até banners e impressos.", false)
                + """
                <div class="card bar-top-prim">
                    <div class="card-title">CONCEITO DO SÍMBOLO E WORDMARK</div>
                    <table style="width:100%%; border-collapse:collapse; table-layout:fixed;">
                        <tr>
                            <td style="width:10%%; vertical-align:middle;">%s</td>
                            <td style="width:45%%; vertical-align:top; padding:0 4mm 0 2mm; border-right:0.5pt solid #CBD5E1; font-size:7.8pt;">
                                <strong>Símbolo / Monograma (%s):</strong> %s
                            </td>
                            <td style="width:45%%; vertical-align:top; padding-left:4mm; font-size:7.8pt;">
                                <strong>Wordmark Editorial:</strong> %s
                            </td>
                        </tr>
                    </table>
                </div>
                <table class="grid">
                    <tr>
                        <td class="col" style="width:50%%;">
                            <div class="card-dark bar-top-cyan" style="height:41mm;">
                                <div class="card-title-dark">01 · VERSÃO PRINCIPAL HORIZONTAL (DARK)</div>
                                <div style="margin:3mm 0;">%s</div>
                                <div style="font-size:7.2pt; color:%s;">Uso em tema escuro, capa, header e apresentações digitais.</div>
                            </div>
                        </td>
                        <td class="col" style="width:50%%;">
                            <div class="card bar-top-prim" style="height:41mm;">
                                <div class="card-title">02 · VERSÃO HORIZONTAL POSITIVA (LIGHT)</div>
                                <div style="margin:3mm 0;">%s</div>
                                <div style="font-size:7.2pt; color:%s;">Uso em tema claro, contratos, documentos e impressos.</div>
                            </div>
                        </td>
                    </tr>
                </table>
                <table class="grid">
                    <tr>
                        <td class="col" style="width:33%%;">
                            <div class="card-dark" style="height:43mm; text-align:center;">
                                <div class="card-title-dark" style="text-align:left;">03 · VERSÃO VERTICAL EMPILHADA</div>
                                <table style="margin:1.5mm auto 1.5mm auto; border-collapse:collapse;"><tr><td>%s</td></tr></table>
                                <div class="display" style="font-size:10.5pt; font-weight:bold; letter-spacing:2pt; color:%s;">%s</div>
                                <div style="font-size:6.6pt; font-weight:bold; letter-spacing:1.4pt; color:%s; margin-top:0.6mm;">%s</div>
                            </div>
                        </td>
                        <td class="col" style="width:33%%;">
                            <div class="card" style="height:43mm;">
                                <div class="card-title">04 · REDUZIDA (FAVICON / AVATAR)</div>
                                <div style="padding-top:2mm;">
                                    <span style="display:inline-block; margin-right:3mm; vertical-align:middle;">%s</span>
                                    <span style="display:inline-block; margin-right:3mm; vertical-align:middle;">%s</span>
                                    <span style="display:inline-block; vertical-align:middle;">%s</span>
                                </div>
                                <div style="font-size:7.1pt; color:%s; margin-top:3mm;">Favicon 32px/16px e avatares sociais.</div>
                            </div>
                        </td>
                        <td class="col" style="width:34%%;">
                            <div class="card" style="height:43mm;">
                                <div class="card-title">05 · MONOCROMÁTICA (1 COR POS. / NEG.)</div>
                                <div style="margin-bottom:2mm;">%s</div>
                                <div style="background-color:%s; padding:1.5mm 2mm;">%s</div>
                            </div>
                        </td>
                    </tr>
                </table>
                """.formatted(
                scaleSvg(artifactsGenerator.generateMonogramSvg(s, true), 50, 50), esc(s.monogramaLetras()), esc(s.conceitoSimbolo()), esc(s.conceitoWordmark()),
                hDark, s.mutedDark(),
                hLight, s.mutedLight(),
                monoSmallCentered, s.textoDark(), esc(vertName), s.destaqueDark(), esc(s.wordmarkDescritor()),
                scaleSvg(artifactsGenerator.generateMonogramSvg(s, true), 50, 50), monoLight, monoSmall, s.mutedLight(),
                hMonoPos, s.bgCanvasDark(), hMonoNeg
        )
                + chromeEnd(s, 5);
    }

    // -----------------------------------------------------------------------
    // PAGINA 6 — Malha Construtiva, Area de Respiro e Reducao Minima
    // -----------------------------------------------------------------------
    private String buildPage06(BrandManualSpec s, String acc) {
        StringBuilder gridLines = new StringBuilder();
        for (int i = 0; i <= 8; i++) {
            int pos = i * 20;
            gridLines.append("<line x1=\"").append(pos).append("\" y1=\"0\" x2=\"").append(pos).append("\" y2=\"160\" stroke=\"#94A3B8\" stroke-width=\"0.6\" stroke-opacity=\"0.55\"/>");
            gridLines.append("<line x1=\"0\" y1=\"").append(pos).append("\" x2=\"160\" y2=\"").append(pos).append("\" stroke=\"#94A3B8\" stroke-width=\"0.6\" stroke-opacity=\"0.55\"/>");
        }
        String monoGrid = scaleSvg(artifactsGenerator.generateMonogramSvg(s, true), 160, 160);
        String hRespiro = scaleSvg(artifactsGenerator.generateHorizontalLogoSvg(s, true, null), 205, 38);
        String hScale1 = scaleSvg(artifactsGenerator.generateHorizontalLogoSvg(s, false, null), 144, 27);
        String mScale2 = scaleSvg(artifactsGenerator.generateMonogramSvg(s, true), 26, 26);
        String mScale3 = scaleSvg(artifactsGenerator.generateMonogramSvg(s, true), 15, 15);

        return chromeStart(s, 6, "04 · Normas Técnicas",
                "Malha Construtiva, Área de Respiro e Redução Mínima",
                "Especificações geométricas para preservação da integridade óptica do símbolo e do conjunto completo.", false)
                + """
                <table class="grid">
                    <tr>
                        <td class="col" style="width:46%%;">
                            <div class="card">
                                <div class="card-title">MALHA CONSTRUTIVA MODULAR (8x × 8x)</div>
                                <div style="text-align:center; background-color:%s; padding:3mm; border:0.5pt solid #CBD5E1; margin-bottom:2mm;">
                                    <table style="margin:0 auto; border-collapse:collapse;"><tr><td>
                                    <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 160 160" width="146" height="146">
                                        %s
                                        %s
                                        <line x1="80" y1="0" x2="80" y2="160" stroke="%s" stroke-width="1" stroke-dasharray="4 3"/>
                                    </svg>
                                    </td></tr></table>
                                </div>
                                <p class="tight" style="font-size:7.4pt; color:%s;">
                                    <strong>Unidade base 1x:</strong> 1/8 da largura do módulo. Raio padrão: %dpx.
                                </p>
                            </div>
                            <div class="card card-surface">
                                <div class="card-title">REGRA DE TERCEIROS / CREDENCIAL</div>
                                <p class="tight" style="font-size:7.6pt;">%s</p>
                            </div>
                        </td>
                        <td class="col" style="width:54%%;">
                            <div class="card">
                                <div class="card-title">ÁREA DE NÃO INTERFERÊNCIA (RESPIRO = 1x)</div>
                                <div style="background-color:%s; border:1pt dashed %s; padding:4.5mm 6mm; text-align:center; margin-bottom:2mm;">
                                    %s
                                </div>
                                <p class="tight" style="font-size:7.5pt; color:%s;">Manter margem livre mínima igual a <strong>1x</strong> nos 4 lados antes de textos ou bordas.</p>
                            </div>
                            <div class="card bar-top-prim">
                                <div class="card-title">REDUÇÃO MÍNIMA (IMPRESSO E DIGITAL)</div>
                                <table class="data" style="margin-bottom:2.5mm;">
                                    <tr><th>VERSÃO</th><th>IMPRESSO (mm)</th><th>DIGITAL (px)</th></tr>
                                    <tr><td>Horizontal completa</td><td class="mono">36 mm</td><td class="mono">144 px</td></tr>
                                    <tr class="alt"><td>Vertical empilhada</td><td class="mono">24 mm</td><td class="mono">96 px</td></tr>
                                    <tr><td>Monograma / Favicon</td><td class="mono">8 mm</td><td class="mono">16 × 16 px</td></tr>
                                </table>
                                <div style="border-top:0.5pt solid #CBD5E1; padding-top:2mm;">
                                    <span style="display:inline-block; margin-right:5mm; vertical-align:middle;">%s</span>
                                    <span style="display:inline-block; margin-right:5mm; vertical-align:middle;">%s</span>
                                    <span style="display:inline-block; vertical-align:middle;">%s</span>
                                </div>
                            </div>
                        </td>
                    </tr>
                </table>
                """.formatted(
                s.bgSurfaceLight(), monoGrid, gridLines.toString(), acc,
                s.mutedLight(), s.raioBordaPx(), esc(s.regraTerceirosOuCredencial()),
                s.bgCanvasDark(), s.destaqueDark(), hRespiro, s.mutedLight(),
                hScale1, mScale2, mScale3
        )
                + chromeEnd(s, 6);
    }

    // -----------------------------------------------------------------------
    // PAGINA 7 — Aplicacao sobre Fundos & Galeria de Usos Incorretos
    // -----------------------------------------------------------------------
    private String buildPage07(BrandManualSpec s, String acc) {
        String hDark = scaleSvg(artifactsGenerator.generateHorizontalLogoSvg(s, true, null), 156, 29);
        String hLight = scaleSvg(artifactsGenerator.generateHorizontalLogoSvg(s, false, null), 156, 29);
        String hDistorted = scaleSvg(artifactsGenerator.generateHorizontalLogoSvg(s, false, null), 192, 16);
        String hBadColor = scaleSvg(artifactsGenerator.generateHorizontalLogoSvg(s, true, "#FFD700"), 148, 28);
        String hShadow = scaleSvg(artifactsGenerator.generateHorizontalLogoSvg(s, false, "#94A3B8"), 148, 28);
        String hLowContrast = scaleSvg(artifactsGenerator.generateHorizontalLogoSvg(s, false, "#475569"), 148, 28);

        return chromeStart(s, 7, "04 · Aplicação & Proibições",
                "Aplicação sobre Fundos e Usos Incorretos",
                "Regras de contraste sobre fundos sólidos e imagens com scrim, além das distorções proibidas.", false)
                + """
                <div class="eyebrow" style="margin-bottom:2mm;">APLICAÇÃO PERMITIDA SOBRE FUNDOS SÓLIDOS E SCRIM</div>
                <table class="grid-tight" style="margin-bottom:3.5mm;">
                    <tr>
                        <td class="col"><div class="card-dark" style="padding:3mm; margin:0;">%s<div style="font-size:6.8pt; color:%s; margin-top:2mm;">Canvas Dark (%s)</div></div></td>
                        <td class="col"><div class="card-dark" style="background-color:%s; padding:3mm; margin:0;">%s<div style="font-size:6.8pt; color:%s; margin-top:2mm;">Surface Dark (%s)</div></div></td>
                        <td class="col"><div class="card" style="background-color:%s; padding:3mm; margin:0;">%s<div style="font-size:6.8pt; color:%s; margin-top:2mm;">Canvas Light (%s)</div></div></td>
                        <td class="col"><div class="card-dark" style="background-color:#1E293B; padding:3mm; margin:0;">%s<div style="font-size:6.8pt; color:%s; margin-top:2mm;">Foto c/ Scrim Escuro</div></div></td>
                    </tr>
                </table>
                <div class="eyebrow" style="color:%s; margin-bottom:2mm;">GALERIA DE USOS INCORRETOS (PROIBIÇÕES ABSOLUTAS)</div>
                <table class="grid-tight">
                    <tr>
                        <td class="col">
                            <div class="card" style="border-color:%s; height:36mm;">
                                <span class="badge badge-err">X</span> <strong style="font-size:7.2pt; color:%s;">01 · Não distorcer proporções</strong>
                                <div style="margin-top:5mm;">%s</div>
                            </div>
                        </td>
                        <td class="col">
                            <div class="card" style="border-color:%s; height:36mm;">
                                <span class="badge badge-err">X</span> <strong style="font-size:7.2pt; color:%s;">02 · Não usar cores fora da paleta</strong>
                                <div style="background-color:#0A0A0A; padding:2mm; margin-top:3mm;">%s</div>
                            </div>
                        </td>
                        <td class="col">
                            <div class="card" style="border-color:%s; height:36mm;">
                                <span class="badge badge-err">X</span> <strong style="font-size:7.2pt; color:%s;">03 · Não aplicar sombras ou 3D</strong>
                                <div style="margin-top:4mm;">%s</div>
                            </div>
                        </td>
                    </tr>
                </table>
                <table class="grid-tight">
                    <tr>
                        <td class="col">
                            <div class="card" style="border-color:%s; height:36mm;">
                                <span class="badge badge-err">X</span> <strong style="font-size:7.2pt; color:%s;">04 · Não rotacionar ou inclinar</strong>
                                <div style="margin-top:4mm; transform:rotate(-10deg);">%s</div>
                            </div>
                        </td>
                        <td class="col">
                            <div class="card" style="border-color:%s; height:36mm;">
                                <span class="badge badge-err">X</span> <strong style="font-size:7.2pt; color:%s;">05 · Não invadir área de respiro</strong>
                                <div style="border:0.8pt solid %s; padding:1mm; margin-top:3mm;">%s</div>
                            </div>
                        </td>
                        <td class="col">
                            <div class="card" style="border-color:%s; height:36mm;">
                                <span class="badge badge-err">X</span> <strong style="font-size:7.2pt; color:%s;">06 · Não aplicar sem contraste</strong>
                                <div style="background-color:#64748B; padding:2mm; margin-top:3mm;">%s</div>
                            </div>
                        </td>
                    </tr>
                </table>
                """.formatted(
                hDark, s.destaqueDark(), s.bgCanvasDark(),
                s.bgSurfaceDark(), hDark, s.accentSecundarioDark(), s.bgSurfaceDark(),
                s.bgCanvasLight(), hLight, acc, s.bgCanvasLight(),
                hDark, s.destaqueDark(),
                s.erroLight(),
                s.erroLight(), s.erroLight(), hDistorted,
                s.erroLight(), s.erroLight(), hBadColor,
                s.erroLight(), s.erroLight(), hShadow,
                s.erroLight(), s.erroLight(), hLight,
                s.erroLight(), s.erroLight(), s.erroLight(), hLight,
                s.erroLight(), s.erroLight(), hLowContrast
        )
                + chromeEnd(s, 7);
    }

    // -----------------------------------------------------------------------
    // PAGINA 8 — Sistema Cromatico
    // -----------------------------------------------------------------------
    private String buildPage08(BrandManualSpec s, String acc) {
        return chromeStart(s, 8, "05 · Sistema Cromático",
                "Paleta Oficial (Dark + Light Mode)",
                "Especificação completa em HEX, RGB, CMYK e referência Pantone para cores institucionais, CTAs e superfícies.", false)
                + """
                <div class="eyebrow" style="margin-bottom:1.5mm;">CORES INSTITUCIONAIS E DE AÇÃO (CTA)</div>
                <table class="grid-tight" style="margin-bottom:2mm;">
                    <tr>
                        <td class="col">%s</td>
                        <td class="col">%s</td>
                        <td class="col">%s</td>
                        <td class="col">%s</td>
                    </tr>
                </table>
                <div class="eyebrow" style="margin-bottom:1.5mm;">SUPERFÍCIES E NEUTROS (DARK &amp; LIGHT)</div>
                <table class="grid-tight" style="margin-bottom:2mm;">
                    <tr>
                        <td class="col">%s</td>
                        <td class="col">%s</td>
                        <td class="col">%s</td>
                        <td class="col">%s</td>
                        <td class="col">%s</td>
                        <td class="col">%s</td>
                    </tr>
                </table>
                <div class="eyebrow" style="margin-bottom:1.5mm;">CORES SEMÂNTICAS DE INTERFACE (FEEDBACK UI)</div>
                <table class="grid-tight">
                    <tr>
                        <td class="col">%s</td>
                        <td class="col">%s</td>
                        <td class="col">%s</td>
                        <td class="col">%s</td>
                    </tr>
                </table>
                """.formatted(
                swatchCard("Primária", s.primaria(), s.pantonePrimaria()),
                swatchCard("Secundária", s.secundaria(), s.pantoneSecundaria()),
                swatchCard("CTA Light", s.destaqueLight(), s.pantoneDestaqueLight()),
                swatchCard("CTA Dark", s.destaqueDark(), s.pantoneDestaqueDark()),
                miniSwatch("BG Dark", s.bgCanvasDark()),
                miniSwatch("Surf Dark", s.bgSurfaceDark()),
                miniSwatch("Card Dark", s.bgCardDark()),
                miniSwatch("BG Light", s.bgCanvasLight()),
                miniSwatch("Surf Light", s.bgSurfaceLight()),
                miniSwatch("Ink Light", s.textoLight()),
                semCard("Sucesso", s.sucessoLight(), s.sucessoDark(), "Confirmação / Copiado"),
                semCard("Secundária", s.accentSecundarioLight(), s.accentSecundarioDark(), "Badges e provas"),
                semCard("Erro / Alerta", s.erroLight(), s.erroDark(), "Validação acessível"),
                semCard("Texto Dark", s.textoDark(), s.mutedDark(), "Leitura em modo escuro")
        )
                + chromeEnd(s, 8);
    }

    private String swatchCard(String role, String hex, String pantone) {
        String txtOn = ColorMath.isLight(hex) ? "#0F172A" : "#FFFFFF";
        return """
                <div class="card" style="padding:0; overflow:hidden; margin-bottom:2mm;">
                    <div style="background-color:%s; color:%s; padding:3.5mm 3mm;">
                        <div style="font-size:6.5pt; font-weight:bold; text-transform:uppercase;">%s</div>
                        <div class="mono" style="font-size:10pt; font-weight:bold; margin-top:2mm;">%s</div>
                    </div>
                    <div style="padding:2.5mm 3mm; font-size:6.8pt;">
                        <div class="mono">RGB: %s</div>
                        <div class="mono">CMYK: %s</div>
                        <div style="color:#475569; margin-top:0.5mm;">%s</div>
                    </div>
                </div>
                """.formatted(hex, txtOn, esc(role), hex, ColorMath.formatRgbNumbers(hex), ColorMath.formatCmykNumbers(hex), esc(pantone));
    }

    private String miniSwatch(String role, String hex) {
        String txtOn = ColorMath.isLight(hex) ? "#0F172A" : "#FFFFFF";
        return """
                <div class="card" style="padding:2mm; margin-bottom:2mm;">
                    <div style="background-color:%s; color:%s; padding:2.5mm 2mm; border:0.5pt solid #CBD5E1; margin-bottom:1.5mm;">
                        <div style="font-size:6pt; font-weight:bold;">%s</div>
                        <div class="mono" style="font-size:7.2pt; font-weight:bold;">%s</div>
                    </div>
                    <div class="mono" style="font-size:5.8pt;">RGB %s</div>
                    <div class="mono" style="font-size:5.8pt;">CMYK %s</div>
                </div>
                """.formatted(hex, txtOn, esc(role), hex, ColorMath.formatRgbNumbers(hex), ColorMath.formatCmykNumbers(hex));
    }

    private String semCard(String name, String lHex, String dHex, String desc) {
        return """
                <div class="card" style="padding:2.5mm 3mm; margin-bottom:0;">
                    <div style="margin-bottom:1.5mm;">
                        <span style="display:inline-block; width:5.5mm; height:5.5mm; background-color:%s; border:0.4pt solid #CBD5E1; vertical-align:middle;"></span>
                        <span style="display:inline-block; width:5.5mm; height:5.5mm; background-color:%s; border:0.4pt solid #CBD5E1; vertical-align:middle; margin-right:2mm;"></span>
                        <strong style="font-size:7.5pt; vertical-align:middle;">%s</strong>
                    </div>
                    <div class="mono" style="font-size:6.2pt; color:#475569;">L %s · D %s</div>
                    <div style="font-size:6.8pt; color:#475569; margin-top:0.8mm;">%s</div>
                </div>
                """.formatted(lHex, dHex, esc(name), lHex, dHex, esc(desc));
    }

    // -----------------------------------------------------------------------
    // PAGINA 9 — Proporcao 60/30/10 e Matriz de Contraste WCAG 2.1
    // -----------------------------------------------------------------------
    private String buildPage09(BrandManualSpec s, String acc) {
        String ctaDarkTxt = ColorMath.isLight(s.destaqueDark()) ? s.bgCanvasDark() : "#FFFFFF";
        String ctaLightTxt = ColorMath.isLight(s.destaqueLight()) ? s.textoLight() : "#FFFFFF";
        String secDarkTxt = ColorMath.isLight(s.accentSecundarioDark()) ? "#003731" : "#FFFFFF";
        String secLightTxt = ColorMath.isLight(s.accentSecundarioLight()) ? s.textoLight() : "#FFFFFF";

        String[][] pairs = {
                {"Dark", "Texto Dark " + s.textoDark() + " / Canvas " + s.bgCanvasDark(), "Títulos e texto principal Dark", s.textoDark(), s.bgCanvasDark()},
                {"Dark", "Muted Dark " + s.mutedDark() + " / Canvas " + s.bgCanvasDark(), "Metadados e labels Dark", s.mutedDark(), s.bgCanvasDark()},
                {"Dark", "On-CTA " + ctaDarkTxt + " / CTA " + s.destaqueDark(), "Texto sobre botão CTA Dark", ctaDarkTxt, s.destaqueDark()},
                {"Dark", "CTA " + s.destaqueDark() + " / Canvas " + s.bgCanvasDark(), "Links e ícones ativos Dark", s.destaqueDark(), s.bgCanvasDark()},
                {"Dark", "On-Sec " + secDarkTxt + " / Sec " + s.accentSecundarioDark(), "Selos e badges Dark", secDarkTxt, s.accentSecundarioDark()},
                {"Light", "Texto Light " + s.textoLight() + " / Canvas " + s.bgCanvasLight(), "Títulos e parágrafos Light", s.textoLight(), s.bgCanvasLight()},
                {"Light", "Primária " + s.primaria() + " / Canvas " + s.bgCanvasLight(), "Cabeçalhos e marca Light", s.primaria(), s.bgCanvasLight()},
                {"Light", "On-CTA " + ctaLightTxt + " / CTA " + s.destaqueLight(), "Texto sobre botão CTA Light", ctaLightTxt, s.destaqueLight()},
                {"Light", "On-Sec " + secLightTxt + " / Sec " + s.accentSecundarioLight(), "Badges e feedback Light", secLightTxt, s.accentSecundarioLight()},
        };

        StringBuilder rows = new StringBuilder();
        for (int i = 0; i < pairs.length; i++) {
            double ratio = ColorMath.contrastRatio(pairs[i][3], pairs[i][4]);
            String lvl = ColorMath.wcagBadge(ratio);
            String badgeCls = ratio >= 4.5 ? "badge badge-ok" : "badge badge-err";
            String alt = i % 2 == 1 ? " class=\"alt\"" : "";
            rows.append("""
                    <tr%s>
                        <td><strong>%s</strong></td>
                        <td class="mono" style="font-size:6.8pt;">%s</td>
                        <td>%s</td>
                        <td class="mono" style="font-weight:bold;">%s</td>
                        <td><span class="%s">%s</span></td>
                        <td><span style="display:inline-block; background-color:%s; color:%s; padding:0.7mm 3mm; border:0.4pt solid #CBD5E1; font-weight:bold; font-size:7pt;">Aa Bb</span></td>
                    </tr>
                    """.formatted(alt, pairs[i][0], esc(pairs[i][1]), esc(pairs[i][2]),
                    ColorMath.formatRatioPt(ratio), badgeCls, lvl, pairs[i][4], pairs[i][3]));
        }

        return chromeStart(s, 9, "05 · Acessibilidade WCAG",
                "Proporção de Uso e Matriz de Contraste",
                "Equilíbrio cromático 60-30-10 nos modos Claro e Escuro com validação matemática WCAG 2.1.", false)
                + """
                <div class="card">
                    <div class="card-title">PROPORÇÃO DE APLICAÇÃO (REGRA 60%% / 30%% / 10%%)</div>
                    <table style="width:100%%; border-collapse:separate; border-spacing:0 2mm;">
                        <tr>
                            <td style="width:16%%; font-weight:bold; font-size:7.4pt;">DARK MODE</td>
                            <td style="width:50%%; background-color:%s; color:%s; padding:2mm 3mm; font-size:7pt;">60%% Canvas &amp; Superfícies (%s)</td>
                            <td style="width:24%%; background-color:%s; color:%s; padding:2mm 3mm; font-size:7pt;">30%% Cards &amp; Texto</td>
                            <td style="width:10%%; background-color:%s; color:%s; padding:2mm; font-size:7pt; font-weight:bold; text-align:center;">10%% CTA</td>
                        </tr>
                        <tr>
                            <td style="width:16%%; font-weight:bold; font-size:7.4pt; color:%s;">LIGHT MODE</td>
                            <td style="width:50%%; background-color:%s; color:%s; border:0.5pt solid #CBD5E1; padding:2mm 3mm; font-size:7pt;">60%% Canvas &amp; Respiro (%s)</td>
                            <td style="width:24%%; background-color:%s; color:#FFFFFF; padding:2mm 3mm; font-size:7pt;">30%% Marca &amp; Texto</td>
                            <td style="width:10%%; background-color:%s; color:%s; padding:2mm; font-size:7pt; font-weight:bold; text-align:center;">10%% CTA</td>
                        </tr>
                    </table>
                </div>
                <div class="card bar-top-prim">
                    <div class="card-title">MATRIZ DE CONTRASTE E ACESSIBILIDADE WEB (WCAG 2.1)</div>
                    <table class="data">
                        <tr><th>MODO</th><th>PAR (FRENTE / FUNDO)</th><th>APLICAÇÃO</th><th>RAZÃO</th><th>WCAG</th><th>AMOSTRA</th></tr>
                        %s
                    </table>
                </div>
                """.formatted(
                s.bgCanvasDark(), s.textoDark(), s.bgCanvasDark(), s.bgCardDark(), s.textoDark(), s.destaqueDark(), ctaDarkTxt,
                acc, s.bgCanvasLight(), s.textoLight(), s.bgCanvasLight(), s.primaria(), s.destaqueLight(), ctaLightTxt,
                rows.toString()
        )
                + chromeEnd(s, 9);
    }

    // -----------------------------------------------------------------------
    // PAGINA 10 — Sistema Tipografico e Escala Web
    // -----------------------------------------------------------------------
    private String buildPage10(BrandManualSpec s, String acc) {
        StringBuilder scaleRows = new StringBuilder();
        int i = 0;
        for (ScaleRow row : limit(s.escalaTipografica(), 9)) {
            String alt = i % 2 == 1 ? " class=\"alt\"" : "";
            boolean isDisp = i < 4;
            String exStyle = isDisp ? "font-weight:bold; font-size:8.8pt;" : "font-size:7.6pt;";
            scaleRows.append("""
                    <tr%s>
                        <td><strong>%s</strong></td>
                        <td>%s</td>
                        <td class="mono" style="color:%s; font-weight:bold;">%s</td>
                        <td class="mono">%s</td>
                        <td style="%s">%s</td>
                    </tr>
                    """.formatted(alt, esc(row.nivel()), esc(row.familiaPeso()), acc, esc(row.tamanho()),
                    esc(row.lineTrack()), exStyle, esc(row.exemplo())));
            i++;
        }

        return chromeStart(s, 10, "06 · Sistema Tipográfico",
                "Tipografia Editorial e Escala Web",
                "Combinação de família Display (" + s.fonteDisplay() + ") e Interface (" + s.fonteCorpo() + ") com hierarquia web clara.", false)
                + """
                <table class="grid">
                    <tr>
                        <td class="col" style="width:38%%;">
                            <div class="card bar-top-prim">
                                <div class="card-title">DISPLAY / TÍTULOS: %s</div>
                                <div class="display" style="font-size:21pt; font-weight:bold; color:%s; margin-bottom:1.5mm;">Aa Bb Cc</div>
                                <div style="font-size:7.3pt; color:%s; margin-bottom:1.5mm;">Pesos: %s</div>
                                <p class="tight" style="font-size:7.6pt;">%s</p>
                            </div>
                            <div class="card bar-top-sec">
                                <div class="card-title">CORPO / UI / DADOS: %s</div>
                                <div style="font-size:18pt; font-weight:bold; color:%s; margin-bottom:1.5mm;">Aa Bb 012345</div>
                                <div style="font-size:7.3pt; color:%s; margin-bottom:1.5mm;">Pesos: %s</div>
                                <p class="tight" style="font-size:7.6pt;">%s</p>
                            </div>
                            <div class="card card-surface">
                                <div class="card-title">LICENCIAMENTO E CARREGAMENTO WEB</div>
                                <p class="tight" style="font-size:7.4pt;">%s</p>
                            </div>
                        </td>
                        <td class="col" style="width:62%%;">
                            <div class="card" style="height:132mm;">
                                <div class="card-title">ESCALA TIPOGRÁFICA WEB (DESKTOP / MOBILE)</div>
                                <table class="data">
                                    <tr><th>NÍVEL</th><th>FAMÍLIA &amp; PESO</th><th>TAMANHO</th><th>LINE / TRACK</th><th>EXEMPLO</th></tr>
                                    %s
                                </table>
                            </div>
                        </td>
                    </tr>
                </table>
                """.formatted(
                esc(s.fonteDisplay().toUpperCase(Locale.ROOT)), s.primaria(), acc, esc(s.fonteDisplayPesos()), esc(s.fonteDisplayDesc()),
                esc(s.fonteCorpo().toUpperCase(Locale.ROOT)), s.textoLight(), s.accentSecundarioLight(), esc(s.fonteCorpoPesos()), esc(s.fonteCorpoDesc()),
                esc(s.licencaCarregamento()),
                scaleRows.toString()
        )
                + chromeEnd(s, 10);
    }

    // -----------------------------------------------------------------------
    // PAGINA 11 — Grafismos, Iconografia e Direcao Visual
    // -----------------------------------------------------------------------
    private String buildPage11(BrandManualSpec s, String acc) {
        StringBuilder iconsHtml = new StringBuilder();
        List<String> labels = limit(s.iconesLabels(), 6);
        for (int i = 0; i < labels.size(); i++) {
            String strokeCol = (i % 2 == 0) ? s.destaqueDark() : s.accentSecundarioDark();
            iconsHtml.append("""
                    <div style="display:inline-block; width:31%%; text-align:center; margin-bottom:2.5mm;">
                        <div style="display:inline-block; width:10mm; height:10mm; background-color:%s; border:0.6pt solid %s; border-radius:%dpx; padding-top:2mm;">
                            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" width="16" height="16">
                                <rect x="4" y="4" width="16" height="16" fill="none" stroke="%s" stroke-width="1.8"/>
                                <line x1="8" y1="12" x2="16" y2="12" stroke="%s" stroke-width="1.8"/>
                            </svg>
                        </div>
                        <div style="font-size:6.6pt; color:%s; margin-top:0.8mm;">%s</div>
                    </div>
                    """.formatted(s.bgCanvasDark(), strokeCol, s.raioBordaPx(), strokeCol, strokeCol, s.mutedLight(), esc(labels.get(i))));
        }

        StringBuilder imgSpecs = new StringBuilder();
        for (ItemDesc sp : limit(s.direcaoImagemSpecs(), 4)) {
            imgSpecs.append("<div class=\"eyebrow\">").append(esc(sp.titulo())).append("</div>")
                    .append("<p class=\"tight\" style=\"font-size:7.4pt;\">").append(esc(sp.descricao())).append("</p>");
        }

        StringBuilder dos = new StringBuilder("<ul class=\"clean\" style=\"font-size:7.4pt;\">");
        for (String d : limit(s.sempreBuscar(), 4)) {
            dos.append("<li>").append(esc(d)).append("</li>");
        }
        dos.append("</ul>");

        StringBuilder donts = new StringBuilder("<ul class=\"clean\" style=\"font-size:7.4pt;\">");
        for (String d : limit(s.evitarCompletamente(), 4)) {
            donts.append("<li>").append(esc(d)).append("</li>");
        }
        donts.append("</ul>");

        return chromeStart(s, 11, "07 · Grafismos e Imagem",
                "Elementos Secundários, Iconografia e Direção Visual",
                "Vocabulário visual de apoio baseado em filetes estruturais, ícones lineares consistentes e tratamento editorial de imagens.", false)
                + """
                <table class="grid">
                    <tr>
                        <td class="col" style="width:34%%;">
                            <div class="card">
                                <div class="card-title">GRAFISMOS E RAIOS DE BORDA</div>
                                <p class="tight" style="font-size:7.5pt;">%s</p>
                                <div style="border-top:2.2pt solid %s; background-color:%s; color:%s; padding:2.5mm; font-size:7pt; margin:2.5mm 0;">
                                    Filete de acento superior + superfície
                                </div>
                                <div class="eyebrow" style="margin-top:2mm;">RAIO PADRÃO</div>
                                <span class="badge">radius: %dpx</span>
                            </div>
                            <div class="card">
                                <div class="card-title">ICONOGRAFIA LINEAR</div>
                                <p class="tight" style="font-size:7.3pt;">%s</p>
                                %s
                            </div>
                        </td>
                        <td class="col" style="width:66%%;">
                            <div class="card bar-top-prim" style="height:132mm;">
                                <div class="card-title">DIREÇÃO FOTOGRÁFICA E VISUAL</div>
                                <table style="width:100%%; border-collapse:collapse; table-layout:fixed; margin-bottom:3mm;">
                                    <tr>
                                        <td style="width:42%%; vertical-align:top; padding-right:4mm;">
                                            <div style="background-color:%s; border:0.6pt solid #263449; padding:5mm; text-align:center;">
                                                <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 180 110" width="160" height="96">
                                                    <rect x="2" y="2" width="176" height="106" fill="%s" stroke="%s" stroke-width="1"/>
                                                    <rect x="12" y="14" width="76" height="82" fill="%s" stroke="#334155" stroke-width="0.8"/>
                                                    <circle cx="132" cy="42" r="16" fill="%s" fill-opacity="0.7"/>
                                                    <rect x="108" y="64" width="48" height="32" fill="%s" fill-opacity="0.7"/>
                                                </svg>
                                                <div style="font-size:6.4pt; color:%s; margin-top:1.5mm;">Composição limpa · Scrim protetor · Paleta fiel</div>
                                            </div>
                                        </td>
                                        <td style="width:58%%; vertical-align:top;">%s</td>
                                    </tr>
                                </table>
                                <table class="grid-tight">
                                    <tr>
                                        <td class="col" style="width:50%%;">
                                            <div class="card" style="background-color:#F0FDF4; border-color:%s; height:47mm;">
                                                <div class="eyebrow" style="color:%s;">OK · SEMPRE BUSCAR</div>
                                                %s
                                            </div>
                                        </td>
                                        <td class="col" style="width:50%%;">
                                            <div class="card" style="background-color:#FEF2F2; border-color:%s; height:47mm;">
                                                <div class="eyebrow" style="color:%s;">X · EVITAR COMPLETAMENTE</div>
                                                %s
                                            </div>
                                        </td>
                                    </tr>
                                </table>
                            </div>
                        </td>
                    </tr>
                </table>
                """.formatted(
                esc(s.grafismosDescricao()), s.destaqueDark(), s.bgCanvasDark(), s.textoDark(), s.raioBordaPx(),
                esc(s.iconografiaDescricao()), iconsHtml.toString(),
                s.bgCanvasDark(), s.bgSurfaceDark(), s.destaqueDark(), s.bgCardDark(), s.destaqueDark(), s.accentSecundarioDark(), s.mutedDark(),
                imgSpecs.toString(),
                s.accentSecundarioLight(), s.accentSecundarioLight(), dos.toString(),
                s.erroLight(), s.erroLight(), donts.toString()
        )
                + chromeEnd(s, 11);
    }

    // -----------------------------------------------------------------------
    // PAGINA 12 — Above the Fold (Dark & Light)
    // -----------------------------------------------------------------------
    private String buildPage12(BrandManualSpec s, String acc) {
        StringBuilder anatomia = new StringBuilder();
        for (ItemDesc a : limit(s.anatomiaHero(), 4)) {
            anatomia.append("<p class=\"tight\" style=\"font-size:7.5pt;\"><strong style=\"color:").append(acc).append(";\">")
                    .append(esc(a.titulo())).append(":</strong> ").append(esc(a.descricao())).append("</p>");
        }
        StringBuilder rotas = new StringBuilder("<table class=\"data\">");
        for (RotaItem r : limit(s.rotasSite(), 5)) {
            rotas.append("<tr><td class=\"mono\" style=\"width:30%; font-weight:bold;\">").append(esc(r.rota()))
                    .append("</td><td>").append(esc(r.descricao())).append("</td></tr>");
        }
        rotas.append("</table>");

        return chromeStart(s, 12, "08 · Diretrizes Web (Above the Fold)",
                "Anatomia da Dobra Inicial — Dark & Light Mode",
                "Estrutura de conversão imediata: o visitante entende o valor em 3 segundos e encontra os CTAs principais.", false)
                + """
                <table class="grid">
                    <tr>
                        <td class="col" style="width:50%%;">%s</td>
                        <td class="col" style="width:50%%;">%s</td>
                    </tr>
                </table>
                <table class="grid" style="margin-top:1mm;">
                    <tr>
                        <td class="col" style="width:55%%;">
                            <div class="card bar-top-prim" style="height:49mm;">
                                <div class="card-title">ANATOMIA OBRIGATÓRIA DO ABOVE THE FOLD</div>
                                %s
                            </div>
                        </td>
                        <td class="col" style="width:45%%;">
                            <div class="card bar-top-sec" style="height:49mm;">
                                <div class="card-title">ARQUITETURA DE PÁGINAS / ROTAS</div>
                                %s
                            </div>
                        </td>
                    </tr>
                </table>
                """.formatted(
                heroMockup(s, true),
                heroMockup(s, false),
                anatomia.toString(),
                rotas.toString()
        )
                + chromeEnd(s, 12);
    }

    private String heroMockup(BrandManualSpec s, boolean dark) {
        String bg = dark ? s.bgCanvasDark() : s.bgCanvasLight();
        String surf = dark ? s.bgSurfaceDark() : s.bgSurfaceLight();
        String fg = dark ? s.textoDark() : s.textoLight();
        String muted = dark ? s.mutedDark() : s.mutedLight();
        String btnBg = dark ? s.destaqueDark() : s.destaqueLight();
        String btnTxt = ColorMath.isLight(btnBg) ? s.bgCanvasDark() : "#FFFFFF";
        String sec = dark ? s.accentSecundarioDark() : s.accentSecundarioLight();
        String logo = scaleSvg(artifactsGenerator.generateHorizontalLogoSvg(s, dark, null), 108, 20);

        StringBuilder nav = new StringBuilder();
        for (String link : limit(s.navLinks(), 4)) {
            nav.append("<span style=\"margin-left:3mm; font-size:6.2pt; color:").append(muted).append(";\">").append(esc(link)).append("</span>");
        }
        StringBuilder proofs = new StringBuilder();
        for (String p : limit(s.provasHero(), 4)) {
            proofs.append("<span style=\"margin-right:3.5mm; font-size:5.8pt; color:").append(muted).append(";\"><span style=\"color:")
                    .append(sec).append(";\">■</span> ").append(esc(p)).append("</span>");
        }

        return """
                <div style="border:0.7pt solid #334155; background-color:%s; color:%s; border-radius:%dpx; overflow:hidden; height:74mm;">
                    <div style="background-color:%s; padding:1.3mm 3mm; border-bottom:0.5pt solid #334155; font-size:6pt; color:%s;" class="mono">%s</div>
                    <div style="padding:2mm 4mm; border-bottom:0.5pt solid #334155;">
                        <table style="width:100%%; border-collapse:collapse;"><tr>
                            <td>%s</td>
                            <td style="text-align:right; vertical-align:middle;">%s</td>
                        </tr></table>
                    </div>
                    <div style="padding:4.5mm 6mm; text-align:center;">
                        <div class="display" style="font-size:11.5pt; font-weight:bold; line-height:1.15; margin-bottom:2mm;">%s</div>
                        <div style="font-size:6.8pt; color:%s; margin-bottom:4mm;">%s</div>
                        <div>
                            <span class="btn-sim" style="background-color:%s; color:%s;">%s</span>
                            <span class="btn-sim" style="background-color:%s; color:%s; border:0.6pt solid #64748B;">%s</span>
                        </div>
                        <div style="border-top:0.5pt solid #334155; margin-top:4mm; padding-top:2mm;">%s</div>
                    </div>
                </div>
                """.formatted(
                bg, fg, s.raioBordaPx(),
                surf, muted, esc(s.dominio()),
                logo, nav.toString(),
                esc(s.heroH1()),
                muted, esc(s.heroSubtitulo()),
                btnBg, btnTxt, esc(s.ctaPrimario()),
                surf, fg, esc(s.ctaSecundario()),
                proofs.toString()
        );
    }

    // -----------------------------------------------------------------------
    // PAGINA 13 — Escaneabilidade, Grid 4px/8px e Estados de UI
    // -----------------------------------------------------------------------
    private String buildPage13(BrandManualSpec s, String acc) {
        StringBuilder scanHtml = new StringBuilder("<ul class=\"clean\" style=\"font-size:7.6pt;\">");
        for (ItemDesc r : limit(s.regrasEscaneabilidade(), 4)) {
            scanHtml.append("<li><strong>").append(esc(r.titulo())).append(":</strong> ").append(esc(r.descricao())).append("</li>");
        }
        scanHtml.append("</ul>");

        String ctaDarkTxt = ColorMath.isLight(s.destaqueDark()) ? s.bgCanvasDark() : "#FFFFFF";
        String ctaLightTxt = ColorMath.isLight(s.destaqueLight()) ? s.textoLight() : "#FFFFFF";

        return chromeStart(s, 13, "08 · UX & Estados de Interface",
                "Escaneabilidade, Grid 4px/8px e Estados de UI",
                "Diretrizes ergonômicas de leitura e especificação de botões e inputs nos modos Escuro e Claro.", false)
                + """
                <table class="grid">
                    <tr>
                        <td class="col" style="width:33%%;">
                            <div class="card">
                                <div class="card-title">REGRAS DE ESCANEABILIDADE</div>
                                %s
                            </div>
                            <div class="card">
                                <div class="card-title">ESPAÇAMENTO (BASE 4px / 8px)</div>
                                <table class="data">
                                    <tr><td class="mono">4px</td><td>Gap ícone–rótulo</td></tr>
                                    <tr class="alt"><td class="mono">8px</td><td>Micro-espaçamento</td></tr>
                                    <tr><td class="mono">16px</td><td>Gap padrão em cards</td></tr>
                                    <tr class="alt"><td class="mono">24px</td><td>Padding interno card</td></tr>
                                    <tr><td class="mono">48px</td><td>Separação entre blocos</td></tr>
                                    <tr class="alt"><td class="mono">96px</td><td>Respiro entre seções</td></tr>
                                </table>
                            </div>
                        </td>
                        <td class="col" style="width:67%%;">
                            <div class="card-dark bar-top-cyan" style="height:63mm;">
                                <div class="card-title-dark">ESTADOS DE INTERAÇÃO — DARK MODE</div>
                                <div class="eyebrow" style="color:%s; margin-bottom:2mm;">BOTÕES (%dpx RADIUS)</div>
                                <div style="margin-bottom:4.5mm;">
                                    <span class="btn-sim" style="background-color:%s; color:%s;">Default</span>
                                    <span class="btn-sim" style="background-color:%s; color:%s; border:1.4pt solid #FFFFFF;">Focus-visible</span>
                                    <span class="btn-sim" style="background-color:%s; color:%s; border:0.8pt solid %s;">Outline</span>
                                    <span class="btn-sim" style="background-color:%s; color:#64748B; border:0.6pt solid #334155;">Disabled</span>
                                </div>
                                <div class="eyebrow" style="color:%s; margin-bottom:2mm;">INPUTS DE FORMULÁRIO</div>
                                <table class="grid-tight"><tr>
                                    <td class="col"><div class="input-sim" style="background-color:%s; color:%s; border-color:#334155;">Seu e-mail</div></td>
                                    <td class="col"><div class="input-sim" style="background-color:%s; color:%s; border-color:%s;">Focus (%s)</div></td>
                                    <td class="col"><div class="input-sim" style="background-color:%s; color:%s; border-color:%s;">Erro (WCAG)</div></td>
                                    <td class="col"><div class="input-sim" style="background-color:%s; color:%s; border-color:%s;">Sucesso</div></td>
                                </tr></table>
                            </div>
                            <div class="card bar-top-prim" style="height:63mm;">
                                <div class="card-title">ESTADOS DE INTERAÇÃO — LIGHT MODE</div>
                                <div class="eyebrow" style="margin-bottom:2mm;">BOTÕES (%dpx RADIUS)</div>
                                <div style="margin-bottom:4.5mm;">
                                    <span class="btn-sim" style="background-color:%s; color:%s;">Default</span>
                                    <span class="btn-sim" style="background-color:%s; color:%s; border:1.4pt solid %s;">Focus-visible</span>
                                    <span class="btn-sim" style="background-color:#FFFFFF; color:%s; border:0.8pt solid %s;">Secundário</span>
                                    <span class="btn-sim" style="background-color:%s; color:%s; border:0.6pt solid #CBD5E1;">Disabled</span>
                                </div>
                                <div class="eyebrow" style="margin-bottom:2mm;">INPUTS DE FORMULÁRIO</div>
                                <table class="grid-tight"><tr>
                                    <td class="col"><div class="input-sim" style="color:%s;">Seu e-mail</div></td>
                                    <td class="col"><div class="input-sim" style="border-color:%s;">Focus (%s)</div></td>
                                    <td class="col"><div class="input-sim" style="color:%s; border-color:%s;">Erro (WCAG)</div></td>
                                    <td class="col"><div class="input-sim" style="color:%s; border-color:%s;">Sucesso</div></td>
                                </tr></table>
                            </div>
                        </td>
                    </tr>
                </table>
                """.formatted(
                scanHtml.toString(),
                s.mutedDark(), s.raioBordaPx(),
                s.destaqueDark(), ctaDarkTxt, s.destaqueDark(), ctaDarkTxt, s.bgSurfaceDark(), s.destaqueDark(), s.destaqueDark(), s.bgSurfaceDark(),
                s.mutedDark(),
                s.bgSurfaceDark(), s.mutedDark(),
                s.bgSurfaceDark(), s.textoDark(), s.destaqueDark(), s.destaqueDark(),
                s.bgSurfaceDark(), s.erroDark(), s.erroDark(),
                s.bgSurfaceDark(), s.sucessoDark(), s.sucessoDark(),
                s.raioBordaPx(),
                s.destaqueLight(), ctaLightTxt, s.destaqueLight(), ctaLightTxt, s.textoLight(), s.textoLight(), s.primaria(), s.bgSurfaceLight(), s.mutedLight(),
                s.mutedLight(),
                s.destaqueLight(), s.destaqueLight(),
                s.erroLight(), s.erroLight(),
                s.sucessoLight(), s.sucessoLight()
        )
                + chromeEnd(s, 13);
    }

    // -----------------------------------------------------------------------
    // PAGINA 14 — Design Tokens CSS (:root / .dark / light-dark)
    // -----------------------------------------------------------------------
    private String buildPage14(BrandManualSpec s, String acc) {
        String rootBlock = """
                :root {
                  color-scheme: %s;
                  --brand-primary: %s;
                  --brand-secondary: %s;
                  --brand-accent-light: %s;
                  --brand-accent-dark: %s;
                  --bg-canvas-light: %s;
                  --bg-surface-light: %s;
                  --text-primary-light: %s;
                  --bg-canvas-dark: %s;
                  --bg-surface-dark: %s;
                  --text-primary-dark: %s;
                  --font-display: '%s', sans-serif;
                  --font-body: '%s', sans-serif;
                  --radius-sm: %dpx; --radius-md: %dpx;
                }""".formatted(
                s.modoPadrao(), s.primaria(), s.secundaria(), s.destaqueLight(), s.destaqueDark(),
                s.bgCanvasLight(), s.bgSurfaceLight(), s.textoLight(),
                s.bgCanvasDark(), s.bgSurfaceDark(), s.textoDark(),
                s.fonteDisplay(), s.fonteCorpo(), s.raioBordaPx(), s.raioBordaPx()
        );

        String darkBlock = """
                .dark, [data-theme="dark"] {
                  color-scheme: dark;
                  --bg-canvas: var(--bg-canvas-dark);
                  --bg-surface: var(--bg-surface-dark);
                  --ink-primary: var(--text-primary-dark);
                  --accent-primary: var(--brand-accent-dark);
                  --status-success: %s;
                  --status-error: %s;
                }
                @supports (color: light-dark(white, black)) {
                  :root {
                    --bg-canvas: light-dark(var(--bg-canvas-light), var(--bg-canvas-dark));
                    --accent-primary: light-dark(var(--brand-accent-light), var(--brand-accent-dark));
                  }
                }""".formatted(s.sucessoDark(), s.erroDark());

        String twBlock = """
                @theme inline {
                  --color-canvas: var(--bg-canvas);
                  --color-surface: var(--bg-surface);
                  --color-accent: var(--accent-primary);
                  --font-display: var(--font-display);
                  --font-sans: var(--font-body);
                }""";

        return chromeStart(s, 14, "08 · Design Tokens (Dev)",
                "Design Tokens em CSS (:root / .dark / light-dark())",
                "Código pronto para produção gerado em conjunto como artefato CSS compatível com React, Angular, Bootstrap e Tailwind.", false)
                + """
                <table class="grid">
                    <tr>
                        <td class="col" style="width:50%%;">
                            <div class="code-box" style="height:128mm;">/* design-tokens.css — :root &amp; Tipografia */

%s</div>
                        </td>
                        <td class="col" style="width:50%%;">
                            <div class="code-box" style="height:74mm; margin-bottom:3.5mm;">/* Tema Escuro &amp; Resolucao Dinamica */

%s</div>
                            <div class="card bar-top-prim" style="height:50mm;">
                                <div class="card-title">INTEGRAÇÃO COM FRAMEWORKS</div>
                                <div class="code-box" style="background-color:%s; color:%s; border:0.6pt solid #CBD5E1; border-top:none; padding:2.5mm;">%s</div>
                                <p class="tight" style="font-size:7.3pt; color:%s; margin-top:2.5mm;">%s</p>
                            </div>
                        </td>
                    </tr>
                </table>
                """.formatted(esc(rootBlock), esc(darkBlock), s.bgSurfaceLight(), s.textoLight(), esc(twBlock), s.mutedLight(), esc(s.frameworkIntegracao()))
                + chromeEnd(s, 14);
    }

    // -----------------------------------------------------------------------
    // PAGINA 15 — Aplicacoes Praticas (OG, E-mail e Instagram)
    // -----------------------------------------------------------------------
    private String buildPage15(BrandManualSpec s, String acc) {
        String mono = scaleSvg(artifactsGenerator.generateMonogramSvg(s, true), 38, 38);
        String monoSm = scaleSvg(artifactsGenerator.generateMonogramSvg(s, true), 22, 22);
        String ctaDarkTxt = ColorMath.isLight(s.destaqueDark()) ? s.bgCanvasDark() : "#FFFFFF";
        String ctaLightTxt = ColorMath.isLight(s.destaqueLight()) ? s.textoLight() : "#FFFFFF";

        StringBuilder socialRules = new StringBuilder("<ul class=\"clean\" style=\"font-size:7.1pt;\">");
        for (String r : limit(s.regrasSociais(), 5)) {
            socialRules.append("<li>").append(esc(r)).append("</li>");
        }
        socialRules.append("</ul>");

        return chromeStart(s, 15, "09 · Aplicações Práticas",
                "OpenGraph, LinkedIn, Instagram e Assinatura de E-mail",
                "Especificações prontas para os canais digitais e comunicação direta da marca.", false)
                + """
                <table class="grid">
                    <tr>
                        <td class="col" style="width:48%%;">
                            <div class="card">
                                <div class="card-title">01 · OPENGRAPH (1200×630) &amp; LINKEDIN</div>
                                <div style="background-color:%s; border-top:2pt solid %s; padding:4mm; color:%s;">
                                    <table style="width:100%%; border-collapse:collapse;"><tr>
                                        <td style="width:20%%; vertical-align:middle;">%s</td>
                                        <td style="width:80%%; text-align:right; vertical-align:middle;">
                                            <div class="display" style="font-size:8.6pt; font-weight:bold;">%s</div>
                                            <div style="font-size:6.8pt; color:%s; margin-top:1mm;">%s</div>
                                            <div class="mono" style="font-size:6.5pt; color:%s; margin-top:1.5mm;">%s</div>
                                        </td>
                                    </tr></table>
                                </div>
                            </div>
                            <div class="card">
                                <div class="card-title">02 · ASSINATURA DE E-MAIL HTML (520px)</div>
                                <div style="background-color:%s; color:%s; border-top:2pt solid %s; padding:3.5mm;">
                                    <table style="width:100%%; border-collapse:collapse;"><tr>
                                        <td style="width:18%%; vertical-align:top;">%s</td>
                                        <td style="width:82%%; vertical-align:top; padding-left:3mm; border-left:0.6pt solid #334155;">
                                            <div class="display" style="font-size:10.5pt; font-weight:bold;">%s</div>
                                            <div style="font-size:7pt; color:%s; margin-bottom:1.5mm;">%s</div>
                                            <div style="font-size:6.9pt; color:%s;">%s  ·  %s</div>
                                            <div class="mono" style="font-size:6.4pt; color:%s; margin-bottom:2mm;">%s  ·  %s</div>
                                            <span class="btn-sim" style="background-color:%s; color:%s; font-size:6.4pt;">%s</span>
                                        </td>
                                    </tr></table>
                                    <div style="border-top:0.4pt solid #334155; margin-top:2.5mm; padding-top:1.5mm; font-size:6.2pt; color:%s;">%s</div>
                                </div>
                            </div>
                        </td>
                        <td class="col" style="width:52%%;">
                            <div class="card bar-top-prim" style="height:132mm;">
                                <div class="card-title">03 · INSTAGRAM %s (1080×1350 · 4:5)</div>
                                <table class="grid-tight" style="margin-bottom:2mm;">
                                    <tr>
                                        <td class="col" style="width:50%%;">
                                            <div style="background-color:%s; color:%s; border-top:2pt solid %s; padding:3.5mm; height:52mm;">
                                                <div style="font-size:6pt; font-weight:bold; color:%s; letter-spacing:0.6pt;">%s</div>
                                                <div class="display" style="font-size:10pt; font-weight:bold; margin:2.5mm 0 2mm 0; line-height:1.2;">%s</div>
                                                <div style="font-size:6.8pt; color:%s; margin-bottom:6mm;">%s</div>
                                                <div>%s <span style="font-size:6.4pt; color:%s; float:right;">Deslize</span></div>
                                            </div>
                                        </td>
                                        <td class="col" style="width:50%%;">
                                            <div style="background-color:%s; border:0.6pt solid #CBD5E1; border-top:2pt solid %s; padding:3.5mm; height:52mm;">
                                                <div style="font-size:6pt; font-weight:bold; color:%s;">01 / VISÃO ESTRUTURAL</div>
                                                <div class="display" style="font-size:9.6pt; font-weight:bold; margin:2mm 0;">%s</div>
                                                <div style="font-size:6.8pt; color:%s; margin-bottom:4mm;">%s</div>
                                                <div style="margin-top:4mm;">
                                                    <span style="display:inline-block; width:7mm; height:8mm; background-color:%s; margin-right:2mm;"></span>
                                                    <span style="display:inline-block; width:7mm; height:12mm; background-color:%s; margin-right:2mm;"></span>
                                                    <span style="display:inline-block; width:7mm; height:10mm; background-color:%s;"></span>
                                                </div>
                                            </div>
                                        </td>
                                    </tr>
                                </table>
                                <table class="grid-tight">
                                    <tr>
                                        <td class="col" style="width:50%%;">
                                            <div style="background-color:%s; color:%s; border-top:2pt solid %s; padding:3.5mm; text-align:center; height:49mm;">
                                                <div style="margin-bottom:2mm;">%s</div>
                                                <div class="display" style="font-size:9.5pt; font-weight:bold; margin-bottom:3mm;">%s</div>
                                                <span class="btn-sim" style="background-color:%s; color:%s;">%s</span>
                                                <div class="mono" style="font-size:6.3pt; color:%s; margin-top:3mm;">%s</div>
                                            </div>
                                        </td>
                                        <td class="col" style="width:50%%;">
                                            <div class="card card-surface" style="height:49mm; margin-bottom:0;">
                                                <div class="card-title">REGRAS SOCIAIS</div>
                                                %s
                                            </div>
                                        </td>
                                    </tr>
                                </table>
                            </div>
                        </td>
                    </tr>
                </table>
                """.formatted(
                s.bgCanvasDark(), s.destaqueDark(), s.textoDark(), mono, esc(s.ogHeadline()), s.destaqueDark(), esc(s.ogSubtitulo()), s.mutedDark(), esc(s.dominio()),
                s.bgCanvasDark(), s.textoDark(), s.destaqueDark(), mono, esc(s.titular()), s.destaqueDark(), esc(s.posicionamento()),
                s.mutedDark(), esc(s.telefone()), esc(s.email()), s.accentSecundarioDark(), esc(s.dominio()), esc(s.instagramHandle()),
                s.destaqueDark(), ctaDarkTxt, esc(s.ctaPrimario()), s.mutedDark(), esc(s.rodapeEmail()),
                esc(s.instagramHandle().toUpperCase(Locale.ROOT)),
                s.bgCanvasDark(), s.textoDark(), s.destaqueDark(), s.destaqueDark(), esc(s.slide1Eyebrow()), esc(s.slide1Titulo()), s.mutedDark(), esc(s.slide1Subtitulo()), monoSm, s.destaqueDark(),
                s.bgCanvasLight(), s.accentSecundarioLight(), acc, esc(s.slide2Titulo()), s.mutedLight(), esc(s.slide2Texto()), s.primaria(), s.destaqueLight(), s.accentSecundarioLight(),
                s.bgCanvasDark(), s.textoDark(), s.accentSecundarioDark(), monoSm, esc(s.slide3Titulo()), s.destaqueDark(), ctaDarkTxt, esc(s.slide3Cta()), s.accentSecundarioDark(), esc(s.dominio()),
                socialRules.toString()
        )
                + chromeEnd(s, 15);
    }

    // -----------------------------------------------------------------------
    // PAGINA 16 — Fluxo da Home, Checklist e Gate de Qualidade
    // -----------------------------------------------------------------------
    private String buildPage16(BrandManualSpec s, String acc) {
        StringBuilder homeFlow = new StringBuilder();
        for (SecaoHomeItem sec : limit(s.secoesHome(), 8)) {
            boolean dark = Boolean.TRUE.equals(sec.escuro());
            String bg = dark ? s.bgCanvasDark() : s.bgSurfaceLight();
            String fg = dark ? s.destaqueDark() : s.textoLight();
            String subFg = dark ? s.mutedDark() : s.mutedLight();
            homeFlow.append("""
                    <div style="background-color:%s; border:0.5pt solid %s; padding:1.7mm 2.5mm; margin-bottom:1.5mm;">
                        <div style="font-size:7.1pt; font-weight:bold; color:%s;">%s</div>
                        <div style="font-size:6.4pt; color:%s;">%s</div>
                    </div>
                    """.formatted(bg, dark ? "#263449" : "#CBD5E1", fg, esc(sec.titulo()), subFg, esc(sec.descricao())));
        }

        String mono = scaleSvg(artifactsGenerator.generateMonogramSvg(s, true), 28, 28);

        return chromeStart(s, 16, "09 · Entrega e Qualidade",
                "Arquitetura da Home, Checklist e Gate de Qualidade",
                "Fluxo completo da página inicial, inventário de ativos entregues e validação dos 4 critérios de excelência.", true)
                + """
                <table class="grid">
                    <tr>
                        <td class="col" style="width:32%%;">
                            <div class="card" style="height:132mm;">
                                <div class="card-title">FLUXO COMPLETO DA HOME (SITE)</div>
                                %s
                            </div>
                        </td>
                        <td class="col" style="width:34%%;">
                            <div class="card bar-top-prim" style="height:132mm;">
                                <div class="card-title">CHECKLIST DE ARQUIVOS-FONTE</div>
                                <p class="tight" style="font-size:7.4pt;"><span class="badge badge-ok">OK</span> <strong>Manual Oficial (.pdf)</strong><br/>16 páginas A4 Paisagem geradas e validadas.</p>
                                <p class="tight" style="font-size:7.4pt;"><span class="badge badge-ok">OK</span> <strong>Design Tokens (.css)</strong><br/>Variáveis :root, .dark, .light e light-dark().</p>
                                <p class="tight" style="font-size:7.4pt;"><span class="badge badge-ok">OK</span> <strong>Guia DESIGN.md (.md)</strong><br/>Documentação completa de cores, escala e regras.</p>
                                <p class="tight" style="font-size:7.4pt;"><span class="badge badge-ok">OK</span> <strong>Monograma Vetorial (.svg)</strong><br/>Artefato vetorial pronto para web e favicon.</p>
                                <p class="tight" style="font-size:7.4pt;"><span class="badge">OPC</span> <strong>Exportações Raster (.png/.webp)</strong><br/>Gerar @1x/@2x, OpenGraph 1200×630 e avatares.</p>
                                <p class="tight" style="font-size:7.4pt;"><span class="badge">OPC</span> <strong>Templates Sociais &amp; E-mail</strong><br/>Desdobrar carrosséis 4:5 e assinatura HTML.</p>
                            </div>
                        </td>
                        <td class="col" style="width:34%%;">
                            <div class="card-dark bar-top-cyan" style="height:132mm; position:relative;">
                                <div class="eyebrow" style="color:%s;">GATE DE QUALIDADE</div>
                                <div class="display" style="font-size:13pt; font-weight:bold; color:%s; border-bottom:0.6pt solid #263449; padding-bottom:2.5mm; margin-bottom:3mm;">
                                    Validação Pré-Entrega
                                </div>
                                <p class="tight" style="font-size:7.3pt; color:%s;"><span class="badge badge-ok">APROVADO</span><br/><strong>01 · Fidelidade ao Posicionamento</strong><br/>Traduz integralmente a estratégia, público e proposta da marca %s.</p>
                                <p class="tight" style="font-size:7.3pt; color:%s;"><span class="badge badge-ok">APROVADO</span><br/><strong>02 · Diferenciação Competitiva</strong><br/>Sustenta a Big Idea '%s' com sistema próprio anti-clichê.</p>
                                <p class="tight" style="font-size:7.3pt; color:%s;"><span class="badge badge-ok">APROVADO</span><br/><strong>03 · Contraste &amp; Redução Mínima</strong><br/>Matriz WCAG AA/AAA validada e monograma legível até 16×16px.</p>
                                <p class="tight" style="font-size:7.3pt; color:%s;"><span class="badge badge-ok">APROVADO</span><br/><strong>04 · Autonomia de Aplicação</strong><br/>Inclui malha 8×8, tokens CSS, microcopy, estados UI e diretrizes sociais.</p>
                                <div style="position:absolute; left:4mm; right:4mm; bottom:4mm;">
                                    <table style="width:100%%; border-collapse:collapse;"><tr>
                                        <td class="mono" style="font-size:7pt; color:%s;">v%s · %s</td>
                                        <td style="text-align:right;">%s</td>
                                    </tr></table>
                                </div>
                            </div>
                        </td>
                    </tr>
                </table>
                """.formatted(
                homeFlow.toString(),
                s.destaqueDark(), s.textoDark(),
                s.mutedDark(), esc(s.nomeMarca()),
                s.mutedDark(), esc(s.bigIdea()),
                s.mutedDark(),
                s.mutedDark(),
                s.destaqueDark(), esc(s.versao()), esc(s.data()), mono
        )
                + chromeEnd(s, 16);
    }

    private static String scaleSvg(String svg, int width, int height) {
        if (svg == null || svg.isBlank()) {
            return "";
        }
        String out = svg.replaceFirst("width=\"[^\"]*\"", "width=\"" + width + "\"")
                .replaceFirst("height=\"[^\"]*\"", "height=\"" + height + "\"");
        if (!out.contains("width=\"")) {
            out = out.replaceFirst("<svg", "<svg width=\"" + width + "\" height=\"" + height + "\"");
        }
        return out;
    }

    private static <T> List<T> limit(List<T> items, int max) {
        if (items == null) {
            return List.of();
        }
        return items.size() <= max ? items : items.subList(0, max);
    }

    private static String esc(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
