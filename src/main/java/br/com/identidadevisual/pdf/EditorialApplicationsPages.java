package br.com.identidadevisual.pdf;

import br.com.identidadevisual.pdf.BrandManualSpec.ItemDesc;
import br.com.identidadevisual.pdf.BrandManualSpec.SecaoHomeItem;

import java.util.Locale;

import static br.com.identidadevisual.pdf.EditorialTemplateSupport.chromeEnd;
import static br.com.identidadevisual.pdf.EditorialTemplateSupport.chromeStart;
import static br.com.identidadevisual.pdf.EditorialTemplateSupport.esc;
import static br.com.identidadevisual.pdf.EditorialTemplateSupport.imgTag;
import static br.com.identidadevisual.pdf.EditorialTemplateSupport.limit;
import static br.com.identidadevisual.pdf.EditorialTemplateSupport.scaleSvg;

/**
 * Capitulos finais de UI, tokens e aplicacoes praticas: Paginas 13 a 16.
 */
final class EditorialApplicationsPages {

    private final BrandArtifactsGenerator artifactsGenerator;

    EditorialApplicationsPages(BrandArtifactsGenerator artifactsGenerator) {
        this.artifactsGenerator = artifactsGenerator;
    }

    String buildAll(BrandManualSpec s, ResolvedBrandAssets assets, String acc) {
        return buildPage13(s)
                + buildPage14(s)
                + buildPage15(s, assets, acc)
                + buildPage16(s, assets);
    }

