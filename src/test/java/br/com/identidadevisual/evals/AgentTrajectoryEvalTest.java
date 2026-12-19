package br.com.identidadevisual.evals;

import br.com.identidadevisual.config.AdkConfig;
import br.com.identidadevisual.config.AgentProperties;
import br.com.identidadevisual.image.BrandImageGenerator;
import br.com.identidadevisual.image.BrandImagePromptBuilder;
import br.com.identidadevisual.image.GeneratedImage;
import br.com.identidadevisual.image.ImageGenerationRequest;
import br.com.identidadevisual.pdf.BrandArtifactsGenerator;
import br.com.identidadevisual.pdf.BrandManualSpecValidator;
import br.com.identidadevisual.pdf.EditorialBrandManualGenerator;
import br.com.identidadevisual.pdf.PdfManualGenerator;
import br.com.identidadevisual.service.ManualArtifactRegistry;
import br.com.identidadevisual.service.ReferenceFileRegistry;
import br.com.identidadevisual.tools.BrandImageTools;
import br.com.identidadevisual.tools.ColorAndWcagTools;
import br.com.identidadevisual.tools.PdfManualTools;
import br.com.identidadevisual.tools.ReferenceFileTools;
import br.com.identidadevisual.tools.WebsiteExtractionTools;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.adk.agents.LlmAgent;
import com.google.adk.artifacts.InMemoryArtifactService;
import com.google.adk.events.Event;
import com.google.adk.models.BaseLlm;
import com.google.adk.models.BaseLlmConnection;
import com.google.adk.models.LlmRequest;
import com.google.adk.models.LlmResponse;
import com.google.adk.runner.Runner;
import com.google.adk.sessions.InMemorySessionService;
import com.google.adk.sessions.Session;
import com.google.adk.skills.LocalSkillSource;
import com.google.adk.tools.FunctionTool;
import com.google.adk.tools.LoadArtifactsTool;
import com.google.adk.tools.skills.SkillToolset;
import com.google.genai.types.Content;
import com.google.genai.types.FunctionCall;
import com.google.genai.types.FunctionResponse;
import com.google.genai.types.Part;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.reactivex.rxjava3.core.Flowable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.ArrayDeque;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Suite de avaliacao de trajetoria do agente (ADK Evals) executada deterministicamente
 * com o Runner real do Google ADK, SkillToolset real e todas as 10 FunctionTools reais.
 */
class AgentTrajectoryEvalTest {

    @TempDir
    Path tempDir;

    private record EvalScenario(
            String id,
            String description,
            String userPrompt,
            boolean requiresPngArtifact,
            List<String> expectedTrajectory,
            String expectedFinalReplyContains
    ) {
    }

    private record ScriptedStep(String toolName, Map<String, Object> args, String finalText) {
        static ScriptedStep call(String toolName, Map<String, Object> args) {
            return new ScriptedStep(toolName, args, null);
        }

        static ScriptedStep reply(String text) {
            return new ScriptedStep(null, Map.of(), text);
        }
    }

    private static final class ScriptedEvalLlm extends BaseLlm {
        private final Queue<ScriptedStep> steps;
        private final List<LlmRequest> observedRequests = new ArrayList<>();

        ScriptedEvalLlm(List<ScriptedStep> script) {
            super("eval-scripted-gemini");
            this.steps = new ArrayDeque<>(script);
        }

        @Override
        public Flowable<LlmResponse> generateContent(LlmRequest llmRequest, boolean stream) {
            observedRequests.add(llmRequest);
            ScriptedStep step = steps.poll();
            if (step == null) {
                step = ScriptedStep.reply("Fluxo finalizado.");
            }

            Part part = step.toolName() != null
                    ? Part.fromFunctionCall(step.toolName(), step.args())
                    : Part.fromText(step.finalText());

            Content content = Content.builder()
                    .role("model")
                    .parts(List.of(part))
                    .build();

            LlmResponse response = LlmResponse.builder()
                    .content(content)
                    .turnComplete(true)
                    .build();

            return Flowable.just(response);
        }

