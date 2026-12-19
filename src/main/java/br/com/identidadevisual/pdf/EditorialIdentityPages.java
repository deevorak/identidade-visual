package br.com.identidadevisual.pdf;

import br.com.identidadevisual.pdf.BrandManualSpec.ItemAlvo;
import br.com.identidadevisual.pdf.BrandManualSpec.ItemDesc;
import br.com.identidadevisual.pdf.BrandManualSpec.MicrocopyRow;

import static br.com.identidadevisual.pdf.EditorialTemplateSupport.chromeEnd;
import static br.com.identidadevisual.pdf.EditorialTemplateSupport.chromeStart;
import static br.com.identidadevisual.pdf.EditorialTemplateSupport.esc;
import static br.com.identidadevisual.pdf.EditorialTemplateSupport.imgTag;
import static br.com.identidadevisual.pdf.EditorialTemplateSupport.limit;
import static br.com.identidadevisual.pdf.EditorialTemplateSupport.scaleSvg;

/**
 * Capitulos iniciais do manual editorial: Paginas 1 a 4
 * (Capa, Sumario/Governanca, Plataforma de Marca/Persona e Voz/Microcopy).
 */
final class EditorialIdentityPages {

    private final BrandArtifactsGenerator artifactsGenerator;

    EditorialIdentityPages(BrandArtifactsGenerator artifactsGenerator) {
        this.artifactsGenerator = artifactsGenerator;
    }

    String buildAll(BrandManualSpec s, ResolvedBrandAssets assets, String acc, String coverAccent, String coverSecAccent, String coverText, String coverMuted) {
        return buildPage01(s, assets, coverAccent, coverSecAccent, coverText, coverMuted)
                + buildPage02(s, acc)
                + buildPage03(s)
                + buildPage04(s, acc);
    }

    private String buildPage01(BrandManualSpec s, ResolvedBrandAssets assets, String acc, String secAcc, String txtCol, String muted) {
        String logoVisual = ResolvedBrandAssets.isPresent(assets.logoHorizontalDarkUri())
                ? imgTag(assets.logoHorizontalDarkUri(), s.nomeMarca(), "max-width:74mm; max-height:15mm; width:auto; height:auto;")
                : scaleSvg(artifactsGenerator.generateHorizontalLogoSvg(s, true, null), 260, 48);
        String monoVisual = ResolvedBrandAssets.isPresent(assets.logoSimboloDarkUri())
                ? imgTag(assets.logoSimboloDarkUri(), s.nomeMarca() + " simbolo", "width:50mm; height:50mm;")
                : scaleSvg(artifactsGenerator.generateMonogramSvg(s, true), 195, 195);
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
                logoVisual, acc, txtCol, acc, secAcc, txtCol, esc(s.tagline()), muted, esc(s.descricaoBigIdea()),
                s.bgSurfaceDark(), monoVisual, muted,
                secAcc, txtCol, esc(s.titular()), esc(s.localizacao()),
                secAcc, txtCol, esc(s.posicionamento()), esc(s.bigIdea()),
                secAcc, txtCol, esc(s.escopo()),
                secAcc, txtCol, esc(s.versao()), esc(s.data()),
                muted, acc
        );
    }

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

        return chromeStart(s, "02 · Introdução e Governança",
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

    private String buildPage03(BrandManualSpec s) {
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

        return chromeStart(s, "03 · Plataforma de Marca",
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

        return chromeStart(s, "03 · Identidade Verbal",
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
}
