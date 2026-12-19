package br.com.identidadevisual.pdf;

import br.com.identidadevisual.pdf.BrandManualSpec.ItemDesc;
import br.com.identidadevisual.pdf.BrandManualSpec.RotaItem;
import br.com.identidadevisual.pdf.BrandManualSpec.ScaleRow;

import java.util.List;
import java.util.Locale;

import static br.com.identidadevisual.pdf.EditorialTemplateSupport.chromeEnd;
import static br.com.identidadevisual.pdf.EditorialTemplateSupport.chromeStart;
import static br.com.identidadevisual.pdf.EditorialTemplateSupport.esc;
import static br.com.identidadevisual.pdf.EditorialTemplateSupport.imgTag;
import static br.com.identidadevisual.pdf.EditorialTemplateSupport.limit;
import static br.com.identidadevisual.pdf.EditorialTemplateSupport.scaleSvg;

/**
 * Capitulos de acessibilidade, tipografia, grafismos e dobra web: Paginas 9 a 12.
 */
final class EditorialDesignSystemPages {

    private final BrandArtifactsGenerator artifactsGenerator;

    EditorialDesignSystemPages(BrandArtifactsGenerator artifactsGenerator) {
        this.artifactsGenerator = artifactsGenerator;
    }

    String buildAll(BrandManualSpec s, ResolvedBrandAssets assets, String acc) {
        return buildPage09(s, acc)
                + buildPage10(s, acc)
                + buildPage11(s, assets)
                + buildPage12(s, assets, acc);
    }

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

        return chromeStart(s, "05 · Acessibilidade WCAG",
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

        return chromeStart(s, "06 · Sistema Tipográfico",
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

    private String buildPage11(BrandManualSpec s, ResolvedBrandAssets assets) {
        StringBuilder iconsHtml = new StringBuilder();
        List<String> labels = limit(s.iconesLabels(), 6);
        for (int i = 0; i < labels.size(); i++) {
            String strokeCol = (i % 2 == 0) ? s.destaqueDark() : s.accentSecundarioDark();
            String iconUri = assets.iconUriAt(i);
            String iconBoxInner;
            if (iconUri != null) {
                iconBoxInner = imgTag(iconUri, labels.get(i), "width:10.5mm; height:10.5mm; border-radius:" + s.raioBordaPx() + "px; border:0.6pt solid " + strokeCol + ";");
            } else {
                iconBoxInner = """
                        <div style="display:inline-block; width:10mm; height:10mm; background-color:%s; border:0.6pt solid %s; border-radius:%dpx; padding-top:2mm;">
                            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" width="16" height="16">
                                <rect x="4" y="4" width="16" height="16" fill="none" stroke="%s" stroke-width="1.8"/>
                                <line x1="8" y1="12" x2="16" y2="12" stroke="%s" stroke-width="1.8"/>
                            </svg>
                        </div>
                        """.formatted(s.bgCanvasDark(), strokeCol, s.raioBordaPx(), strokeCol, strokeCol);
            }
            iconsHtml.append("""
                    <div style="display:inline-block; width:31%%; text-align:center; margin-bottom:2.5mm; vertical-align:top;">
                        %s
                        <div style="font-size:6.6pt; color:%s; margin-top:0.8mm;">%s</div>
                    </div>
                    """.formatted(iconBoxInner, s.mutedLight(), esc(labels.get(i))));
        }

        String visualDirectionBlock;
        if (ResolvedBrandAssets.isPresent(assets.direcaoVisualUri())) {
            visualDirectionBlock = imgTag(
                    assets.direcaoVisualUri(),
                    "Direcao visual " + s.nomeMarca(),
                    "width:100%%; max-height:36mm; height:auto; border:0.5pt solid #334155;"
            );
        } else {
            visualDirectionBlock = """
                    <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 180 110" width="160" height="96">
                        <rect x="2" y="2" width="176" height="106" fill="%s" stroke="%s" stroke-width="1"/>
                        <rect x="12" y="14" width="76" height="82" fill="%s" stroke="#334155" stroke-width="0.8"/>
                        <circle cx="132" cy="42" r="16" fill="%s" fill-opacity="0.7"/>
                        <rect x="108" y="64" width="48" height="32" fill="%s" fill-opacity="0.7"/>
                    </svg>
                    """.formatted(s.bgSurfaceDark(), s.destaqueDark(), s.bgCardDark(), s.destaqueDark(), s.accentSecundarioDark());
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

        return chromeStart(s, "07 · Grafismos e Imagem",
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
                                            <div style="background-color:%s; border:0.6pt solid #263449; padding:3.5mm; text-align:center;">
                                                %s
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
                s.bgCanvasDark(), visualDirectionBlock, s.mutedDark(),
                imgSpecs.toString(),
                s.accentSecundarioLight(), s.accentSecundarioLight(), dos.toString(),
                s.erroLight(), s.erroLight(), donts.toString()
        )
                + chromeEnd(s, 11);
    }

    private String buildPage12(BrandManualSpec s, ResolvedBrandAssets assets, String acc) {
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

        return chromeStart(s, "08 · Diretrizes Web (Above the Fold)",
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
                heroMockup(s, assets, true),
                heroMockup(s, assets, false),
                anatomia.toString(),
                rotas.toString()
        )
                + chromeEnd(s, 12);
    }

    private String heroMockup(BrandManualSpec s, ResolvedBrandAssets assets, boolean dark) {
        String bg = dark ? s.bgCanvasDark() : s.bgCanvasLight();
        String surf = dark ? s.bgSurfaceDark() : s.bgSurfaceLight();
        String fg = dark ? s.textoDark() : s.textoLight();
        String muted = dark ? s.mutedDark() : s.mutedLight();
        String btnBg = dark ? s.destaqueDark() : s.destaqueLight();
        String btnTxt = ColorMath.isLight(btnBg) ? s.bgCanvasDark() : "#FFFFFF";
        String sec = dark ? s.accentSecundarioDark() : s.accentSecundarioLight();
        String horizUri = dark ? assets.logoHorizontalDarkUri() : assets.logoHorizontalLightUri();
        String logo = ResolvedBrandAssets.isPresent(horizUri)
                ? imgTag(horizUri, s.nomeMarca(), "max-width:30mm; max-height:6mm; width:auto; height:auto;")
                : scaleSvg(artifactsGenerator.generateHorizontalLogoSvg(s, dark, null), 108, 20);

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
}
