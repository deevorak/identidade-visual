package br.com.identidadevisual.tools;

import br.com.identidadevisual.image.BrandAssetType;
import br.com.identidadevisual.image.BrandImageGenerator;
import br.com.identidadevisual.image.BrandImagePromptBuilder;
import br.com.identidadevisual.image.BrandImagePromptBuilder.PromptContext;
import br.com.identidadevisual.image.GeneratedImage;
import br.com.identidadevisual.image.ImageGenerationRequest;
import br.com.identidadevisual.service.ManualArtifactRegistry;
import br.com.identidadevisual.service.ManualArtifactRegistry.GeneratedManualMetadata;
import com.google.adk.tools.Annotations.Schema;
import com.google.adk.tools.ToolContext;
import com.google.genai.types.Blob;
import com.google.genai.types.Part;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Ferramentas Google ADK para geracao de logotipos, icones, banners, posts sociais
 * e referencias fotograficas usando o modelo Nano Banana 3 (gemini-nano-banana-3).
 */
@Component
public class BrandImageTools {

    private static final Logger log = LoggerFactory.getLogger(BrandImageTools.class);
    private static final List<String> DEFAULT_ICON_LABELS = List.of(
            "Estrategia", "Seguranca", "Arquitetura", "Agenda", "Metricas", "Conexao"
    );

    private final BrandImageGenerator imageGenerator;
    private final BrandImagePromptBuilder promptBuilder;
    private final ManualArtifactRegistry manualArtifactRegistry;
    private final MeterRegistry meterRegistry;

    public BrandImageTools(
            BrandImageGenerator imageGenerator,
            BrandImagePromptBuilder promptBuilder,
            ManualArtifactRegistry manualArtifactRegistry
    ) {
        this(imageGenerator, promptBuilder, manualArtifactRegistry, new SimpleMeterRegistry());
    }

    @Autowired
    public BrandImageTools(
            BrandImageGenerator imageGenerator,
            BrandImagePromptBuilder promptBuilder,
            ManualArtifactRegistry manualArtifactRegistry,
            MeterRegistry meterRegistry
    ) {
        this.imageGenerator = imageGenerator;
        this.promptBuilder = promptBuilder;
        this.manualArtifactRegistry = manualArtifactRegistry;
        this.meterRegistry = meterRegistry != null ? meterRegistry : new SimpleMeterRegistry();
    }

    private record LoadedReference(byte[] bytes, String mimeType) {
    }

    private record AssetTaskSpec(
            String key,
            int iconIndex,
            BrandAssetType assetType,
            String artifactName,
            String prompt,
            String aspectRatio,
            LoadedReference reference
    ) {
    }

    private record AssetTaskResult(
            AssetTaskSpec spec,
            GeneratedImage image,
            GeneratedManualMetadata metadata,
            String errorMessage
    ) {
        boolean isSuccess() {
            return image != null && metadata != null && errorMessage == null;
        }
    }

