package br.com.identidadevisual.tools;

import br.com.identidadevisual.pdf.BrandArtifactsGenerator;
import br.com.identidadevisual.pdf.BrandManualSpec;
import br.com.identidadevisual.pdf.BrandManualSpec.BrandVisualAssets;
import br.com.identidadevisual.pdf.BrandManualSpecValidator;
import br.com.identidadevisual.pdf.BrandManualSpecValidator.ValidationReport;
import br.com.identidadevisual.pdf.EditorialBrandManualGenerator;
import br.com.identidadevisual.pdf.PdfManualGenerator;
import br.com.identidadevisual.pdf.PdfManualGenerator.ManualPdfInput;
import br.com.identidadevisual.pdf.ResolvedBrandAssets;
import br.com.identidadevisual.service.ManualArtifactRegistry;
import br.com.identidadevisual.service.ManualArtifactRegistry.GeneratedManualMetadata;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.adk.tools.Annotations.Schema;
import com.google.adk.tools.ToolContext;
import com.google.genai.types.Blob;
import com.google.genai.types.Part;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Ferramentas do Google ADK responsaveis por gerar o Manual de Identidade Visual
 * (editorial 16 paginas A4 Paisagem + artefatos CSS/MD/SVG + previews PNG),
 * salva-los como artefatos da sessao e disponibiliza-los para download via API REST.
 */
@Component
public class PdfManualTools {

    private static final ObjectMapper SPEC_MAPPER = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    private final PdfManualGenerator pdfManualGenerator;
    private final EditorialBrandManualGenerator editorialGenerator;
    private final BrandArtifactsGenerator artifactsGenerator;
    private final ManualArtifactRegistry manualArtifactRegistry;
    private final BrandManualSpecValidator specValidator;
    private final MeterRegistry meterRegistry;

    public PdfManualTools(
            PdfManualGenerator pdfManualGenerator,
            EditorialBrandManualGenerator editorialGenerator,
            BrandArtifactsGenerator artifactsGenerator,
            ManualArtifactRegistry manualArtifactRegistry
    ) {
        this(
                pdfManualGenerator,
                editorialGenerator,
                artifactsGenerator,
                manualArtifactRegistry,
                new BrandManualSpecValidator(),
                new SimpleMeterRegistry()
        );
    }

    public PdfManualTools(
            PdfManualGenerator pdfManualGenerator,
            EditorialBrandManualGenerator editorialGenerator,
            BrandArtifactsGenerator artifactsGenerator,
            ManualArtifactRegistry manualArtifactRegistry,
            MeterRegistry meterRegistry
    ) {
        this(
                pdfManualGenerator,
                editorialGenerator,
                artifactsGenerator,
                manualArtifactRegistry,
                new BrandManualSpecValidator(),
                meterRegistry
        );
    }

    @Autowired
    public PdfManualTools(
            PdfManualGenerator pdfManualGenerator,
            EditorialBrandManualGenerator editorialGenerator,
            BrandArtifactsGenerator artifactsGenerator,
            ManualArtifactRegistry manualArtifactRegistry,
            BrandManualSpecValidator specValidator,
            MeterRegistry meterRegistry
    ) {
        this.pdfManualGenerator = pdfManualGenerator;
        this.editorialGenerator = editorialGenerator;
        this.artifactsGenerator = artifactsGenerator;
        this.manualArtifactRegistry = manualArtifactRegistry;
        this.specValidator = specValidator != null ? specValidator : new BrandManualSpecValidator();
        this.meterRegistry = meterRegistry != null ? meterRegistry : new SimpleMeterRegistry();
    }

    @Schema(
            name = "validarEspecificacaoManual",
            description = "Valida previamente o JSON BrandManualSpec quanto ao contraste WCAG (texto/canvas/CTAs) e limites de texto para evitar cortes nas caixas A4 paisagem antes de gerar o PDF."
    )
    public Map<String, Object> validarEspecificacaoManual(
            @Schema(name = "specJson", description = "JSON estruturado do manual (BrandManualSpec) a ser validado antes da renderizacao.")
            String specJson
    ) {
        BrandManualSpec spec;
        try {
            spec = SPEC_MAPPER.readValue(specJson, BrandManualSpec.class).resolved();
        } catch (Exception ex) {
            return Map.of(
                    "status", "error",
                    "message", "JSON specJson invalido: " + ex.getMessage()
            );
        }

        ValidationReport report = specValidator.validate(spec);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("status", "success");
        result.put("brandName", spec.nomeMarca());
        result.putAll(report.toMap());
        return result;
    }

