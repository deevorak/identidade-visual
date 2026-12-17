package br.com.identidadevisual.pdf;

import com.openhtmltopdf.outputdevice.helper.BaseRendererBuilder.FontStyle;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.io.UncheckedIOException;

/**
 * Registra as fontes TrueType embutidas no classpath (src/main/resources/fonts)
 * no OpenHTMLtoPDF para garantir tipografia editorial consistente e acentuacao PT-BR.
 */
public final class BundledFontsRegistrar {

    private BundledFontsRegistrar() {
    }

    public static void registerAll(PdfRendererBuilder builder) {
        // Display Sans (Ubuntu - fallback offline fiel para Sora / geometric display)
        addFont(builder, "fonts/Ubuntu-R.ttf", "BrandDisplaySans", 400, FontStyle.NORMAL);
        addFont(builder, "fonts/Ubuntu-M.ttf", "BrandDisplaySans", 500, FontStyle.NORMAL);
        addFont(builder, "fonts/Ubuntu-B.ttf", "BrandDisplaySans", 700, FontStyle.NORMAL);

        // Display Serif (Liberation Serif - fallback offline fiel para Newsreader / editorial serif)
        addFont(builder, "fonts/LiberationSerif-Regular.ttf", "BrandDisplaySerif", 400, FontStyle.NORMAL);
        addFont(builder, "fonts/LiberationSerif-Italic.ttf", "BrandDisplaySerif", 400, FontStyle.ITALIC);
        addFont(builder, "fonts/LiberationSerif-Bold.ttf", "BrandDisplaySerif", 700, FontStyle.NORMAL);

        // Body & UI Sans (Roboto - fallback offline fiel para Plus Jakarta Sans)
        addFont(builder, "fonts/Roboto-Regular.ttf", "BrandBody", 400, FontStyle.NORMAL);
        addFont(builder, "fonts/Roboto-Italic.ttf", "BrandBody", 400, FontStyle.ITALIC);
        addFont(builder, "fonts/Roboto-Medium.ttf", "BrandBody", 500, FontStyle.NORMAL);
        addFont(builder, "fonts/Roboto-Bold.ttf", "BrandBody", 700, FontStyle.NORMAL);

        // Monospace (DejaVu Sans Mono - tokens CSS, codigos HEX/RGB/CMYK e rotas)
        addFont(builder, "fonts/DejaVuSansMono.ttf", "BrandMono", 400, FontStyle.NORMAL);
        addFont(builder, "fonts/DejaVuSansMono-Bold.ttf", "BrandMono", 700, FontStyle.NORMAL);
    }

    private static void addFont(
            PdfRendererBuilder builder,
            String classpathLocation,
            String family,
            int weight,
            FontStyle style
    ) {
        ClassPathResource resource = new ClassPathResource(classpathLocation);
        if (!resource.exists()) {
            return;
        }
        builder.useFont(() -> {
            try {
                return resource.getInputStream();
            } catch (IOException ex) {
                throw new UncheckedIOException("Erro ao abrir fonte embutida: " + classpathLocation, ex);
            }
        }, family, weight, style, true);
    }
}