    @Schema(
            name = "gerarImagemMarca",
            description = "Gera um ativo visual individual de alta qualidade (logotipo simbolo, logotipo horizontal, icone, banner OpenGraph/Hero, post social 4:5 ou direcao visual) usando o modelo Nano Banana 3. Salva o PNG na sessao para inspecao visual (load_artifacts), inclusao no Brand Kit ZIP e incorporacao no Manual PDF."
    )
    public Map<String, Object> gerarImagemMarca(
            @Schema(name = "tipoAtivo", description = "Tipo de ativo: logo_simbolo_dark, logo_simbolo_light, logo_horizontal_dark, logo_horizontal_light, icone, banner_og, banner_hero, social_post ou direcao_visual.")
            String tipoAtivo,
            @Schema(name = "nomeMarca", description = "Nome oficial da marca.")
            String nomeMarca,
            @Schema(name = "descricaoVisual", description = "Briefing detalhado de direcao de arte para a imagem desejada.")
            String descricaoVisual,
            @Schema(name = "coresHex", optional = true, description = "Cores oficiais da paleta em hexadecimal, ex: '#060D1A, #38BDF8, #2DD4BF'.")
            String coresHex,
            @Schema(name = "fundo", optional = true, description = "Modo de fundo desejado: dark, light ou transparente.")
            String fundo,
            @Schema(name = "proporcao", optional = true, description = "Proporcao opcional (ex: 1:1, 16:9, 4:5). Se vazio usa o padrao do tipoAtivo.")
            String proporcao,
            @Schema(name = "resolucao", optional = true, description = "Resolucao opcional: 1K, 2K ou 4K. Se vazio usa o padrao configurado.")
            String resolucao,
            @Schema(name = "rotuloAtivo", optional = true, description = "Rotulo opcional para nomear o arquivo (ex: 'seguranca' para um icone especifico).")
            String rotuloAtivo,
            @Schema(name = "referenciaArtifactName", optional = true, description = "Nome opcional de uma imagem ja salva na sessao para evoluir ou manter consistencia visual (ex: logo atual do cliente ou simbolo recem-gerado).")
            String referenciaArtifactName,
            ToolContext toolContext
    ) {
        if (!imageGenerator.isEnabled()) {
            return Map.of(
                    "status", "disabled",
                    "model", imageGenerator.modelName(),
                    "fallbackDisponivel", true,
                    "message", "Geracao de imagens esta desabilitada (app.image.enabled=false). Prossiga utilizando o fallback vetorial SVG."
            );
        }

        BrandAssetType assetType;
        try {
            assetType = BrandAssetType.fromCode(tipoAtivo);
        } catch (IllegalArgumentException ex) {
            return Map.of("status", "error", "message", ex.getMessage());
        }

        LoadedReference reference = loadReferenceFromSession(toolContext, referenciaArtifactName);
        String prompt = promptBuilder.build(new PromptContext(
                assetType,
                nomeMarca,
                descricaoVisual,
                coresHex,
                fundo,
                null,
                null,
                null,
                reference != null
        ));

        String artifactName = buildArtifactName(assetType, nomeMarca, rotuloAtivo, -1);
        try {
            GeneratedImage image = imageGenerator.generate(new ImageGenerationRequest(
                    assetType,
                    nomeMarca,
                    prompt,
                    proporcao,
                    resolucao,
                    reference != null ? reference.bytes() : null,
                    reference != null ? reference.mimeType() : null
            ));
            GeneratedManualMetadata metadata = persistImage(toolContext, artifactName, nomeMarca, image);
            meterRegistry.counter("identidade.image.assets.generated", "assetType", assetType.code()).increment();

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("status", "success");
            result.put("artifactName", metadata.artifactName());
            result.put("assetType", assetType.code());
            result.put("model", image.modelUsed());
            result.put("mimeType", image.mimeType());
            result.put("width", image.width());
            result.put("height", image.height());
            result.put("sizeBytes", metadata.sizeBytes());
            result.put("downloadUrl", metadata.downloadUrl());
            if (image.textNotes() != null && !image.textNotes().isBlank()) {
                result.put("notasModelo", image.textNotes());
            }
            result.put("instrucao", "Chame load_artifacts para inspecionar visualmente o PNG gerado e referencie o artifactName em ativosVisuais ao gerar o Manual PDF.");
            return result;
        } catch (Exception ex) {
            log.warn("Falha ao gerar imagem {} para marca {}: {}", assetType.code(), nomeMarca, ex.getMessage());
            return Map.of(
                    "status", "error",
                    "assetType", assetType.code(),
                    "model", imageGenerator.modelName(),
                    "fallbackDisponivel", true,
                    "message", ex.getMessage() != null ? ex.getMessage() : "Falha desconhecida ao gerar imagem."
            );
        }
    }

