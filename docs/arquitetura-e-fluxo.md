# Arquitetura, Skills e Fluxo Consultivo

Este documento explica como os componentes Spring Boot, Google ADK, Skills e geradores de PDF trabalham juntos do início da conversa até o download dos artefatos.

---

## 1. Visão Arquitetural em Camadas

```mermaid
flowchart TD
    UI["ADK Web Dev UI (/dev-ui/)"] --> ADKWeb["Controllers ADK Web (com.google.adk.web)"]
    Client["Clientes REST / cURL / Apps"] --> RestCtrl["Controllers REST (/api/v1/*)"]

    ADKWeb --> Agent["LlmAgent (identidade_visual_agent · Gemini Helium)"]
    RestCtrl --> Service["VisualIdentityAgentService"]
    Service --> Runner["Google ADK Runner"]
    Runner --> Agent

    Agent --> SkillTool["SkillToolset (LocalSkillSource -> skills/)"]
    Agent --> LoadArt["LoadArtifactsTool"]
    Agent --> Tools["12 Ferramentas Java (@Component)"]

    Tools --> Extract["WebsiteExtractionTools (extrairConteudoSite / compararSitesConcorrentes)"]
    Tools --> Wcag["ColorAndWcagTools (analisarCorEContrasteWcag / extrairPaletaDeImagem / gerarPaletaHarmonica)"]
    Tools --> RefTool["ReferenceFileTools (listarArquivosReferencia)"]
    Tools --> ImgTool["BrandImageTools (gerarImagemMarca / gerarKitVisualMarca)"]
    Tools --> PdfTool["PdfManualTools (Validar, Editorial 16p, Preview PNG, Legado)"]

    ImgTool --> ImgSvc["GeminiImageGenerationService (Nano Banana 3)"]
    ImgSvc --> Registry
    PdfTool --> Editorial["EditorialBrandManualGenerator + BrandArtifactsGenerator"]
    PdfTool --> Legacy["PdfManualGenerator"]
    Editorial --> PDFBox["OpenHTMLtoPDF + Batik SVG + Fontes TTF"]
    PdfTool --> Registry["ManualArtifactRegistry (Memória + Disco /app/storage/manuals)"]
    Service --> ArtSvc["InMemoryArtifactService & InMemorySessionService"]
```

### Organização dos Pacotes Java

Em `src/main/java/br/com/identidadevisual/`:

| Pacote | Responsabilidade |
| :--- | :--- |
| `config` | Configuração do ADK (`AdkConfig`), propriedades (`AgentProperties`, `ImageGenerationProperties`), Dev UI (`AdkWebUiConfig`) e OpenAPI (`OpenApiConfig`). |
| `controller` | Endpoints REST para sessões/skills (`SessionAndSkillsController`) e chat, referências e manuais (`AgentInteractionController`). |
| `dto` | Contratos imutáveis (`record`) de entrada e saída da API REST. |
| `image` | Geração de ativos visuais via **Nano Banana 3** (`BrandAssetType`, `BrandImageGenerator`, `BrandImagePromptBuilder`, `GeminiImageGenerationService`). |
| `service` | Orquestração do `Runner` (`VisualIdentityAgentService`), validação/armazenamento de uploads (`ReferenceFileService`) e registros em memória/disco (`ReferenceFileRegistry`, `ManualArtifactRegistry`). |
| `tools` | Ferramentas invocáveis pelo LLM **Gemini Helium** (`WebsiteExtractionTools`, `ColorAndWcagTools`, `ReferenceFileTools`, `BrandImageTools`, `PdfManualTools`). |
| `pdf` | Motores de renderização PDF (`EditorialBrandManualGenerator`, `PdfManualGenerator`), ativos raster resolvidos (`ResolvedBrandAssets`), gerador de artefatos (`BrandArtifactsGenerator`), schema (`BrandManualSpec`), matemática de cores (`ColorMath`) e fontes (`BundledFontsRegistrar`). |
| `exception` | Exceções de domínio e tratamento global RFC 7807 (`GlobalExceptionHandler`). |

---

## 2. Skills Carregadas pelo Agente

O `LocalSkillSource` lê dinamicamente os diretórios dentro de `skills/` (`app.agent.skills-path`):

