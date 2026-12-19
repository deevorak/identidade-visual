package br.com.identidadevisual.pdf;

import java.util.Locale;

import static br.com.identidadevisual.pdf.EditorialTemplateSupport.chromeEnd;
import static br.com.identidadevisual.pdf.EditorialTemplateSupport.chromeStart;
import static br.com.identidadevisual.pdf.EditorialTemplateSupport.esc;
import static br.com.identidadevisual.pdf.EditorialTemplateSupport.imgTag;
import static br.com.identidadevisual.pdf.EditorialTemplateSupport.renderSymbolWithGridOverlayDataUri;
import static br.com.identidadevisual.pdf.EditorialTemplateSupport.scaleSvg;

/**
 * Capitulos centrais de logotipo e cores: Paginas 5 a 8
 * (Versoes do Logotipo, Malha/Respiro, Aplicacoes/Proibicoes e Paleta Cromatica).
 */
final class EditorialBrandSystemPages {

    private final BrandArtifactsGenerator artifactsGenerator;

    EditorialBrandSystemPages(BrandArtifactsGenerator artifactsGenerator) {
        this.artifactsGenerator = artifactsGenerator;
    }

    String buildAll(BrandManualSpec s, ResolvedBrandAssets assets, String acc) {
        return buildPage05(s, assets)
                + buildPage06(s, assets, acc)
                + buildPage07(s, assets, acc)
                + buildPage08(s);
    }

    private String buildPage05(BrandManualSpec s, ResolvedBrandAssets assets) {
        String monoConcept = ResolvedBrandAssets.isPresent(assets.logoSimboloDarkUri())
                ? imgTag(assets.logoSimboloDarkUri(), s.nomeMarca(), "width:14mm; height:14mm;")
                : scaleSvg(artifactsGenerator.generateMonogramSvg(s, true), 50, 50);
        String monoSmallCentered = ResolvedBrandAssets.isPresent(assets.logoSimboloDarkUri())
                ? imgTag(assets.logoSimboloDarkUri(), s.nomeMarca(), "width:10mm; height:10mm;")
                : scaleSvg(artifactsGenerator.generateMonogramSvg(s, true), 34, 34);
        String vertName = String.join(" ", s.wordmarkLinhas()).toUpperCase(Locale.ROOT);
        String monoDark50 = ResolvedBrandAssets.isPresent(assets.logoSimboloDarkUri())
                ? imgTag(assets.logoSimboloDarkUri(), s.nomeMarca(), "width:13mm; height:13mm;")
                : scaleSvg(artifactsGenerator.generateMonogramSvg(s, true), 50, 50);
        String monoLight = ResolvedBrandAssets.isPresent(assets.logoSimboloLightUri())
                ? imgTag(assets.logoSimboloLightUri(), s.nomeMarca(), "width:13mm; height:13mm;")
                : scaleSvg(artifactsGenerator.generateMonogramSvg(s, false), 50, 50);
        String monoSmall = ResolvedBrandAssets.isPresent(assets.logoSimboloDarkUri())
                ? imgTag(assets.logoSimboloDarkUri(), s.nomeMarca(), "width:7mm; height:7mm;")
                : scaleSvg(artifactsGenerator.generateMonogramSvg(s, true), 26, 26);

        String hDark = ResolvedBrandAssets.isPresent(assets.logoHorizontalDarkUri())
                ? imgTag(assets.logoHorizontalDarkUri(), s.nomeMarca() + " horizontal dark", "max-width:64mm; max-height:13mm; width:auto; height:auto;")
                : scaleSvg(artifactsGenerator.generateHorizontalLogoSvg(s, true, null), 240, 44);
        String hLight = ResolvedBrandAssets.isPresent(assets.logoHorizontalLightUri())
                ? imgTag(assets.logoHorizontalLightUri(), s.nomeMarca() + " horizontal light", "max-width:64mm; max-height:13mm; width:auto; height:auto;")
                : scaleSvg(artifactsGenerator.generateHorizontalLogoSvg(s, false, null), 240, 44);
        String hMonoPos = scaleSvg(artifactsGenerator.generateHorizontalLogoSvg(s, false, s.textoLight()), 200, 36);
        String hMonoNeg = scaleSvg(artifactsGenerator.generateHorizontalLogoSvg(s, true, "#FFFFFF"), 200, 36);

        return chromeStart(s, "04 · Logotipo e Normas",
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
                monoConcept, esc(s.monogramaLetras()), esc(s.conceitoSimbolo()), esc(s.conceitoWordmark()),
                hDark, s.mutedDark(),
                hLight, s.mutedLight(),
                monoSmallCentered, s.textoDark(), esc(vertName), s.destaqueDark(), esc(s.wordmarkDescritor()),
                monoDark50, monoLight, monoSmall, s.mutedLight(),
                hMonoPos, s.bgCanvasDark(), hMonoNeg
        )
                + chromeEnd(s, 5);
    }