    @Schema(
            name = "gerarKitVisualMarca",
            description = "Gera o kit visual completo da marca com consistencia via Nano Banana 3: primeiro o simbolo ancora dark, e depois em paralelo o simbolo light, logotipos horizontais (dark/light), 6 icones PNG individuais (Pagina 11), imagem de direcao visual (Pagina 11), banner OpenGraph 16:9 (Pagina 15) e post social 4:5 opcional. Retorna o objeto ativosVisuais pronto para incluir no specJson do Manual Editorial 16 paginas."
    )
    public Map<String, Object> gerarKitVisualMarca(
            @Schema(name = "nomeMarca", description = "Nome oficial da marca.")
            String nomeMarca,
            @Schema(name = "bigIdea", description = "Big Idea / conceito estrategico visual da marca.")
            String bigIdea,
            @Schema(name = "conceitoSimbolo", description = "Descricao artistica detalhada do simbolo/monograma.")
            String conceitoSimbolo,
            @Schema(name = "conceitoWordmark", description = "Descricao tipografica e de estilo para o logotipo horizontal.")
            String conceitoWordmark,
            @Schema(name = "coresHex", description = "Paleta oficial HEX, ex: 'primaria=#060D1A, secundaria=#334155, destaqueLight=#0284C7, destaqueDark=#38BDF8, bgLight=#F8FAFC, bgDark=#060D1A'.")
            String coresHex,
            @Schema(name = "modoPadrao", description = "Modo padrao da marca: dark ou light.")
            String modoPadrao,
            @Schema(name = "estiloIcones", description = "Estilo dos icones lineares/geometricos (ex: 'lineares minimalistas 1.5px, cantos 0px').")
            String estiloIcones,
            @Schema(name = "iconesLabelsCsv", description = "Lista de ate 6 rotulos de icones separados por virgula para a Pagina 11 (ex: 'Estrategia, Seguranca, Arquitetura, Agenda, Metricas, Conexao').")
            String iconesLabelsCsv,
            @Schema(name = "direcaoVisualDescricao", description = "Descricao da imagem de direcao fotografica/visual editorial para a Pagina 11.")
            String direcaoVisualDescricao,
            @Schema(name = "bannerOgDescricao", description = "Descricao do banner OpenGraph / LinkedIn 16:9 para a Pagina 15.")
            String bannerOgDescricao,
            @Schema(name = "socialPostDescricao", optional = true, description = "Descricao opcional de arte editorial 4:5 (Instagram) para a Pagina 15.")
            String socialPostDescricao,
            @Schema(name = "referenciaArtifactName", optional = true, description = "Nome opcional de logo/moodboard existente do cliente salvo na sessao.")
            String referenciaArtifactName,
            ToolContext toolContext
    ) {
        if (!imageGenerator.isEnabled()) {
            return Map.of(
                    "status", "disabled",
                    "model", imageGenerator.modelName(),
                    "fallbackDisponivel", true,
                    "message", "Geracao de imagens esta desabilitada (app.image.enabled=false). Prossiga utilizando os SVGs padrao."
            );
        }

        String safeBrand = (nomeMarca == null || nomeMarca.isBlank()) ? "Marca" : nomeMarca.trim();
        String safeBigIdea = (bigIdea == null || bigIdea.isBlank()) ? "Identidade Estruturada" : bigIdea.trim();
        String safeSymbolConcept = (conceitoSimbolo == null || conceitoSimbolo.isBlank())
                ? "Minimal geometric monogram symbol embodying " + safeBigIdea
                : conceitoSimbolo.trim();
        String safeWordmarkConcept = (conceitoWordmark == null || conceitoWordmark.isBlank())
                ? "Clean contemporary wordmark paired with the brand symbol, embodying " + safeBigIdea
                : conceitoWordmark.trim();
        String safeIconStyle = (estiloIcones == null || estiloIcones.isBlank())
                ? "minimalist uniform-stroke geometric icons"
                : estiloIcones.trim();
        String safeVisualDesc = (direcaoVisualDescricao == null || direcaoVisualDescricao.isBlank())
                ? "Authentic editorial brand photography aligned with " + safeBigIdea + ", refined lighting, clean composition with breathing room."
                : direcaoVisualDescricao.trim();
        String safeBannerDesc = (bannerOgDescricao == null || bannerOgDescricao.isBlank())
                ? "Clean executive OpenGraph banner expressing " + safeBigIdea + " with balanced negative space and disciplined brand accents."
                : bannerOgDescricao.trim();
        String bgDefault = "light".equalsIgnoreCase(modoPadrao) ? "light" : "dark";

        LoadedReference initialRef = loadReferenceFromSession(toolContext, referenciaArtifactName);
        List<String> iconLabels = parseIconLabels(iconesLabelsCsv);

        // Etapa 1: gerar simbolo ancora (dark) de forma sequencial para garantir consistencia visual
        AssetTaskSpec anchorSpec = new AssetTaskSpec(
                "logoSimboloDark",
                -1,
                BrandAssetType.LOGO_SYMBOL_DARK,
                buildArtifactName(BrandAssetType.LOGO_SYMBOL_DARK, safeBrand, null, -1),
                promptBuilder.build(new PromptContext(
                        BrandAssetType.LOGO_SYMBOL_DARK,
                        safeBrand,
                        safeSymbolConcept,
                        coresHex,
                        "dark",
                        null,
                        "Big Idea: " + safeBigIdea,
                        null,
                        initialRef != null
                )),
                BrandAssetType.LOGO_SYMBOL_DARK.defaultAspectRatio(),
                initialRef
        );

        AssetTaskResult anchorResult = executeTask(anchorSpec, safeBrand, toolContext);
        LoadedReference logoRef = anchorResult.isSuccess()
                ? new LoadedReference(anchorResult.image().bytes(), anchorResult.image().mimeType())
                : initialRef;

        // Etapa 2: gerar em paralelo variacoes de logo, 6 icones individuais, direcao visual, banner OG e post social opcional
        List<AssetTaskSpec> parallelSpecs = new ArrayList<>();

        parallelSpecs.add(new AssetTaskSpec(
                "logoSimboloLight",
                -1,
                BrandAssetType.LOGO_SYMBOL_LIGHT,
                buildArtifactName(BrandAssetType.LOGO_SYMBOL_LIGHT, safeBrand, null, -1),
                promptBuilder.build(new PromptContext(
                        BrandAssetType.LOGO_SYMBOL_LIGHT,
                        safeBrand,
                        safeSymbolConcept,
                        coresHex,
                        "light",
                        null,
                        "Light mode counterpart matching the exact dark symbol. Big Idea: " + safeBigIdea,
                        null,
                        logoRef != null
                )),
                BrandAssetType.LOGO_SYMBOL_LIGHT.defaultAspectRatio(),
                logoRef
        ));

        parallelSpecs.add(new AssetTaskSpec(
                "logoHorizontalDark",
                -1,
                BrandAssetType.LOGO_HORIZONTAL_DARK,
                buildArtifactName(BrandAssetType.LOGO_HORIZONTAL_DARK, safeBrand, null, -1),
                promptBuilder.build(new PromptContext(
                        BrandAssetType.LOGO_HORIZONTAL_DARK,
                        safeBrand,
                        safeWordmarkConcept,
                        coresHex,
                        "dark",
                        null,
                        "Primary dark horizontal lockup. Big Idea: " + safeBigIdea,
                        null,
                        logoRef != null
                )),
                BrandAssetType.LOGO_HORIZONTAL_DARK.defaultAspectRatio(),
                logoRef
        ));

        parallelSpecs.add(new AssetTaskSpec(
                "logoHorizontalLight",
                -1,
                BrandAssetType.LOGO_HORIZONTAL_LIGHT,
                buildArtifactName(BrandAssetType.LOGO_HORIZONTAL_LIGHT, safeBrand, null, -1),
                promptBuilder.build(new PromptContext(
                        BrandAssetType.LOGO_HORIZONTAL_LIGHT,
                        safeBrand,
                        safeWordmarkConcept,
                        coresHex,
                        "light",
                        null,
                        "Primary light horizontal lockup. Big Idea: " + safeBigIdea,
                        null,
                        logoRef != null
                )),
                BrandAssetType.LOGO_HORIZONTAL_LIGHT.defaultAspectRatio(),
                logoRef
        ));

        for (int i = 0; i < iconLabels.size(); i++) {
            String label = iconLabels.get(i);
            parallelSpecs.add(new AssetTaskSpec(
                    "icone_" + (i + 1),
                    i,
                    BrandAssetType.ICON,
                    buildArtifactName(BrandAssetType.ICON, safeBrand, label, i + 1),
                    promptBuilder.build(new PromptContext(
                            BrandAssetType.ICON,
                            safeBrand,
                            label + " — " + safeIconStyle,
                            coresHex,
                            bgDefault,
                            null,
                            "Part of a cohesive 6-icon brand set. Big Idea: " + safeBigIdea,
                            "no text, no letters, no inconsistent stroke weight",
                            false
                    )),
                    BrandAssetType.ICON.defaultAspectRatio(),
                    null
            ));
        }

        parallelSpecs.add(new AssetTaskSpec(
                "direcaoVisual",
                -1,
                BrandAssetType.BRAND_VISUAL,
                buildArtifactName(BrandAssetType.BRAND_VISUAL, safeBrand, null, -1),
                promptBuilder.build(new PromptContext(
                        BrandAssetType.BRAND_VISUAL,
                        safeBrand,
                        safeVisualDesc,
                        coresHex,
                        bgDefault,
                        null,
                        "Big Idea: " + safeBigIdea,
                        "cheesy stock poses, neon holograms, glowing 3D robots, text overlays",
                        false
                )),
                BrandAssetType.BRAND_VISUAL.defaultAspectRatio(),
                null
        ));

        parallelSpecs.add(new AssetTaskSpec(
                "bannerOg",
                -1,
                BrandAssetType.BANNER_OG,
                buildArtifactName(BrandAssetType.BANNER_OG, safeBrand, null, -1),
                promptBuilder.build(new PromptContext(
                        BrandAssetType.BANNER_OG,
                        safeBrand,
                        safeBannerDesc,
                        coresHex,
                        bgDefault,
                        null,
                        "OpenGraph 1200x630 / LinkedIn share banner. Big Idea: " + safeBigIdea,
                        null,
                        logoRef != null
                )),
                BrandAssetType.BANNER_OG.defaultAspectRatio(),
                logoRef
        ));

        if (socialPostDescricao != null && !socialPostDescricao.isBlank()) {
            parallelSpecs.add(new AssetTaskSpec(
                    "socialPost",
                    -1,
                    BrandAssetType.SOCIAL_POST,
                    buildArtifactName(BrandAssetType.SOCIAL_POST, safeBrand, null, -1),
                    promptBuilder.build(new PromptContext(
                            BrandAssetType.SOCIAL_POST,
                            safeBrand,
                            socialPostDescricao.trim(),
                            coresHex,
                            bgDefault,
                            null,
                            "Instagram 4:5 editorial post visual. Big Idea: " + safeBigIdea,
                            null,
                            logoRef != null
                    )),
                    BrandAssetType.SOCIAL_POST.defaultAspectRatio(),
                    logoRef
            ));
        }

        List<AssetTaskResult> parallelResults;
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<CompletableFuture<AssetTaskResult>> futures = parallelSpecs.stream()
                    .map(spec -> CompletableFuture.supplyAsync(
                            () -> executeTask(spec, safeBrand, toolContext),
                            executor
                    ))
                    .toList();
            parallelResults = futures.stream().map(CompletableFuture::join).toList();
        }