1. **`identidade-visual`** ([skills/identidade-visual/SKILL.md](../skills/identidade-visual/SKILL.md)) — *Skill principal, carregada na primeira interação:*
   - Define a persona (**Diretor de Arte Sênior, Estrategista de Marca e Arquiteto de UI**).
   - Garante o princípio **"estratégia antes da estética"** e **"marca e site nascem juntos"**.
   - Estrutura o atendimento em **3 Fases obrigatórias** (entrevista progressiva em 5 blocos → checkpoint de alinhamento → geração do manual).
   - Impõe um **Gate de Qualidade** com 4 critérios antes da entrega final.
2. **`frontend-design`** ([skills/frontend-design/SKILL.md](../skills/frontend-design/SKILL.md)) — *Skill complementar sob demanda:*
   - Carregada via `load_skill(skillName='frontend-design')` quando o agente precisa aprofundar direção estética anti-clichê, hierarquia tipográfica, microcopy orientada ao usuário final e decisões de layout web para o manual.

> **Importante:** O agente diferencia explicitamente nas respostas o que veio das informações/arquivos do cliente e o que são recomendações técnicas propostas por ele.

---

## 3. Fluxo Consultivo em 3 Fases

```mermaid
sequenceDiagram
    actor U as Usuário
    participant API as REST / Dev UI
    participant Ag as LlmAgent (Gemini + ADK)
    participant T as Ferramentas Determinísticas
    participant PDF as Gerador PDF 16p + Artefatos

    U->>API: Cria sessão e inicia conversa (ou envia URL / arquivos)
    API->>Ag: Runner.runAsync(sessionId, Parts)
    Ag->>T: load_skill('identidade-visual')
    opt URL informada
        Ag->>T: extrairConteudoSite(url)
        T-->>Ag: Metadados, JSON-LD, tokens CSS, favicon.svg
    end
    opt Arquivos anexados
        Ag->>T: listarArquivosReferencia() + load_artifacts
        T-->>Ag: Imagens/PDFs/SVGs/JSONs multimodais
    end

    rect rgb(235, 245, 255)
        Note over U,Ag: Fase 1 — Entrevista Consultiva (Blocos 1 a 5, um por vez)
        Ag-->>U: Perguntas do Bloco N (ou pula se briefing completo)
        U->>API: Respostas do Bloco N
    end

    rect rgb(245, 240, 255)
        Note over U,Ag: Fase 2 — Checkpoint Obrigatório de Alinhamento
        Ag->>T: analisarCorEContrasteWcag(texto, fundo)
        T-->>Ag: HEX, RGB, CMYK e razão WCAG AA/AAA
        Ag-->>U: Big Idea + 2 opções de paleta + tipografia + conceito + pergunta de validação
        U->>API: Aprovação (ou pedido de ajuste)
    end

    rect rgb(235, 250, 240)
        Note over U,PDF: Fase 3 — Geração de Ativos Visuais (Nano Banana 3), Manual e QA Visual
        Ag->>T: gerarKitVisualMarca(...) — logos dark/light, 6 ícones PNG, direção visual e banner OG
        Ag->>T: load_artifacts (QA visual dos ativos gerados)
        Ag->>PDF: gerarManualEditorial16PaginasPdf(specJson com ativosVisuais)
        PDF-->>Ag: PDF 16p + CSS + W3C JSON + DESIGN.md + SVG + PNGs salvos
        Ag->>PDF: renderizarPreviewPaginasPdf(artifactName, "1,5,8,11,12,15,16")
        Ag->>T: load_artifacts (inspeção visual dos PNGs)
        Ag-->>U: Resumo + URLs de download e Brand Kit ZIP
    end
```

### Detalhamento das Fases