    @Schema(
            name = "gerarManualEditorial16PaginasPdf",
            description = "Gera o Manual de Identidade Visual editorial completo de 16 paginas em A4 Paisagem, junto com design-tokens.css, W3C design-tokens.tokens.json, DESIGN.md e variacoes SVG de monograma e logo horizontal (dark/light/mono)."
    )
    public Map<String, Object> gerarManualEditorial16PaginasPdf(
            @Schema(name = "specJson", description = "JSON estruturado contendo os dados da marca (nomeMarca, titular, posicionamento, tagline, dominio, email, telefone, instagram, modoPadrao ['dark'|'light'], estiloDisplay ['sans'|'serif'], raioBordaPx, bigIdea, pilaresEsteticos, diferenciacao, missao, visao, propostaValor, valores, personaPerfil, personaBadges, personaDores, personaDesejos, arquetipo, adjetivos, regrasVoz, microcopy, monogramaLetras, monogramaSvgInline, wordmarkLinhas, wordmarkDescritor, primaria, secundaria, destaqueLight, destaqueDark, accentSecundarioLight, accentSecundarioDark, bgCanvasLight, bgSurfaceLight, bgCanvasDark, bgSurfaceDark, bgCardDark, textoLight, textoDark, mutedLight, mutedDark, fonteDisplay, fonteCorpo, escalaTipografica, navLinks, heroH1, heroSubtitulo, ctaPrimario, ctaSecundario, provasHero, anatomiaHero, rotasSite, secoesHome, ogHeadline, instagramHandle, slide1Titulo, slide2Titulo, slide3Titulo, ativosVisuais).")
            String specJson,
            ToolContext toolContext
    ) {
        BrandManualSpec spec;
        try {
            spec = SPEC_MAPPER.readValue(specJson, BrandManualSpec.class).resolved();
        } catch (Exception ex) {
            return Map.of(
                    "status", "error",
                    "message", "JSON specJson invalido: " + ex.getMessage()
            );
        }

        ValidationReport validationReport = specValidator.validate(spec);
        ResolvedBrandAssets resolvedAssets = resolveVisualAssets(toolContext, spec.ativosVisuais());
        Timer.Sample sample = Timer.start(meterRegistry);
        byte[] pdfBytes = editorialGenerator.generateEditorial16PagesPdf(spec, resolvedAssets);
        sample.stop(Timer.builder("identidade.pdf.generation.duration")
                .tag("mode", "editorial_16p")
                .register(meterRegistry));
        int pageCount;
        try (PDDocument doc = Loader.loadPDF(pdfBytes)) {
            pageCount = doc.getNumberOfPages();
        } catch (Exception ex) {
            pageCount = -1;
        }

        String slug = slugify(spec.nomeMarca());
        String versionSlug = slugify(spec.versao());

        String pdfName = "manual-identidade-visual-%s-v%s.pdf".formatted(slug, versionSlug);
        String cssName = "design-tokens-%s.css".formatted(slug);
        String tokensJsonName = "design-tokens-%s.tokens.json".formatted(slug);
        String mdName = "DESIGN-%s.md".formatted(slug);
        String monoDarkName = "logo-monograma-dark-%s.svg".formatted(slug);
        String monoLightName = "logo-monograma-light-%s.svg".formatted(slug);
        String horizDarkName = "logo-horizontal-dark-%s.svg".formatted(slug);
        String horizLightName = "logo-horizontal-light-%s.svg".formatted(slug);
        String horizMonoName = "logo-horizontal-mono-%s.svg".formatted(slug);

        byte[] cssBytes = artifactsGenerator.generateDesignTokensCss(spec).getBytes(StandardCharsets.UTF_8);
        byte[] tokensJsonBytes = artifactsGenerator.generateW3cDesignTokensJson(spec).getBytes(StandardCharsets.UTF_8);
        byte[] mdBytes = artifactsGenerator.generateDesignMarkdown(spec).getBytes(StandardCharsets.UTF_8);
        byte[] monoDarkBytes = artifactsGenerator.generateMonogramSvg(spec, true).getBytes(StandardCharsets.UTF_8);
        byte[] monoLightBytes = artifactsGenerator.generateMonogramSvg(spec, false).getBytes(StandardCharsets.UTF_8);
        byte[] horizDarkBytes = artifactsGenerator.generateHorizontalLogoSvg(spec, true, null)
                .getBytes(StandardCharsets.UTF_8);
        byte[] horizLightBytes = artifactsGenerator.generateHorizontalLogoSvg(spec, false, null)
                .getBytes(StandardCharsets.UTF_8);
        byte[] horizMonoBytes = artifactsGenerator.generateHorizontalLogoSvg(spec, false, "#0F172A")
                .getBytes(StandardCharsets.UTF_8);

        GeneratedManualMetadata pdfMeta = persistArtifact(toolContext, pdfName, "application/pdf", spec, pdfBytes);
        GeneratedManualMetadata cssMeta = persistArtifact(toolContext, cssName, "text/css", spec, cssBytes);
        GeneratedManualMetadata tokensJsonMeta = persistArtifact(toolContext, tokensJsonName, "application/json", spec, tokensJsonBytes);
        GeneratedManualMetadata mdMeta = persistArtifact(toolContext, mdName, "text/markdown", spec, mdBytes);
        GeneratedManualMetadata monoDarkMeta = persistArtifact(toolContext, monoDarkName, "image/svg+xml", spec, monoDarkBytes);
        GeneratedManualMetadata monoLightMeta = persistArtifact(toolContext, monoLightName, "image/svg+xml", spec, monoLightBytes);
        GeneratedManualMetadata horizDarkMeta = persistArtifact(toolContext, horizDarkName, "image/svg+xml", spec, horizDarkBytes);
        GeneratedManualMetadata horizLightMeta = persistArtifact(toolContext, horizLightName, "image/svg+xml", spec, horizLightBytes);
        GeneratedManualMetadata horizMonoMeta = persistArtifact(toolContext, horizMonoName, "image/svg+xml", spec, horizMonoBytes);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("status", "success");
        result.put("artifactName", pdfMeta.artifactName());
        result.put("brandName", pdfMeta.brandName());
        result.put("version", pdfMeta.version());
        result.put("pageCount", pageCount);
        result.put("sizeBytes", pdfMeta.sizeBytes());
        result.put("downloadUrl", pdfMeta.downloadUrl());
        result.put("bundleDownloadUrl", ManualArtifactRegistry.buildBundleDownloadUrl(
                toolContext.sessionId(), toolContext.userId()));
        result.put("ativosVisuaisEmbutidos", resolvedAssets.countResolvedAssets());
        result.put("validacaoPreRenderizacao", validationReport.toMap());
        result.put("artefatosComplementares", List.of(
                artifactSummary(cssMeta),
                artifactSummary(tokensJsonMeta),
                artifactSummary(mdMeta),
                artifactSummary(monoDarkMeta),
                artifactSummary(monoLightMeta),
                artifactSummary(horizDarkMeta),
                artifactSummary(horizLightMeta),
                artifactSummary(horizMonoMeta)
        ));
        result.put("mensagem", "Manual editorial 16 paginas A4 Paisagem e artefatos CSS/W3C-JSON/MD/SVG gerados com sucesso.");
        return result;
    }

