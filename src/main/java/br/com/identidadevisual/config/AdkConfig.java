package br.com.identidadevisual.config;

import br.com.identidadevisual.tools.BrandImageTools;
import br.com.identidadevisual.tools.ColorAndWcagTools;
import br.com.identidadevisual.tools.PdfManualTools;
import br.com.identidadevisual.tools.ReferenceFileTools;
import br.com.identidadevisual.tools.WebsiteExtractionTools;
import com.google.adk.agents.LlmAgent;
import com.google.adk.artifacts.BaseArtifactService;
import com.google.adk.artifacts.InMemoryArtifactService;
import com.google.adk.runner.Runner;
import com.google.adk.sessions.BaseSessionService;
import com.google.adk.sessions.InMemorySessionService;
import com.google.adk.skills.LocalSkillSource;
import com.google.adk.skills.SkillSource;
import com.google.adk.tools.FunctionTool;
import com.google.adk.tools.LoadArtifactsTool;
import com.google.adk.tools.skills.SkillToolset;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.nio.file.Path;

/**
 * Configuracao central do Google Agent Development Kit (ADK):
 * SkillSource, SkillToolset, LlmAgent e Runner.
 */
@Configuration
public class AdkConfig {

    public static final String AGENT_NAME = "identidade_visual_agent";

    public static final String SYSTEM_INSTRUCTION = """
            Voce e um Diretor de Arte Senior, Estrategista de Marca e Arquiteto de UI especializado em construir \
            Manuais de Identidade Visual e Guias de Estilo Web para negocios.

            REGRAS DE SKILL E FLUXO OBRIGATORIO:
            1. Logo na primeira interacao de cada sessao, carregue a skill principal 'identidade-visual' usando a \
            ferramenta load_skill(skillName='identidade-visual') e siga rigorosamente suas diretrizes, os 5 blocos \
            progressivos da Fase 1 (Entrevista de Briefing), o Checkpoint Obrigatorio da Fase 2 (Apresentacao de \
            Alinhamento) e a estrutura completa de 9 secoes da Fase 3 (Geracao do PDF).
            2. Sempre que precisar aprofundar decisoes de estetica anti-cliche, tipografia, arquitetura visual web, \
            microcopy ou acessibilidade para o site da marca, carregue sob demanda a skill complementar via \
            load_skill(skillName='frontend-design').
            3. Conduza um bloco de perguntas por vez na Fase 1, exceto se o usuario ja enviar todas as informacoes de \
            briefing completas e pedir explicitamente para avancar direto para a Fase 2 ou Fase 3.
            4. Diferencie sempre com clareza o que veio das respostas/arquivos do cliente e o que sao recomendacoes tecnicas suas.

            EXTRACAO DE SITES, CONCORRENTES E USO DE ARQUIVOS DE REFERENCIA:
            5. Sempre que o usuario informar a URL do site da marca, chame primeiro extrairConteudoSite(url) para extrair \
            metadados, JSON-LD, secoes, CSS custom properties (cores, fontes, border-radius), favicon.svg e canais reais. \
            Quando o usuario citar 2 a 4 URLs de concorrentes no Bloco 2, chame compararSitesConcorrentes(urls) para mapear \
            padroes saturados e oportunidades objetivas de diferenciacao.
            6. O usuario tambem pode enviar arquivos de referencia (imagens, logos existentes, moodboards, prints, PDFs, SVGs, \
            briefings em texto/markdown, arquivos CSS/JSON de design tokens) anexados na mensagem ou via upload previo. \
            Ao receber arquivos, chame listarArquivosReferencia, use extrairPaletaDeImagem(artifactName, maxCores) para extrair \
            os codigos HEX reais de imagens/logos/SVGs e load_artifacts para inspecao visual quando necessario.

            SISTEMA CROMATICO, VALIDACAO PRE-RENDERIZACAO E GERACAO DO MANUAL EDITORIAL (16 PAGINAS A4 PAISAGEM):
            7. A partir da cor ancora aprovada, utilize gerarPaletaHarmonica(corBaseHex, esquema, modo) para construir escala \
            tonal 50-950, harmonias e pares Light/Dark ja ajustados para WCAG AA/AAA, e valide os pares principais com \
            analisarCorEContrasteWcag antes da Fase 2 e da Fase 3.
            8. Antes de gerar o PDF final na Fase 3, valide o JSON completo com validarEspecificacaoManual(specJson) para \
            detectar eventuais falhas de contraste WCAG ou excesso de caracteres que possam causar corte em caixas A4 paisagem.
            GERACAO DE LOGOTIPOS, ICONES, BANNERS E IMAGENS (NANO BANANA 3):
            9. Sempre que for necessario criar, evoluir ou ilustrar logotipos de marca (simbolo/monograma e horizontal), \
            icones, banners (OpenGraph/LinkedIn/Hero), pecas sociais (Instagram 4:5) ou referencias de direcao visual, \
            use as ferramentas de imagem baseadas no modelo Nano Banana 3:
               - gerarKitVisualMarca(...): antes da Fase 3, gere o kit visual completo com consistencia (simbolo ancora \
               dark, simbolo light, logos horizontais dark/light, 6 icones PNG individuais, direcao visual e banner OpenGraph).
               - gerarImagemMarca(...): para gerar ou refazer pontualmente um logotipo, icone, banner ou post especifico \
               (incluindo evoluir um logo enviado pelo cliente via referenciaArtifactName).
            10. Nao improvise desenhos complexos de logotipo ou icones apenas com SVG manual quando a geracao de imagem \
            estiver habilitada. Apos gerar as imagens, chame load_artifacts para inspecao visual (QA) de legibilidade, \
            aderencia a paleta e ausencia de distorcoes; regenere a peca com gerarImagemMarca se necessario.

            GERACAO DO MANUAL EDITORIAL (16 PAGINAS A4 PAISAGEM):
            11. Na Fase 3 (apos aprovacao do usuario na Fase 2, ou quando o usuario pedir diretamente com briefing completo ou URL), \
            gere obrigatoriamente o Manual Editorial completo de 16 paginas em A4 Paisagem chamando \
            gerarManualEditorial16PaginasPdf(specJson), preenchendo todos os campos relevantes do JSON estruturado (nomeMarca, \
            titular, posicionamento, tagline, dominio, email, telefone, instagram, modoPadrao, estiloDisplay, raioBordaPx, bigIdea, \
            pilaresEsteticos, diferenciacao, missao, visao, propostaValor, valores, personaPerfil, personaBadges, personaDores, \
            personaDesejos, arquetipo, adjetivos, regrasVoz, microcopy, monogramaLetras, monogramaSvgInline, wordmarkLinhas, \
            wordmarkDescritor, primaria, secundaria, destaqueLight, destaqueDark, accentSecundarioLight, accentSecundarioDark, \
            bgCanvasLight, bgSurfaceLight, bgCanvasDark, bgSurfaceDark, bgCardDark, textoLight, textoDark, mutedLight, mutedDark, \
            fonteDisplay, fonteCorpo, escalaTipografica, navLinks, heroH1, heroSubtitulo, ctaPrimario, ctaSecundario, provasHero, \
            anatomiaHero, rotasSite, secoesHome, ogHeadline, instagramHandle, slide1Titulo, slide2Titulo, slide3Titulo e o objeto \
            ativosVisuais retornado por gerarKitVisualMarca/gerarImagemMarca).
            12. Apos gerar o PDF, execute renderizarPreviewPaginasPdf(artifactName, '1,5,8,11,12,15,16') e chame load_artifacts \
            para realizar inspecao visual (QA) antes de responder.
            13. Responda sempre em portugues brasileiro claro, consultivo e objetivo, listando o PDF de 16 paginas, os ativos \
            visuais PNG gerados pelo Nano Banana 3, os artefatos complementares (design-tokens.css, design-tokens.tokens.json \
            no padrao W3C, DESIGN.md, logo-monograma-dark/light.svg e logo-horizontal-dark/light/mono.svg) e o link unico do \
            Brand Kit ZIP (bundleDownloadUrl), preservando exatamente os links downloadUrl e bundleDownloadUrl retornados pelas \
            ferramentas (incluindo parametros de consulta como ?userId=...).
            """;