1. **Fase 1 — Entrevista de Briefing (5 Blocos Progressivos):**
   - **Bloco 1 — Diagnóstico do Negócio:** nome/significado da marca, oferta, dor resolvida, diferencial, momento (*criação*, *refresh* ou *rebranding*) e expansão futura.
   - **Bloco 2 — Público-Alvo e Concorrência:** perfil da persona (dores, desejos, canais) e 2 a 4 concorrentes.
   - **Bloco 3 — Plataforma de Marca e Voz:** missão, visão, valores, 3 a 5 adjetivos de personalidade, tom de voz e *tagline*.
   - **Bloco 4 — Direção Estética e Logotipo:** restrições visuais explícitas, referências admiradas, tipo de logotipo (*wordmark*, símbolo ou monograma) e estilo de imagens.
   - **Bloco 5 — Arquitetura do Site (UX/UI):** objetivo do site, CTA principal, páginas indispensáveis, preferência Light/Dark, necessidade de Design Tokens e aplicações complementares.
   - *Atalho:* Se o usuário já enviar um briefing completo (ou URL completa) e pedir para avançar diretamente para a Fase 2 ou Fase 3, o agente respeita e pula os blocos redundantes.

2. **Fase 2 — Checkpoint Obrigatório de Alinhamento:**
   - Antes de gerar qualquer PDF, o agente valida as combinações de cor com `analisarCorEContrasteWcag` e apresenta:
     - **Big Idea visual** + 3 pilares estéticos;
     - **2 opções de sistema cromático** (HEX, RGB, CMYK e notas de contraste WCAG);
     - **Par tipográfico** web licenciável (ex.: Google Fonts / SIL OFL) com pesos;
     - **Conceito do logotipo e dobra inicial (*Above the Fold*)**;
     - Pergunta explícita de validação para aprovação ou ajustes.

3. **Fase 3 — Geração dos Entregáveis e QA Visual:**
   - Após aprovação, o agente gera o kit visual com `gerarKitVisualMarca(...)` (Nano Banana 3 — símbolo âncora dark, símbolo light, logotipos horizontais dark/light, **6 ícones PNG individuais**, imagem de direção visual, banner OpenGraph e post social opcional) e inspeciona as artes com `load_artifacts`.
   - Em seguida, valida o JSON com `validarEspecificacaoManual(specJson)` e chama `gerarManualEditorial16PaginasPdf(specJson)` passando `ativosVisuais`, gerando (além do endpoint agregado `manuals/bundle.zip` com pastas `logos/`, `icons/`, `banners/`, `visuals/`, `tokens/` e `previews/`):
     1. `manual-identidade-visual-<slug>-v<versao>.pdf` — **16 páginas A4 Paisagem** (`297mm × 210mm`) com os ativos PNG incorporados (fallback SVG quando ausentes) e fontes TrueType embutidas (`Ubuntu`, `Liberation Serif`, `Roboto` e `DejaVu Sans Mono` em `src/main/resources/fonts/`).
     2. `design-tokens-<slug>.css` — variáveis CSS completas para modos Light e Dark.
     3. `design-tokens-<slug>.tokens.json` — tokens no padrão **W3C Design Tokens** (`$type`/`$value`).
     4. `DESIGN-<slug>.md` — resumo estruturado do Design System com frontmatter YAML e tabela WCAG.
     5. `logo-monograma-dark/light-<slug>.svg` e `logo-horizontal-dark/light/mono-<slug>.svg` — variações vetoriais sanitizadas em SVG (complemento/fallback).
     6. Ativos PNG gerados via Nano Banana 3: `logo-simbolo-dark/light-*.png`, `logo-horizontal-dark/light-*.png`, `icone-01-*.png` a `icone-06-*.png`, `direcao-visual-*.png`, `banner-og-*.png` e `social-post-*.png` (quando solicitado).
   - Por fim, chama `renderizarPreviewPaginasPdf(artifactName, "1,5,8,11,12,15,16")` e `load_artifacts` para inspecionar visualmente os PNGs gerados antes de responder ao usuário com os links de download e o `bundleDownloadUrl`.

---

## 4. Persistência de Sessões e Artefatos

- **Sessões ADK (`InMemorySessionService`)** e **Artefatos (`InMemoryArtifactService`)** ficam em memória durante a execução do processo.
- **Arquivos gerados pelo manual** (`.pdf`, `.css`, `.md`, `.svg`, `.png`) são **também gravados em disco** pelo `ManualArtifactRegistry` em `${APP_STORAGE_PATH}/${sessionId}/` (padrão `storage/manuals/<sessionId>/`, ou `/app/storage/manuals/<sessionId>/` no Docker), com fallback automático para `${java.io.tmpdir}/identidade-visual-manuals/<sessionId>/` caso o diretório configurado não tenha permissão de escrita.