    private static Map<String, Object> artifactSummary(GeneratedManualMetadata meta) {
        return Map.of(
                "artifactName", meta.artifactName(),
                "downloadUrl", meta.downloadUrl(),
                "sizeBytes", meta.sizeBytes()
        );
    }

    @Schema(
            name = "renderizarPreviewPaginasPdf",
            description = "Renderiza paginas especificas de um PDF gerado como imagens PNG na sessao para inspecao visual (QA) via load_artifacts."
    )
    public Map<String, Object> renderizarPreviewPaginasPdf(
            @Schema(name = "artifactName", description = "Nome do arquivo PDF gerado na sessao")
            String artifactName,
            @Schema(name = "paginas", description = "Lista de paginas separadas por virgula (base 1), ex: '1,5,8,12,15,16'")
            String paginas,
            ToolContext toolContext
    ) {
        String sessionId = toolContext.sessionId();
        String userId = toolContext.userId();
        Optional<GeneratedManualMetadata> metaOpt = manualArtifactRegistry.find(userId, sessionId, artifactName);
        if (metaOpt.isEmpty() || !Files.exists(metaOpt.get().filePath())) {
            return Map.of("status", "error", "message", "PDF nao encontrado na sessao: " + artifactName);
        }

        List<Integer> targetPages = parsePages(paginas);
        List<Map<String, Object>> rendered = new ArrayList<>();
        try {
            byte[] pdfBytes = Files.readAllBytes(metaOpt.get().filePath());
            try (PDDocument doc = Loader.loadPDF(pdfBytes)) {
                PDFRenderer renderer = new PDFRenderer(doc);
                String base = artifactName.replaceAll("\\.pdf$", "");
                for (int pageOneBased : targetPages) {
                    if (pageOneBased < 1 || pageOneBased > doc.getNumberOfPages()) {
                        continue;
                    }
                    BufferedImage img = renderer.renderImageWithDPI(pageOneBased - 1, 110f);
                    ByteArrayOutputStream pngOut = new ByteArrayOutputStream();
                    ImageIO.write(img, "png", pngOut);
                    String pngName = "preview-%s-p%02d.png".formatted(base, pageOneBased);
                    byte[] pngBytes = pngOut.toByteArray();
                    toolContext.saveArtifact(pngName, Part.fromBytes(pngBytes, "image/png")).blockingAwait();
                    GeneratedManualMetadata pngMeta = manualArtifactRegistry.saveAndRegister(
                            userId, sessionId, pngName, metaOpt.get().brandName(), metaOpt.get().version(), pngBytes);
                    rendered.add(Map.of(
                            "page", pageOneBased,
                            "artifactName", pngName,
                            "downloadUrl", pngMeta.downloadUrl()
                    ));
                }
            }
            return Map.of(
                    "status", "success",
                    "totalRendered", rendered.size(),
                    "previews", rendered,
                    "instrucao", "Chame load_artifacts para inspecionar visualmente os PNGs gerados."
            );
        } catch (Exception ex) {
            return Map.of("status", "error", "message", "Falha ao renderizar previews PNG: " + ex.getMessage());
        }
    }