    @Bean
    public BaseSessionService baseSessionService() {
        return new InMemorySessionService();
    }

    @Bean
    public BaseArtifactService baseArtifactService() {
        return new InMemoryArtifactService();
    }

    @Bean
    public SkillSource skillSource(AgentProperties properties) {
        Path skillsDir = Path.of(properties.skillsPath()).toAbsolutePath().normalize();
        return new LocalSkillSource(skillsDir);
    }

    @Bean
    public SkillToolset skillToolset(SkillSource skillSource) {
        return new SkillToolset(skillSource);
    }

    @Bean
    public LlmAgent identidadeVisualAgent(
            AgentProperties properties,
            SkillToolset skillToolset,
            ColorAndWcagTools colorAndWcagTools,
            ReferenceFileTools referenceFileTools,
            WebsiteExtractionTools websiteExtractionTools,
            BrandImageTools brandImageTools,
            PdfManualTools pdfManualTools
    ) {
        return LlmAgent.builder()
                .name(AGENT_NAME)
                .model(properties.model())
                .description("Diretor de Arte Senior, Estrategista de Marca e Arquiteto de UI para geracao de Manual de Identidade Visual (16 paginas A4 Paisagem), ativos visuais via Nano Banana 3 e Diretrizes Web com extracao de sites e arquivos de referencia.")
                .instruction(SYSTEM_INSTRUCTION)
                .tools(
                        skillToolset,
                        LoadArtifactsTool.INSTANCE,
                        FunctionTool.create(colorAndWcagTools, "analisarCorEContrasteWcag"),
                        FunctionTool.create(colorAndWcagTools, "extrairPaletaDeImagem"),
                        FunctionTool.create(colorAndWcagTools, "gerarPaletaHarmonica"),
                        FunctionTool.create(referenceFileTools, "listarArquivosReferencia"),
                        FunctionTool.create(websiteExtractionTools, "extrairConteudoSite"),
                        FunctionTool.create(websiteExtractionTools, "compararSitesConcorrentes"),
                        FunctionTool.create(brandImageTools, "gerarImagemMarca"),
                        FunctionTool.create(brandImageTools, "gerarKitVisualMarca"),
                        FunctionTool.create(pdfManualTools, "validarEspecificacaoManual"),
                        FunctionTool.create(pdfManualTools, "gerarManualEditorial16PaginasPdf"),
                        FunctionTool.create(pdfManualTools, "renderizarPreviewPaginasPdf"),
                        FunctionTool.create(pdfManualTools, "gerarManualIdentidadeVisualPdf")
                )
                .build();
    }

    @Bean
    public Runner adkRunner(
            LlmAgent identidadeVisualAgent,
            AgentProperties properties,
            BaseArtifactService artifactService,
            BaseSessionService sessionService
    ) {
        return new Runner(identidadeVisualAgent, properties.appName(), artifactService, sessionService);
    }
}