        @Override
        public BaseLlmConnection connect(LlmRequest llmRequest) {
            throw new UnsupportedOperationException("Live connection nao utilizada em eval deterministico");
        }

        List<LlmRequest> observedRequests() {
            return observedRequests;
        }
    }

    @Test
    void shouldValidatePromptContractAndExecuteAllEvalScenariosEndToEnd() throws Exception {
        assertThat(AdkConfig.SYSTEM_INSTRUCTION)
                .contains("load_skill(skillName='identidade-visual')")
                .contains("extrairConteudoSite")
                .contains("compararSitesConcorrentes")
                .contains("extrairPaletaDeImagem")
                .contains("gerarPaletaHarmonica")
                .contains("analisarCorEContrasteWcag")
                .contains("gerarImagemMarca")
                .contains("gerarKitVisualMarca")
                .contains("validarEspecificacaoManual")
                .contains("gerarManualEditorial16PaginasPdf")
                .contains("renderizarPreviewPaginasPdf")
                .contains("load_artifacts")
                .contains("tokens.json");

        ObjectMapper mapper = new ObjectMapper();
        List<EvalScenario> scenarios;
        try (InputStream is = getClass().getResourceAsStream("/evals/identidade-visual-evalset.json")) {
            assertThat(is).isNotNull();
            scenarios = mapper.readValue(is, new TypeReference<>() {});
        }
        assertThat(scenarios).hasSize(4);

        for (EvalScenario scenario : scenarios) {
            runAndAssertScenario(scenario);
        }
    }