    private String buildPage06(BrandManualSpec s, ResolvedBrandAssets assets, String acc) {
        String gridVisual;
        if (ResolvedBrandAssets.isPresent(assets.logoSimboloDarkUri())) {
            String overlaidUri = renderSymbolWithGridOverlayDataUri(assets.logoSimboloDarkUri(), acc);
            gridVisual = imgTag(overlaidUri, s.nomeMarca() + " malha 8x8", "width:39mm; height:39mm;");
        } else {
            StringBuilder gridLines = new StringBuilder();
            for (int i = 0; i <= 8; i++) {
                int pos = i * 20;
                gridLines.append("<line x1=\"").append(pos).append("\" y1=\"0\" x2=\"").append(pos).append("\" y2=\"160\" stroke=\"#94A3B8\" stroke-width=\"0.6\" stroke-opacity=\"0.55\"/>");
                gridLines.append("<line x1=\"0\" y1=\"").append(pos).append("\" x2=\"160\" y2=\"").append(pos).append("\" stroke=\"#94A3B8\" stroke-width=\"0.6\" stroke-opacity=\"0.55\"/>");
            }
            String monoGrid = scaleSvg(artifactsGenerator.generateMonogramSvg(s, true), 160, 160);
            gridVisual = """
                    <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 160 160" width="146" height="146">
                        %s
                        %s
                        <line x1="80" y1="0" x2="80" y2="160" stroke="%s" stroke-width="1" stroke-dasharray="4 3"/>
                    </svg>
                    """.formatted(monoGrid, gridLines.toString(), acc);
        }
        String hRespiro = ResolvedBrandAssets.isPresent(assets.logoHorizontalDarkUri())
                ? imgTag(assets.logoHorizontalDarkUri(), s.nomeMarca() + " respiro", "max-width:58mm; max-height:11mm; width:auto; height:auto;")
                : scaleSvg(artifactsGenerator.generateHorizontalLogoSvg(s, true, null), 205, 38);
        String hScale1 = ResolvedBrandAssets.isPresent(assets.logoHorizontalLightUri())
                ? imgTag(assets.logoHorizontalLightUri(), s.nomeMarca() + " reducao", "max-width:38mm; max-height:8mm; width:auto; height:auto;")
                : scaleSvg(artifactsGenerator.generateHorizontalLogoSvg(s, false, null), 144, 27);
        String mScale2 = ResolvedBrandAssets.isPresent(assets.logoSimboloDarkUri())
                ? imgTag(assets.logoSimboloDarkUri(), s.nomeMarca() + " 26px", "width:7mm; height:7mm;")
                : scaleSvg(artifactsGenerator.generateMonogramSvg(s, true), 26, 26);
        String mScale3 = ResolvedBrandAssets.isPresent(assets.logoSimboloDarkUri())
                ? imgTag(assets.logoSimboloDarkUri(), s.nomeMarca() + " 16px", "width:4.5mm; height:4.5mm;")
                : scaleSvg(artifactsGenerator.generateMonogramSvg(s, true), 15, 15);

        return chromeStart(s, "04 · Normas Técnicas",
                "Malha Construtiva, Área de Respiro e Redução Mínima",
                "Especificações geométricas para preservação da integridade óptica do símbolo e do conjunto completo.", false)
                + """
                <table class="grid">
                    <tr>
                        <td class="col" style="width:46%%;">
                            <div class="card">
                                <div class="card-title">MALHA CONSTRUTIVA MODULAR (8x × 8x)</div>
                                <div style="text-align:center; background-color:%s; padding:3mm; border:0.5pt solid #CBD5E1; margin-bottom:2mm;">
                                    <table style="margin:0 auto; border-collapse:collapse;"><tr><td>%s</td></tr></table>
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
                s.bgSurfaceLight(), gridVisual,
                s.mutedLight(), s.raioBordaPx(), esc(s.regraTerceirosOuCredencial()),
                s.bgCanvasDark(), s.destaqueDark(), hRespiro, s.mutedLight(),
                hScale1, mScale2, mScale3
        )
                + chromeEnd(s, 6);
    }

    private String buildPage07(BrandManualSpec s, ResolvedBrandAssets assets, String acc) {
        String hDark = ResolvedBrandAssets.isPresent(assets.logoHorizontalDarkUri())
                ? imgTag(assets.logoHorizontalDarkUri(), s.nomeMarca() + " dark", "max-width:44mm; max-height:9mm; width:auto; height:auto;")
                : scaleSvg(artifactsGenerator.generateHorizontalLogoSvg(s, true, null), 156, 29);
        String hLight = ResolvedBrandAssets.isPresent(assets.logoHorizontalLightUri())
                ? imgTag(assets.logoHorizontalLightUri(), s.nomeMarca() + " light", "max-width:44mm; max-height:9mm; width:auto; height:auto;")
                : scaleSvg(artifactsGenerator.generateHorizontalLogoSvg(s, false, null), 156, 29);
        String hDistorted = ResolvedBrandAssets.isPresent(assets.logoHorizontalLightUri())
                ? imgTag(assets.logoHorizontalLightUri(), "logo distorcido", "width:54mm; height:4.5mm;")
                : scaleSvg(artifactsGenerator.generateHorizontalLogoSvg(s, false, null), 192, 16);
        String hBadColor = scaleSvg(artifactsGenerator.generateHorizontalLogoSvg(s, true, "#FFD700"), 148, 28);
        String hShadow = scaleSvg(artifactsGenerator.generateHorizontalLogoSvg(s, false, "#94A3B8"), 148, 28);
        String hLowContrast = scaleSvg(artifactsGenerator.generateHorizontalLogoSvg(s, false, "#475569"), 148, 28);

        return chromeStart(s, "04 · Aplicação & Proibições",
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

    private String buildPage08(BrandManualSpec s) {
        return chromeStart(s, "05 · Sistema Cromático",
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
}