        List<AssetTaskResult> allResults = new ArrayList<>();
        allResults.add(anchorResult);
        allResults.addAll(parallelResults);

        Map<String, Object> ativosVisuais = new LinkedHashMap<>();
        String[] iconSlots = new String[iconLabels.size()];
        List<Map<String, Object>> generatedSummaries = new ArrayList<>();
        List<Map<String, Object>> failures = new ArrayList<>();

        for (AssetTaskResult r : allResults) {
            if (r.isSuccess()) {
                generatedSummaries.add(Map.of(
                        "artifactName", r.metadata().artifactName(),
                        "assetType", r.spec().assetType().code(),
                        "width", r.image().width(),
                        "height", r.image().height(),
                        "sizeBytes", r.metadata().sizeBytes(),
                        "downloadUrl", r.metadata().downloadUrl()
                ));
                if (r.spec().iconIndex() >= 0) {
                    iconSlots[r.spec().iconIndex()] = r.metadata().artifactName();
                } else {
                    ativosVisuais.put(r.spec().key(), r.metadata().artifactName());
                }
            } else {
                failures.add(Map.of(
                        "key", r.spec().key(),
                        "assetType", r.spec().assetType().code(),
                        "artifactName", r.spec().artifactName(),
                        "message", r.errorMessage() != null ? r.errorMessage() : "Falha na geracao"
                ));
            }
        }