    private void runAndAssertScenario(EvalScenario scenario) throws Exception {
        String appName = "identidade-visual";
        String userId = "eval-user";

        AgentProperties properties = new AgentProperties(
                appName, "gemini-helium", "skills", tempDir.toString(), 5 * 1024 * 1024, 180L
        );
        InMemorySessionService sessionService = new InMemorySessionService();
        InMemoryArtifactService artifactService = new InMemoryArtifactService();
        ReferenceFileRegistry referenceFileRegistry = new ReferenceFileRegistry();
        ManualArtifactRegistry manualArtifactRegistry = new ManualArtifactRegistry(properties);

        ColorAndWcagTools colorTools = new ColorAndWcagTools(new SimpleMeterRegistry());
        ReferenceFileTools referenceTools = new ReferenceFileTools(referenceFileRegistry);
        WebsiteExtractionTools websiteTools = new WebsiteExtractionTools();
        BrandArtifactsGenerator artifactsGenerator = new BrandArtifactsGenerator();
        BrandManualSpecValidator validator = new BrandManualSpecValidator();
        PdfManualTools pdfTools = new PdfManualTools(
                new PdfManualGenerator(),
                new EditorialBrandManualGenerator(artifactsGenerator),
                artifactsGenerator,
                manualArtifactRegistry,
                validator,
                new SimpleMeterRegistry()
        );

        byte[] stubPng = createSampleLogoPng();
        BrandImageGenerator stubImageGenerator = new BrandImageGenerator() {
            @Override
            public GeneratedImage generate(ImageGenerationRequest request) {
                return new GeneratedImage(stubPng, "image/png", 48, 48, "gemini-nano-banana-3", "stub");
            }

            @Override
            public boolean isEnabled() {
                return true;
            }

            @Override
            public String modelName() {
                return "gemini-nano-banana-3";
            }
        };
        BrandImageTools brandImageTools = new BrandImageTools(
                stubImageGenerator, new BrandImagePromptBuilder(), manualArtifactRegistry
        );

        SkillToolset skillToolset = new SkillToolset(new LocalSkillSource(Path.of("skills").toAbsolutePath().normalize()));
        ScriptedEvalLlm scriptedLlm = new ScriptedEvalLlm(buildScriptForScenario(scenario.id()));

        LlmAgent agent = LlmAgent.builder()
                .name("identidade_visual_agent")
                .model(scriptedLlm)
                .instruction(AdkConfig.SYSTEM_INSTRUCTION)
                .tools(
                        skillToolset,
                        LoadArtifactsTool.INSTANCE,
                        FunctionTool.create(colorTools, "analisarCorEContrasteWcag"),
                        FunctionTool.create(colorTools, "extrairPaletaDeImagem"),
                        FunctionTool.create(colorTools, "gerarPaletaHarmonica"),
                        FunctionTool.create(referenceTools, "listarArquivosReferencia"),
                        FunctionTool.create(websiteTools, "extrairConteudoSite"),
                        FunctionTool.create(websiteTools, "compararSitesConcorrentes"),
                        FunctionTool.create(brandImageTools, "gerarImagemMarca"),
                        FunctionTool.create(brandImageTools, "gerarKitVisualMarca"),
                        FunctionTool.create(pdfTools, "validarEspecificacaoManual"),
                        FunctionTool.create(pdfTools, "gerarManualEditorial16PaginasPdf"),
                        FunctionTool.create(pdfTools, "renderizarPreviewPaginasPdf"),
                        FunctionTool.create(pdfTools, "gerarManualIdentidadeVisualPdf")
                )
                .build();

        Runner runner = new Runner(agent, appName, artifactService, sessionService);
        Session session = sessionService.createSession(appName, userId).blockingGet();

        if (scenario.requiresPngArtifact()) {
            byte[] logoPng = createSampleLogoPng();
            artifactService.saveArtifact(
                    appName, userId, session.id(), "logo-referencia.png", Part.fromBytes(logoPng, "image/png")
            ).blockingGet();
            referenceFileRegistry.register(
                    userId,
                    session.id(),
                    new ReferenceFileRegistry.ReferenceFileMetadata(
                            "logo-referencia.png",
                            "logo-referencia.png",
                            "image/png",
                            logoPng.length,
                            "Logo atual da marca",
                            Instant.now(),
                            true
                    )
            );
        }

        List<String> observedTools = new ArrayList<>();
        Map<String, Map<String, Object>> toolOutputs = new LinkedHashMap<>();
        StringBuilder finalReply = new StringBuilder();
        AtomicInteger eventCount = new AtomicInteger();

        runner.runAsync(userId, session.id(), Content.fromParts(Part.fromText(scenario.userPrompt())))
                .blockingForEach(event -> {
                    eventCount.incrementAndGet();
                    for (FunctionCall call : event.functionCalls()) {
                        call.name().ifPresent(observedTools::add);
                    }
                    extractFunctionResponses(event, toolOutputs);
                    String text = event.stringifyContent();
                    if (text != null && !text.isBlank() && event.finalResponse()) {
                        finalReply.append(text);
                    }
                });

        assertThat(eventCount.get()).isGreaterThan(0);
        assertThat(scriptedLlm.observedRequests()).isNotEmpty();
        assertThat(scriptedLlm.observedRequests().get(0).tools().keySet())
                .contains(
                        "load_skill",
                        "load_artifacts",
                        "analisarCorEContrasteWcag",
                        "extrairPaletaDeImagem",
                        "gerarPaletaHarmonica",
                        "listarArquivosReferencia",
                        "extrairConteudoSite",
                        "compararSitesConcorrentes",
                        "gerarImagemMarca",
                        "gerarKitVisualMarca",
                        "validarEspecificacaoManual",
                        "gerarManualEditorial16PaginasPdf",
                        "renderizarPreviewPaginasPdf",
                        "gerarManualIdentidadeVisualPdf"
                );

        assertThat(observedTools).containsExactlyElementsOf(scenario.expectedTrajectory());
        assertThat(finalReply.toString()).contains(scenario.expectedFinalReplyContains());

        for (Map.Entry<String, Map<String, Object>> entry : toolOutputs.entrySet()) {
            String tool = entry.getKey();
            Map<String, Object> response = entry.getValue();
            if ("load_skill".equals(tool) || "load_artifacts".equals(tool)) {
                assertThat(response).isNotEmpty();
            } else {
                assertThat(response)
                        .as("Resposta real da ferramenta %s no cenario %s", tool, scenario.id())
                        .containsEntry("status", "success");
            }
        }
    }