    @Schema(
            name = "gerarManualIdentidadeVisualPdf",
            description = "Gera arquivo PDF diagramado em A4 retrato a partir de HTML livre (modo legado). Prefira gerarManualEditorial16PaginasPdf para o manual editorial padrao de 16 paginas."
    )
    public Map<String, Object> gerarManualIdentidadeVisualPdf(
            @Schema(name = "nomeMarca", description = "Nome oficial da marca ou empresa para a capa e cabecalhos")
            String nomeMarca,
            @Schema(name = "subtitulo", description = "Subtitulo da capa do manual, ex: Manual de Identidade Visual e Diretrizes Web")
            String subtitulo,
            @Schema(name = "versao", description = "Versao do manual, ex: 1.0")
            String versao,
            @Schema(name = "corPrimariaHex", description = "Cor primaria da marca em hexadecimal, ex: #1B2A4A")
            String corPrimariaHex,
            @Schema(name = "corSecundariaHex", description = "Cor secundaria da marca em hexadecimal, ex: #334E68")
            String corSecundariaHex,
            @Schema(name = "corDestaqueHex", description = "Cor de destaque/CTA em hexadecimal, ex: #D97706")
            String corDestaqueHex,
            @Schema(name = "corNeutraClaraHex", description = "Cor neutra clara de apoio em hexadecimal, ex: #F8FAFC")
            String corNeutraClaraHex,
            @Schema(name = "corNeutraEscuraHex", description = "Cor neutra escura de texto em hexadecimal, ex: #0F172A")
            String corNeutraEscuraHex,
            @Schema(name = "conteudoHtmlSecoes", description = "Corpo completo em HTML semantico cobrindo todas as secoes obrigatorias da Fase 3 do manual.")
            String conteudoHtmlSecoes,
            ToolContext toolContext
    ) {
        String safeVersion = (versao == null || versao.isBlank()) ? "1.0" : versao.trim();
        Timer.Sample sample = Timer.start(meterRegistry);
        byte[] pdfBytes = pdfManualGenerator.generateManualPdf(new ManualPdfInput(
                nomeMarca,
                subtitulo,
                safeVersion,
                corPrimariaHex,
                corSecundariaHex,
                corDestaqueHex,
                corNeutraClaraHex,
                corNeutraEscuraHex,
                conteudoHtmlSecoes
        ));
        sample.stop(Timer.builder("identidade.pdf.generation.duration")
                .tag("mode", "legacy_portrait")
                .register(meterRegistry));

        String slug = slugify(nomeMarca);
        String versionSlug = slugify(safeVersion);
        String artifactName = "manual-identidade-visual-%s-v%s.pdf".formatted(slug, versionSlug);

        toolContext.saveArtifact(artifactName, Part.fromBytes(pdfBytes, "application/pdf")).blockingAwait();

        GeneratedManualMetadata metadata = manualArtifactRegistry.saveAndRegister(
                toolContext.userId(),
                toolContext.sessionId(),
                artifactName,
                nomeMarca != null && !nomeMarca.isBlank() ? nomeMarca.trim() : "Marca",
                safeVersion,
                pdfBytes
        );

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("status", "success");
        result.put("artifactName", metadata.artifactName());
        result.put("brandName", metadata.brandName());
        result.put("version", metadata.version());
        result.put("sizeBytes", metadata.sizeBytes());
        result.put("downloadUrl", metadata.downloadUrl());
        result.put("mensagem", "Manual de Identidade Visual em PDF gerado com sucesso e disponivel para download.");
        return result;
    }