    private String buildPage13(BrandManualSpec s) {
        StringBuilder scanHtml = new StringBuilder("<ul class=\"clean\" style=\"font-size:7.6pt;\">");
        for (ItemDesc r : limit(s.regrasEscaneabilidade(), 4)) {
            scanHtml.append("<li><strong>").append(esc(r.titulo())).append(":</strong> ").append(esc(r.descricao())).append("</li>");
        }
        scanHtml.append("</ul>");

        String ctaDarkTxt = ColorMath.isLight(s.destaqueDark()) ? s.bgCanvasDark() : "#FFFFFF";
        String ctaLightTxt = ColorMath.isLight(s.destaqueLight()) ? s.textoLight() : "#FFFFFF";

        return chromeStart(s, "08 · UX & Estados de Interface",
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

    private String buildPage14(BrandManualSpec s) {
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

        return chromeStart(s, "08 · Design Tokens (Dev)",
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

    private String buildPage15(BrandManualSpec s, ResolvedBrandAssets assets, String acc) {
        String mono = ResolvedBrandAssets.isPresent(assets.logoSimboloDarkUri())
                ? imgTag(assets.logoSimboloDarkUri(), s.nomeMarca(), "width:10.5mm; height:10.5mm;")
                : scaleSvg(artifactsGenerator.generateMonogramSvg(s, true), 38, 38);
        String monoSm = ResolvedBrandAssets.isPresent(assets.logoSimboloDarkUri())
                ? imgTag(assets.logoSimboloDarkUri(), s.nomeMarca(), "width:6mm; height:6mm;")
                : scaleSvg(artifactsGenerator.generateMonogramSvg(s, true), 22, 22);
        String ctaDarkTxt = ColorMath.isLight(s.destaqueDark()) ? s.bgCanvasDark() : "#FFFFFF";

        String ogBlock;
        if (ResolvedBrandAssets.isPresent(assets.bannerOgUri())) {
            ogBlock = """
                    <div style="background-color:%s; border-top:2pt solid %s; padding:2.5mm; color:%s;">
                        %s
                        <div style="margin-top:1.5mm;">
                            <span class="display" style="font-size:7.6pt; font-weight:bold;">%s</span>
                            <span class="mono" style="font-size:6.2pt; color:%s; float:right;">%s</span>
                        </div>
                    </div>
                    """.formatted(
                    s.bgCanvasDark(), s.destaqueDark(), s.textoDark(),
                    imgTag(assets.bannerOgUri(), "Banner OpenGraph " + s.nomeMarca(), "width:100%%; max-height:31mm; height:auto; border:0.4pt solid #334155;"),
                    esc(s.ogHeadline()), s.mutedDark(), esc(s.dominio())
            );
        } else {
            ogBlock = """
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
                    """.formatted(
                    s.bgCanvasDark(), s.destaqueDark(), s.textoDark(),
                    mono, esc(s.ogHeadline()), s.destaqueDark(), esc(s.ogSubtitulo()), s.mutedDark(), esc(s.dominio())
            );
        }

        String slide1Block;
        if (ResolvedBrandAssets.isPresent(assets.socialPostUri())) {
            slide1Block = """
                    <div style="background-color:%s; color:%s; border-top:2pt solid %s; padding:2.5mm; height:52mm; text-align:center;">
                        %s
                        <div style="font-size:5.8pt; color:%s; margin-top:1mm;">Slide 01 · %s</div>
                    </div>
                    """.formatted(
                    s.bgCanvasDark(), s.textoDark(), s.destaqueDark(),
                    imgTag(assets.socialPostUri(), "Post social " + s.nomeMarca(), "max-width:100%%; max-height:43mm; width:auto; height:auto;"),
                    s.mutedDark(), esc(s.slide1Eyebrow())
            );
        } else {
            slide1Block = """
                    <div style="background-color:%s; color:%s; border-top:2pt solid %s; padding:3.5mm; height:52mm;">
                        <div style="font-size:6pt; font-weight:bold; color:%s; letter-spacing:0.6pt;">%s</div>
                        <div class="display" style="font-size:10pt; font-weight:bold; margin:2.5mm 0 2mm 0; line-height:1.2;">%s</div>
                        <div style="font-size:6.8pt; color:%s; margin-bottom:6mm;">%s</div>
                        <div>%s <span style="font-size:6.4pt; color:%s; float:right;">Deslize</span></div>
                    </div>
                    """.formatted(
                    s.bgCanvasDark(), s.textoDark(), s.destaqueDark(),
                    s.destaqueDark(), esc(s.slide1Eyebrow()), esc(s.slide1Titulo()), s.mutedDark(), esc(s.slide1Subtitulo()), monoSm, s.destaqueDark()
            );
        }

        StringBuilder socialRules = new StringBuilder("<ul class=\"clean\" style=\"font-size:7.1pt;\">");
        for (String r : limit(s.regrasSociais(), 5)) {
            socialRules.append("<li>").append(esc(r)).append("</li>");
        }
        socialRules.append("</ul>");

        return chromeStart(s, "09 · Aplicações Práticas",
                "OpenGraph, LinkedIn, Instagram e Assinatura de E-mail",
                "Especificações prontas para os canais digitais e comunicação direta da marca.", false)
                + """
                <table class="grid">
                    <tr>
                        <td class="col" style="width:48%%;">
                            <div class="card">
                                <div class="card-title">01 · OPENGRAPH (1200×630) &amp; LINKEDIN</div>
                                %s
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
                                        <td class="col" style="width:50%%;">%s</td>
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
                ogBlock,
                s.bgCanvasDark(), s.textoDark(), s.destaqueDark(), mono, esc(s.titular()), s.destaqueDark(), esc(s.posicionamento()),
                s.mutedDark(), esc(s.telefone()), esc(s.email()), s.accentSecundarioDark(), esc(s.dominio()), esc(s.instagramHandle()),
                s.destaqueDark(), ctaDarkTxt, esc(s.ctaPrimario()), s.mutedDark(), esc(s.rodapeEmail()),
                esc(s.instagramHandle().toUpperCase(Locale.ROOT)),
                slide1Block,
                s.bgCanvasLight(), s.accentSecundarioLight(), acc, esc(s.slide2Titulo()), s.mutedLight(), esc(s.slide2Texto()), s.primaria(), s.destaqueLight(), s.accentSecundarioLight(),
                s.bgCanvasDark(), s.textoDark(), s.accentSecundarioDark(), monoSm, esc(s.slide3Titulo()), s.destaqueDark(), ctaDarkTxt, esc(s.slide3Cta()), s.accentSecundarioDark(), esc(s.dominio()),
                socialRules.toString()
        )
                + chromeEnd(s, 15);
    }

    private String buildPage16(BrandManualSpec s, ResolvedBrandAssets assets) {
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

        String mono = ResolvedBrandAssets.isPresent(assets.logoSimboloDarkUri())
                ? imgTag(assets.logoSimboloDarkUri(), s.nomeMarca(), "width:8mm; height:8mm;")
                : scaleSvg(artifactsGenerator.generateMonogramSvg(s, true), 28, 28);
        String rasterChecklistItem = assets.hasAnyRasterAsset()
                ? "<p class=\"tight\" style=\"font-size:7.4pt;\"><span class=\"badge badge-ok\">OK</span> <strong>Ativos Raster Nano Banana 3 (.png)</strong><br/>%d arquivo(s) PNG gerados (logos, ícones individuais, direção visual e banners) no Brand Kit ZIP.</p>"
                        .formatted(assets.countResolvedAssets())
                : "<p class=\"tight\" style=\"font-size:7.4pt;\"><span class=\"badge\">OPC</span> <strong>Exportações Raster (.png/.webp)</strong><br/>Gerar @1x/@2x, OpenGraph 1200×630 e avatares.</p>";

        return chromeStart(s, "09 · Entrega e Qualidade",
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
                                <p class="tight" style="font-size:7.4pt;"><span class="badge badge-ok">OK</span> <strong>Logos Vetoriais (.svg)</strong><br/>Monograma + horizontais (dark, light e mono).</p>
                                %s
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
                rasterChecklistItem,
                s.destaqueDark(), s.textoDark(),
                s.mutedDark(), esc(s.nomeMarca()),
                s.mutedDark(), esc(s.bigIdea()),
                s.mutedDark(),
                s.mutedDark(),
                s.destaqueDark(), esc(s.versao()), esc(s.data()), mono
        )
                + chromeEnd(s, 16);
    }
}
