package br.com.identidadevisual.pdf;

import br.com.identidadevisual.exception.ManualGenerationException;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import com.openhtmltopdf.svgsupport.BatikSVGDrawer;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.util.Map;

/**
 * Orquestrador editorial de 16 paginas em formato A4 Paisagem (297mm x 210mm)
 * utilizando templates CSS/XHTML externos, OpenHTMLtoPDF, Batik SVG e fontes TrueType embutidas.
 */
@Component
public class EditorialBrandManualGenerator {

    private static final String CSS_TEMPLATE = "templates/editorial-manual.css";
    private static final String SHELL_TEMPLATE = "templates/editorial-manual-shell.xhtml";

    private final EditorialIdentityPages identityPages;
    private final EditorialBrandSystemPages brandSystemPages;
    private final EditorialDesignSystemPages designSystemPages;
    private final EditorialApplicationsPages applicationsPages;

    public EditorialBrandManualGenerator(BrandArtifactsGenerator artifactsGenerator) {
        this.identityPages = new EditorialIdentityPages(artifactsGenerator);
        this.brandSystemPages = new EditorialBrandSystemPages(artifactsGenerator);
        this.designSystemPages = new EditorialDesignSystemPages(artifactsGenerator);
        this.applicationsPages = new EditorialApplicationsPages(artifactsGenerator);
    }

    public byte[] generateEditorial16PagesPdf(BrandManualSpec rawSpec) {
        return generateEditorial16PagesPdf(rawSpec, ResolvedBrandAssets.EMPTY);
    }

    public byte[] generateEditorial16PagesPdf(BrandManualSpec rawSpec, ResolvedBrandAssets rawAssets) {
        if (rawSpec == null) {
            throw new IllegalArgumentException("BrandManualSpec nao pode ser nulo.");
        }
        BrandManualSpec s = rawSpec.resolved();
        ResolvedBrandAssets assets = rawAssets != null ? rawAssets : ResolvedBrandAssets.EMPTY;
        String xhtml = buildDocument(s, assets);

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.useFastMode();
            builder.useUriResolver((baseUri, uri) -> ResolvedBrandAssets.isAllowedDataUri(uri) ? uri : null);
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

    private String buildDocument(BrandManualSpec s, ResolvedBrandAssets assets) {
        boolean darkFirst = "dark".equalsIgnoreCase(s.modoPadrao());
        String displayFamily = "serif".equalsIgnoreCase(s.estiloDisplay())
                ? "\"BrandDisplaySerif\", Georgia, serif"
                : "\"BrandDisplaySans\", Ubuntu, sans-serif";

        String coverBg = darkFirst ? s.bgCanvasDark() : s.primaria();
        String coverAccent = darkFirst ? s.destaqueDark() : s.destaqueLight();
        String coverSecAccent = darkFirst ? s.accentSecundarioDark() : s.destaqueLight();
        String pageBg = s.bgCanvasLight();
        String accLight = s.destaqueLight();
        String accLightReadable = ColorMath.contrastRatio(accLight, pageBg) >= 4.5 ? accLight : "#0369A1";
        String accSecLight = s.accentSecundarioLight();

        String css = EditorialTemplateSupport.renderTemplate(CSS_TEMPLATE, Map.ofEntries(
                Map.entry("inkMain", s.textoLight()),
                Map.entry("pageBg", pageBg),
                Map.entry("coverBg", coverBg),
                Map.entry("coverText", "#F8FAFC"),
                Map.entry("coverAccent", coverAccent),
                Map.entry("borderCol", "#CBD5E1"),
                Map.entry("inkMuted", s.mutedLight()),
                Map.entry("accLightReadable", accLightReadable),
                Map.entry("displayFamily", displayFamily),
                Map.entry("radius", String.valueOf(s.raioBordaPx())),
                Map.entry("surfaceBg", s.bgSurfaceLight()),
                Map.entry("bgCanvasDark", s.bgCanvasDark()),
                Map.entry("textoDark", s.textoDark()),
                Map.entry("accLight", accLight),
                Map.entry("accSecLight", accSecLight),
                Map.entry("destaqueDark", s.destaqueDark()),
                Map.entry("erroLight", s.erroLight())
        ));

        String pages = identityPages.buildAll(s, assets, accLightReadable, coverAccent, coverSecAccent, "#F8FAFC", "#CBD5E1")
                + brandSystemPages.buildAll(s, assets, accLightReadable)
                + designSystemPages.buildAll(s, assets, accLightReadable)
                + applicationsPages.buildAll(s, assets, accLightReadable);

        return EditorialTemplateSupport.renderTemplate(SHELL_TEMPLATE, Map.of(
                "title", EditorialTemplateSupport.esc(s.nomeMarca()),
                "css", css,
                "pages", pages
        ));
    }
}