    private ResolvedBrandAssets resolveVisualAssets(ToolContext toolContext, BrandVisualAssets visualAssets) {
        if (visualAssets == null || toolContext == null) {
            return ResolvedBrandAssets.EMPTY;
        }
        String logoSymDark = resolveAssetDataUri(toolContext, visualAssets.logoSimboloDark());
        String logoSymLight = resolveAssetDataUri(toolContext, visualAssets.logoSimboloLight());
        String logoHorizDark = resolveAssetDataUri(toolContext, visualAssets.logoHorizontalDark());
        String logoHorizLight = resolveAssetDataUri(toolContext, visualAssets.logoHorizontalLight());
        List<String> iconUris = new ArrayList<>();
        if (visualAssets.icones() != null) {
            for (String iconArtifact : visualAssets.icones()) {
                iconUris.add(resolveAssetDataUri(toolContext, iconArtifact));
            }
        }
        String direcaoVisual = resolveAssetDataUri(toolContext, visualAssets.direcaoVisual());
        String bannerOg = resolveAssetDataUri(toolContext, visualAssets.bannerOg());
        String socialPost = resolveAssetDataUri(toolContext, visualAssets.socialPost());
        return new ResolvedBrandAssets(
                logoSymDark, logoSymLight, logoHorizDark, logoHorizLight,
                iconUris, direcaoVisual, bannerOg, socialPost
        );
    }

    private String resolveAssetDataUri(ToolContext toolContext, String artifactName) {
        if (artifactName == null || artifactName.isBlank()) {
            return null;
        }
        String trimmed = artifactName.trim();
        Optional<GeneratedManualMetadata> registered = manualArtifactRegistry.find(
                toolContext.userId(), toolContext.sessionId(), trimmed);
        if (registered.isPresent() && Files.exists(registered.get().filePath())) {
            try {
                byte[] bytes = Files.readAllBytes(registered.get().filePath());
                return ResolvedBrandAssets.toDataUri(bytes, inferImageMimeType(trimmed));
            } catch (Exception ignored) {
            }
        }
        try {
            var loadMono = toolContext.loadArtifact(trimmed);
            if (loadMono != null) {
                Part part = loadMono.blockingGet();
                if (part != null && part.inlineData().isPresent()) {
                    Blob blob = part.inlineData().get();
                    if (blob.data().isPresent() && blob.data().get().length > 0) {
                        String mime = blob.mimeType().filter(s -> !s.isBlank()).orElse(inferImageMimeType(trimmed));
                        return ResolvedBrandAssets.toDataUri(blob.data().get(), mime);
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private static String inferImageMimeType(String filename) {
        String lower = filename == null ? "" : filename.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
            return "image/jpeg";
        }
        if (lower.endsWith(".webp")) {
            return "image/webp";
        }
        return "image/png";
    }

    private GeneratedManualMetadata persistArtifact(
            ToolContext toolContext,
            String artifactName,
            String mimeType,
            BrandManualSpec spec,
            byte[] bytes
    ) {
        toolContext.saveArtifact(artifactName, Part.fromBytes(bytes, mimeType)).blockingAwait();
        return manualArtifactRegistry.saveAndRegister(
                toolContext.userId(),
                toolContext.sessionId(),
                artifactName,
                spec.nomeMarca(),
                spec.versao(),
                bytes
        );
    }

    private static List<Integer> parsePages(String raw) {
        if (raw == null || raw.isBlank()) {
            return List.of(1, 5, 8, 12, 15, 16);
        }
        List<Integer> pages = new ArrayList<>();
        for (String part : raw.split(",")) {
            try {
                int p = Integer.parseInt(part.trim());
                if (p > 0) {
                    pages.add(p);
                }
            } catch (NumberFormatException ignored) {
            }
        }
        return pages.isEmpty() ? List.of(1, 5, 8, 12, 15, 16) : pages;
    }

    static String slugify(String value) {
        if (value == null || value.isBlank()) {
            return "marca";
        }
        String normalized = Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        return normalized.isBlank() ? "marca" : normalized;
    }
}