    private static List<ScriptedStep> buildScriptForScenario(String scenarioId) {
        return switch (scenarioId) {
            case "cenario_briefing_com_url" -> List.of(
                    ScriptedStep.call("load_skill", Map.of("name", "identidade-visual")),
                    ScriptedStep.call("gerarPaletaHarmonica", Map.of(
                            "corBaseHex", "#060D1A",
                            "esquema", "complementar",
                            "modo", "ambos"
                    )),
                    ScriptedStep.call("analisarCorEContrasteWcag", Map.of(
                            "corTextoHex", "#F8FAFC",
                            "corFundoHex", "#060D1A"
                    )),
                    ScriptedStep.reply("Alinhamento estrategico da Rocha Tech validado com WCAG AAA e escala tonal completa.")
            );
            case "cenario_logo_imagem_referencia" -> List.of(
                    ScriptedStep.call("load_skill", Map.of("name", "identidade-visual")),
                    ScriptedStep.call("listarArquivosReferencia", Map.of()),
                    ScriptedStep.call("extrairPaletaDeImagem", Map.of(
                            "artifactName", "logo-referencia.png",
                            "maxCores", 4
                    )),
                    ScriptedStep.call("gerarPaletaHarmonica", Map.of(
                            "corBaseHex", "#060D1A",
                            "esquema", "analoga",
                            "modo", "dark"
                    )),
                    ScriptedStep.reply("Paleta extraida da imagem (#060D1A dominante) e combinacao harmonica aprovada.")
            );
            case "cenario_modo_direto_manual_completo" -> {
                String specJson = """
                        {
                          "nomeMarca": "Brasa & Grao",
                          "versao": "1.0",
                          "modoPadrao": "light",
                          "primaria": "#14342B",
                          "destaqueLight": "#9E532C"
                        }
                        """;
                yield List.of(
                        ScriptedStep.call("load_skill", Map.of("name", "identidade-visual")),
                        ScriptedStep.call("validarEspecificacaoManual", Map.of("specJson", specJson)),
                        ScriptedStep.call("gerarManualEditorial16PaginasPdf", Map.of("specJson", specJson)),
                        ScriptedStep.call("renderizarPreviewPaginasPdf", Map.of(
                                "artifactName", "manual-identidade-visual-brasa-grao-v1-0.pdf",
                                "paginas", "1,5,16"
                        )),
                        ScriptedStep.call("load_artifacts", Map.of(
                                "artifactNames", List.of("preview-manual-identidade-visual-brasa-grao-v1-0-p01.png")
                        )),
                        ScriptedStep.reply("Manual editorial manual-identidade-visual-brasa-grao-v1-0.pdf (16 paginas) e Brand Kit ZIP gerados e verificados no QA visual.")
                );
            }
            case "cenario_kit_visual_nano_banana_e_manual" -> {
                String specJson = """
                        {
                          "nomeMarca": "Rocha Tech",
                          "versao": "1.0",
                          "modoPadrao": "dark",
                          "primaria": "#060D1A",
                          "destaqueDark": "#38BDF8",
                          "ativosVisuais": {
                            "logoSimboloDark": "logo-simbolo-dark-rocha-tech.png",
                            "logoSimboloLight": "logo-simbolo-light-rocha-tech.png",
                            "logoHorizontalDark": "logo-horizontal-dark-rocha-tech.png",
                            "logoHorizontalLight": "logo-horizontal-light-rocha-tech.png",
                            "icones": [
                              "icone-01-estrategia-rocha-tech.png",
                              "icone-02-seguranca-rocha-tech.png",
                              "icone-03-arquitetura-rocha-tech.png",
                              "icone-04-agenda-rocha-tech.png",
                              "icone-05-metricas-rocha-tech.png",
                              "icone-06-conexao-rocha-tech.png"
                            ],
                            "direcaoVisual": "direcao-visual-rocha-tech.png",
                            "bannerOg": "banner-og-rocha-tech.png"
                          }
                        }
                        """;
                Map<String, Object> kitArgs = new LinkedHashMap<>();
                kitArgs.put("nomeMarca", "Rocha Tech");
                kitArgs.put("bigIdea", "Engenharia de Precisao");
                kitArgs.put("conceitoSimbolo", "Monograma geometrico minimalista");
                kitArgs.put("conceitoWordmark", "Tipografia arquitetonica");
                kitArgs.put("coresHex", "#060D1A, #38BDF8, #2DD4BF");
                kitArgs.put("modoPadrao", "dark");
                kitArgs.put("estiloIcones", "lineares 1.5px");
                kitArgs.put("iconesLabelsCsv", "Estrategia, Seguranca, Arquitetura, Agenda, Metricas, Conexao");
                kitArgs.put("direcaoVisualDescricao", "Ambiente tecnico limpo");
                kitArgs.put("bannerOgDescricao", "Banner executivo dark");
                kitArgs.put("socialPostDescricao", "Capa editorial 4:5");
                kitArgs.put("referenciaArtifactName", "");
                yield List.of(
                        ScriptedStep.call("load_skill", Map.of("name", "identidade-visual")),
                        ScriptedStep.call("gerarKitVisualMarca", kitArgs),
                        ScriptedStep.call("load_artifacts", Map.of(
                                "artifactNames", List.of("logo-simbolo-dark-rocha-tech.png", "banner-og-rocha-tech.png")
                        )),
                        ScriptedStep.call("validarEspecificacaoManual", Map.of("specJson", specJson)),
                        ScriptedStep.call("gerarManualEditorial16PaginasPdf", Map.of("specJson", specJson)),
                        ScriptedStep.call("renderizarPreviewPaginasPdf", Map.of(
                                "artifactName", "manual-identidade-visual-rocha-tech-v1-0.pdf",
                                "paginas", "1,5,11,15,16"
                        )),
                        ScriptedStep.call("load_artifacts", Map.of(
                                "artifactNames", List.of("preview-manual-identidade-visual-rocha-tech-v1-0-p01.png")
                        )),
                        ScriptedStep.reply("Kit visual Nano Banana 3 e manual-identidade-visual-rocha-tech-v1-0.pdf gerados com sucesso.")
                );
            }
            default -> throw new IllegalArgumentException("Cenario desconhecido: " + scenarioId);
        };
    }

    private static void extractFunctionResponses(Event event, Map<String, Map<String, Object>> target) {
        if (event.content().isEmpty() || event.content().get().parts().isEmpty()) {
            return;
        }
        for (Part part : event.content().get().parts().get()) {
            if (part.functionResponse().isPresent()) {
                FunctionResponse fr = part.functionResponse().get();
                if (fr.name().isPresent() && fr.response().isPresent()) {
                    target.put(fr.name().get(), fr.response().get());
                }
            }
        }
    }

    private static byte[] createSampleLogoPng() throws Exception {
        BufferedImage img = new BufferedImage(48, 48, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(0x06, 0x0D, 0x1A));
        g.fillRect(0, 0, 32, 48);
        g.setColor(new Color(0x38, 0xBD, 0xF8));
        g.fillRect(32, 0, 16, 48);
        g.dispose();

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "png", out);
        return out.toByteArray();
    }
}