        List<String> iconArtifactNames = new ArrayList<>();
        for (String slot : iconSlots) {
            iconArtifactNames.add(slot);
        }
        ativosVisuais.put("icones", iconArtifactNames);

        int successCount = generatedSummaries.size();
        int totalCount = allResults.size();
        String status = successCount == 0
                ? "error"
                : (failures.isEmpty() ? "success" : "partial");

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("status", status);
        response.put("model", imageGenerator.modelName());
        response.put("totalSolicitado", totalCount);
        response.put("totalGerado", successCount);
        response.put("ativosVisuais", ativosVisuais);
        response.put("artefatosGerados", generatedSummaries);
        if (!failures.isEmpty()) {
            response.put("falhas", failures);
        }
        response.put("instrucao", "Inspecione visualmente os principais ativos com load_artifacts e inclua o objeto 'ativosVisuais' dentro do specJson enviado para gerarManualEditorial16PaginasPdf.");
        return response;
    }

    private AssetTaskResult executeTask(AssetTaskSpec spec, String brandName, ToolContext toolContext) {
        try {
            GeneratedImage image = imageGenerator.generate(new ImageGenerationRequest(
                    spec.assetType(),
                    brandName,
                    spec.prompt(),
                    spec.aspectRatio(),
                    null,
                    spec.reference() != null ? spec.reference().bytes() : null,
                    spec.reference() != null ? spec.reference().mimeType() : null
            ));
            GeneratedManualMetadata meta = persistImage(toolContext, spec.artifactName(), brandName, image);
            meterRegistry.counter("identidade.image.assets.generated", "assetType", spec.assetType().code()).increment();
            return new AssetTaskResult(spec, image, meta, null);
        } catch (Exception ex) {
            log.warn("Falha ao gerar ativo {} ({}): {}", spec.artifactName(), spec.assetType().code(), ex.getMessage());
            return new AssetTaskResult(spec, null, null, ex.getMessage());
        }
    }

    private GeneratedManualMetadata persistImage(
            ToolContext toolContext,
            String artifactName,
            String brandName,
            GeneratedImage image
    ) {
        toolContext.saveArtifact(artifactName, Part.fromBytes(image.bytes(), image.mimeType())).blockingAwait();
        return manualArtifactRegistry.saveAndRegister(
                toolContext.userId(),
                toolContext.sessionId(),
                artifactName,
                brandName != null && !brandName.isBlank() ? brandName.trim() : "Marca",
                "1.0",
                image.bytes()
        );
    }

    private LoadedReference loadReferenceFromSession(ToolContext toolContext, String artifactName) {
        if (artifactName == null || artifactName.isBlank()) {
            return null;
        }
        String trimmed = artifactName.trim();
        Optional<GeneratedManualMetadata> registered = manualArtifactRegistry.find(
                toolContext.userId(), toolContext.sessionId(), trimmed);
        if (registered.isPresent() && Files.exists(registered.get().filePath())) {
            try {
                byte[] bytes = Files.readAllBytes(registered.get().filePath());
                return new LoadedReference(bytes, inferImageMimeType(trimmed));
            } catch (Exception ignored) {
            }
        }
        try {
            Part part = toolContext.loadArtifact(trimmed).blockingGet();
            if (part != null && part.inlineData().isPresent()) {
                Blob blob = part.inlineData().get();
                if (blob.data().isPresent() && blob.data().get().length > 0) {
                    String mime = blob.mimeType().filter(s -> !s.isBlank()).orElse(inferImageMimeType(trimmed));
                    return new LoadedReference(blob.data().get(), mime);
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    static List<String> parseIconLabels(String rawCsv) {
        if (rawCsv == null || rawCsv.isBlank()) {
            return DEFAULT_ICON_LABELS;
        }
        List<String> parsed = new ArrayList<>();
        for (String item : rawCsv.split(",")) {
            String trimmed = item.trim();
            if (!trimmed.isEmpty()) {
                parsed.add(trimmed);
            }
            if (parsed.size() >= 6) {
                break;
            }
        }
        if (parsed.isEmpty()) {
            return DEFAULT_ICON_LABELS;
        }
        return parsed;
    }

    static String buildArtifactName(BrandAssetType assetType, String brandName, String label, int index) {
        String brandSlug = slugify(brandName);
        if (assetType == BrandAssetType.ICON) {
            String labelSlug = (label == null || label.isBlank()) ? "item" : slugify(label);
            if (index > 0) {
                return "icone-%02d-%s-%s.png".formatted(index, labelSlug, brandSlug);
            }
            return "icone-%s-%s.png".formatted(labelSlug, brandSlug);
        }
        if (label != null && !label.isBlank()) {
            return "%s-%s-%s.png".formatted(assetType.filePrefix(), slugify(label), brandSlug);
        }
        return "%s-%s.png".formatted(assetType.filePrefix(), brandSlug);
    }

    private static String inferImageMimeType(String filename) {
        String lower = filename == null ? "" : filename.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
            return "image/jpeg";
        }
        if (lower.endsWith(".webp")) {
            return "image/webp";
        }
        if (lower.endsWith(".gif")) {
            return "image/gif";
        }
        return "image/png";
    }

    private static String slugify(String value) {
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
