# Catálogo de Ferramentas ADK

O agente `identidade_visual_agent` combina **2 ferramentas nativas do Google ADK** com **12 ferramentas Java** (10 determinísticas + 2 de geração visual via Nano Banana 3) registradas em [AdkConfig.java](../src/main/java/br/com/identidadevisual/config/AdkConfig.java).

## Visão Geral

| Ferramenta | Origem | Quando o agente usa |
| :--- | :--- | :--- |
| `load_skill` | ADK `SkillToolset` | Carregar `identidade-visual` no início da sessão e `frontend-design` sob demanda. |
| `load_artifacts` | ADK `LoadArtifactsTool` | Inspecionar visualmente imagens/PDFs anexados pelo usuário, ativos Nano Banana 3 ou previews PNG gerados do manual. |
| `extrairConteudoSite` | `WebsiteExtractionTools` | Extrair estrutura, metadados, tokens CSS, fontes e `favicon.svg` quando uma URL é informada. |
| `compararSitesConcorrentes` | `WebsiteExtractionTools` | Comparar lado a lado até 4 URLs de concorrentes (cores, fontes, raios, CTAs e oportunidades). |
| `analisarCorEContrasteWcag` | `ColorAndWcagTools` | Calcular HEX/RGB/CMYK e razão de contraste WCAG 2.1 antes da Fase 2 e da Fase 3. |
| `extrairPaletaDeImagem` | `ColorAndWcagTools` | Extrair 3 a 8 cores dominantes reais (Median Cut / SVG) de uma imagem ou logo salvo na sessão. |
| `gerarPaletaHarmonica` | `ColorAndWcagTools` | Gerar escala tonal `50`–`950`, harmonias e pares Light/Dark ajustados para WCAG AA/AAA. |
| `listarArquivosReferencia` | `ReferenceFileTools` | Listar os arquivos de referência enviados na sessão com `artifactName` e MIME type. |
| `gerarImagemMarca` | `BrandImageTools` | Gerar ou evoluir individualmente um logotipo, ícone, banner (`banner_og`/`banner_hero`), post social `4:5` ou imagem de direção visual via `gemini-nano-banana-3`. |
| `gerarKitVisualMarca` | `BrandImageTools` | Gerar em etapas (símbolo âncora dark → paralelo via Virtual Threads) o kit visual completo: logos dark/light, **6 ícones PNG individuais**, direção visual e banner OpenGraph. |
| `validarEspecificacaoManual` | `PdfManualTools` | Validar contraste WCAG dos pares principais e limites de texto antes de renderizar o PDF. |
| `gerarManualEditorial16PaginasPdf` | `PdfManualTools` | Gerar o PDF de 16 páginas A4 Paisagem (incorporando `ativosVisuais` PNG com fallback SVG) + `.css`, W3C `.tokens.json`, `DESIGN.md` e 5 variações `.svg`. |
| `renderizarPreviewPaginasPdf` | `PdfManualTools` | Converter páginas do PDF em PNG (110 DPI) para inspeção visual (QA) via `load_artifacts`. |
| `gerarManualIdentidadeVisualPdf` | `PdfManualTools` | Gerar PDF A4 retrato a partir de HTML livre (modo legado). |

---

## 1. `extrairConteudoSite(url)`

Implementada em [WebsiteExtractionTools.java](../src/main/java/br/com/identidadevisual/tools/WebsiteExtractionTools.java).

Extrai dados reais de uma página web pública (da marca do cliente ou de concorrente/referência) sem depender de suposições do modelo.

### Parâmetro
- `url` (`String`): URL HTTP/HTTPS pública (ex.: `https://rocha-consultoria.tech`). Se vier sem esquema, `https://` é prefixado automaticamente.

### O que ela coleta
1. **Metadados & OpenGraph:** `title`, `description`, `colorScheme`, `ogSiteName`, `ogTitle`, `ogDescription`, `ogImage`, `canonical`.
2. **JSON-LD:** blocos `<script type="application/ld+json">` (truncados em até `3.200` caracteres por bloco).
3. **Navegação e seções:** links de `<header nav a, nav a>` e até 12 seções (`headings`, `textos`, `ctas`).
4. **Design Tokens CSS:** lê CSS inline (`<style>`) e a primeira folha de estilo externa do mesmo host (até `220.000` caracteres), extraindo variáveis `--*` (até 90 tokens), `font-family`, links de `fonts.googleapis` / `preload` e `--*border-radius`.
5. **Canais e identidade visual:** links `mailto:`, `tel:`, `wa.me`, `whatsapp`, `instagram.com`, `linkedin.com`, `github.com`; imagens contendo `logo`/`brand` na URL; e `favicon.svg` do mesmo host (até `50.000` chars). Quando um `favicon.svg` é encontrado e há `ToolContext`, ele é salvo automaticamente como artefato `site-favicon.svg`.

### Exemplo de retorno JSON

```json
{
  "status": "success",
  "url": "https://exemplo.tech/",
  "metadados": {
    "title": "Consultoria Exemplo | TI",
    "description": "Automacao e sistemas sob medida.",
    "colorScheme": "dark",
    "ogSiteName": "Exemplo TI",
    "canonical": "https://exemplo.tech/"
  },
  "jsonLd": ["{\"@type\":\"ProfessionalService\",\"name\":\"Exemplo TI\"}"],
  "navegacao": ["Inicio", "Solucoes"],
  "secoes": [
    {
      "id": "inicio",
      "headings": ["Consultoria em TI e IA"],
      "textos": ["Mais de 20 anos em engenharia corporativa."],
      "ctas": ["Falar no WhatsApp"]
    }
  ],
  "cssTokens": {
    "--font-display": "\"Sora\", sans-serif",
    "--bg-canvas-dark": "#060d1a",
    "--accent-primary-dark": "#38bdf8",
    "--bs-border-radius": "0px"
  },
  "fontesDetectadas": ["\"Sora\", sans-serif", "\"Plus Jakarta Sans\", sans-serif"],
  "raiosDetectados": ["--bs-border-radius: 0px"],
  "canaisContato": ["https://wa.me/5551999990000", "mailto:contato@exemplo.tech"],
  "logosEncontrados": [],
  "faviconSvg": "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 64 64\">...</svg>",
  "faviconArtifactSaved": "site-favicon.svg"
}
```

### Proteções embutidas
- **Anti-SSRF:** bloqueia `localhost`, `.local`, `.internal`, IPs privados (`10/8`, `172.16/12`, `192.168/16`), loopback (`127/8`, `::1`), CGNAT (`100.64/10`), link-local/metadata (`169.254/16`, `fe80::/10`), `0.0.0.0/8` e IPv6 ULA (`fc00::/7`).
- **Redirecionamentos:** segue no máximo **3 redirecionamentos**, revalidando o endereço de destino em cada salto.
- **Limites de leitura:** HTML até `450.000` caracteres, CSS até `220.000`, SVG até `50.000` e timeout de `15s` por requisição.

---

## 2. `analisarCorEContrasteWcag(corTextoHex, corFundoHex)`

Implementada em [ColorAndWcagTools.java](../src/main/java/br/com/identidadevisual/tools/ColorAndWcagTools.java).

Garante que nenhuma cor seja estimada "no olho": calcula com precisão matemática RGB, CMYK e a razão de contraste WCAG 2.1.

### Parâmetros
- `corTextoHex` (`String`): cor da frente em `#RRGGBB` ou `#RGB` (ex.: `#F8FAFC`).
- `corFundoHex` (`String`): cor de fundo em `#RRGGBB` ou `#RGB` (ex.: `#060D1A`).

### Critérios WCAG 2.1 avaliados
- `wcagAaTextoNormal`: contraste `>= 4.5`
- `wcagAaTextoGrandeOuUi`: contraste `>= 3.0`
- `wcagAaaTextoNormal`: contraste `>= 7.0`
- `wcagAaaTextoGrande`: contraste `>= 4.5`

### Exemplo de retorno JSON

```json
{
  "status": "success",
  "corTexto": {
    "hex": "#F8FAFC",
    "rgb": "rgb(248, 250, 252)",
    "cmyk": "C2 M1 Y0 K1"
  },
  "corFundo": {
    "hex": "#060D1A",
    "rgb": "rgb(6, 13, 26)",
    "cmyk": "C77 M50 Y0 K90"
  },
  "razaoContraste": "18.77:1",
  "razaoContrasteNumerica": 18.77,
  "wcagAaTextoNormal": true,
  "wcagAaTextoGrandeOuUi": true,
  "wcagAaaTextoNormal": true,
  "wcagAaaTextoGrande": true
}
```

---

## 3. `listarArquivosReferencia()`

Implementada em [ReferenceFileTools.java](../src/main/java/br/com/identidadevisual/tools/ReferenceFileTools.java).

Lista os arquivos de referência enviados para a sessão atual (via `/references` ou `/messages/multipart`), permitindo ao agente descobrir o `artifactName` exato para inspecionar imagens/PDFs com `load_artifacts`.

### Formatos suportados ([ReferenceFileService.java](../src/main/java/br/com/identidadevisual/service/ReferenceFileService.java))
- **Binários multimodais (`Part.fromBytes`):** `image/png`, `image/jpeg`, `image/webp`, `image/gif`, `application/pdf`.
- **Textuais (`Part.fromText` estruturado):** `image/svg+xml` (`.svg`), `text/plain` (`.txt`), `text/markdown` (`.md`, `.markdown`), `text/css` (`.css`), `application/json` (`.json`).
- **Limite padrão:** `15 MB` por arquivo (`app.agent.max-file-size-bytes=15728640`) e `50 MB` por requisição multipart.

### Exemplo de retorno JSON

```json
{
  "status": "success",
  "sessionId": "2d3f9c0a-...",
  "totalReferencia": 1,
  "arquivosReferencia": [
    {
      "artifactName": "ref_a1b2c3d4_moodboard.png",
      "originalFilename": "moodboard.png",
      "mimeType": "image/png",
      "sizeBytes": 248120,
      "description": "Paleta e atmosfera desejada"
    }
  ],
  "todosArtefatosSessao": ["ref_a1b2c3d4_moodboard.png"],
  "instrucao": "Para inspecionar visualmente imagens ou PDFs de referencia salvos como artefatos, utilize a ferramenta load_artifacts informando o artifactName."
}
```

---

## 4. `gerarManualEditorial16PaginasPdf(specJson)`

Implementada em [PdfManualTools.java](../src/main/java/br/com/identidadevisual/tools/PdfManualTools.java) e [EditorialBrandManualGenerator.java](../src/main/java/br/com/identidadevisual/pdf/EditorialBrandManualGenerator.java).

Ferramenta principal da Fase 3. Recebe uma string JSON deserializada para [BrandManualSpec.java](../src/main/java/br/com/identidadevisual/pdf/BrandManualSpec.java) (todos os campos possuem *fallbacks* inteligentes em `.resolved()`, e campos desconhecidos são ignorados).

### Principais grupos de campos de `BrandManualSpec`

| Grupo | Campos principais |
| :--- | :--- |
| **Identificação** | `nomeMarca`, `subtitulo`, `versao`, `data`, `titular`, `posicionamento`, `escopo`, `tagline`, `dominio`, `email`, `telefone`, `instagram`, `linkedin`, `localizacao` |
| **Direção Estética** | `modoPadrao` (`"dark"` \| `"light"`), `estiloDisplay` (`"sans"` \| `"serif"`), `raioBordaPx` (`0` a `16`), `bigIdea`, `descricaoBigIdea`, `pilaresEsteticos`, `diferenciacao` |
| **Estratégia & Voz** | `missao`, `visao`, `propostaValor`, `valores`, `personaPerfil`, `personaBadges`, `personaDores`, `personaDesejos`, `personaCanais`, `arquetipo`, `arquetipoResumo`, `adjetivos`, `regrasVoz`, `microcopy`, `notaGovernanca`, `tituloCompliance`, `textoCompliance` |
| **Logotipo** | `monogramaLetras`, `monogramaSvgInline`, `wordmarkLinhas`, `wordmarkDescritor`, `conceitoSimbolo`, `conceitoWordmark`, `regraTerceirosOuCredencial` |
| **Paleta Cromática** | `primaria`, `secundaria`, `destaqueLight`, `destaqueDark`, `accentSecundarioLight`, `accentSecundarioDark`, `bgCanvasLight`, `bgSurfaceLight`, `bgCanvasDark`, `bgSurfaceDark`, `bgCardDark`, `textoLight`, `textoDark`, `mutedLight`, `mutedDark`, `sucessoLight`, `sucessoDark`, `erroLight`, `erroDark`, `pantonePrimaria`, `pantoneSecundaria`, `pantoneDestaqueLight`, `pantoneDestaqueDark` |
| **Tipografia** | `fonteDisplay`, `fonteDisplayPesos`, `fonteDisplayDesc`, `fonteCorpo`, `fonteCorpoPesos`, `fonteCorpoDesc`, `licencaCarregamento`, `escalaTipografica` |
| **Direção Visual & UI** | `grafismosDescricao`, `iconografiaDescricao`, `iconesLabels`, `direcaoImagemSpecs`, `sempreBuscar`, `evitarCompletamente` |
| **Web UX & Arquitetura** | `navLinks`, `heroH1`, `heroSubtitulo`, `ctaPrimario`, `ctaSecundario`, `provasHero`, `anatomiaHero`, `rotasSite`, `secoesHome`, `regrasEscaneabilidade`, `frameworkIntegracao` |
| **Social & E-mail** | `ogHeadline`, `ogSubtitulo`, `instagramHandle`, `slide1Eyebrow`, `slide1Titulo`, `slide1Subtitulo`, `slide2Titulo`, `slide2Texto`, `slide3Titulo`, `slide3Cta`, `regrasSociais`, `rodapeEmail` |

### Exemplo mínimo de `specJson`

```json
{
  "nomeMarca": "Brasa & Grao",
  "titular": "Brasa & Grao Cafeteria Artesanal",
  "tagline": "Torra de precisao, pausa com alma.",
  "modoPadrao": "light",
  "estiloDisplay": "serif",
  "raioBordaPx": 6,
  "bigIdea": "Artesania de Precisao",
  "primaria": "#14342B",
  "secundaria": "#465550",
  "destaqueLight": "#9E532C",
  "destaqueDark": "#D68E64",
  "fonteDisplay": "Newsreader",
  "fonteCorpo": "Plus Jakarta Sans",
  "monogramaLetras": "BG",
  "wordmarkLinhas": ["BRASA", "& GRAO"],
  "wordmarkDescritor": "CAFETERIA ARTESANAL",
  "heroH1": "Cafes especiais torrados na hora.",
  "heroSubtitulo": "Graos rastreados de pequenas fazendas brasileiras.",
  "ctaPrimario": "Conhecer assinaturas",
  "ctaSecundario": "Visitar nossa loja"
}
```

### Exemplo de retorno JSON

```json
{
  "status": "success",
  "artifactName": "manual-identidade-visual-brasa-e-grao-v1-0.pdf",
  "brandName": "Brasa & Grao",
  "version": "1.0",
  "pageCount": 16,
  "sizeBytes": 184230,
  "downloadUrl": "/api/v1/sessions/sessao-1/manuals/manual-identidade-visual-brasa-e-grao-v1-0.pdf",
  "bundleDownloadUrl": "/api/v1/sessions/sessao-1/manuals/bundle.zip",
  "validacaoPreRenderizacao": {
    "valid": true,
    "errorCount": 0,
    "warningCount": 0
  },
  "artefatosComplementares": [
    {
      "artifactName": "design-tokens-brasa-grao.css",
      "downloadUrl": "/api/v1/sessions/sessao-1/manuals/design-tokens-brasa-grao.css",
      "sizeBytes": 3120
    },
    {
      "artifactName": "design-tokens-brasa-grao.tokens.json",
      "downloadUrl": "/api/v1/sessions/sessao-1/manuals/design-tokens-brasa-grao.tokens.json",
      "sizeBytes": 4210
    },
    {
      "artifactName": "DESIGN-brasa-grao.md",
      "downloadUrl": "/api/v1/sessions/sessao-1/manuals/DESIGN-brasa-grao.md",
      "sizeBytes": 1480
    },
    {
      "artifactName": "logo-monograma-dark-brasa-grao.svg",
      "downloadUrl": "/api/v1/sessions/sessao-1/manuals/logo-monograma-dark-brasa-grao.svg",
      "sizeBytes": 640
    },
    {
      "artifactName": "logo-monograma-light-brasa-grao.svg",
      "downloadUrl": "/api/v1/sessions/sessao-1/manuals/logo-monograma-light-brasa-grao.svg",
      "sizeBytes": 640
    },
    {
      "artifactName": "logo-horizontal-dark-brasa-grao.svg",
      "downloadUrl": "/api/v1/sessions/sessao-1/manuals/logo-horizontal-dark-brasa-grao.svg",
      "sizeBytes": 989
    },
    {
      "artifactName": "logo-horizontal-light-brasa-grao.svg",
      "downloadUrl": "/api/v1/sessions/sessao-1/manuals/logo-horizontal-light-brasa-grao.svg",
      "sizeBytes": 989
    },
    {
      "artifactName": "logo-horizontal-mono-brasa-grao.svg",
      "downloadUrl": "/api/v1/sessions/sessao-1/manuals/logo-horizontal-mono-brasa-grao.svg",
      "sizeBytes": 986
    }
  ],
  "mensagem": "Manual editorial 16 paginas A4 Paisagem e artefatos CSS/W3C-JSON/MD/SVG gerados com sucesso."
}
```

---

## 5. `renderizarPreviewPaginasPdf(artifactName, paginas)`

Implementada em [PdfManualTools.java](../src/main/java/br/com/identidadevisual/tools/PdfManualTools.java#L127-L175).

Converte páginas específicas de um PDF já gerado na sessão em imagens PNG (`110 DPI`) via `PDFRenderer` do Apache PDFBox e as registra na sessão para inspeção visual.

- `artifactName` (`String`): nome do PDF (ex.: `manual-identidade-visual-brasa-e-grao-v1-0.pdf`).
- `paginas` (`String`): números de página base-1 separados por vírgula. Se omitido ou inválido, usa o padrão `'1,5,8,12,15,16'`.
- Salva cada página como `preview-<base>-pXX.png` e instrui o modelo a chamar `load_artifacts` para verificar quebras de linha, contraste e alinhamento.

---

## 6. `gerarManualIdentidadeVisualPdf(...)` (Modo Legado)

Implementada em [PdfManualTools.java](../src/main/java/br/com/identidadevisual/tools/PdfManualTools.java#L181-L238) e [PdfManualGenerator.java](../src/main/java/br/com/identidadevisual/pdf/PdfManualGenerator.java).

Gera um PDF em formato **A4 Retrato** a partir de HTML semântico livre (`conteudoHtmlSecoes`) sanitizado para XHTML via Jsoup.

- **Parâmetros:** `nomeMarca`, `subtitulo`, `versao`, `corPrimariaHex`, `corSecundariaHex`, `corDestaqueHex`, `corNeutraClaraHex`, `corNeutraEscuraHex`, `conteudoHtmlSecoes`.
- **Quando usar:** apenas se houver necessidade explícita de layout livre em A4 retrato; para o fluxo padrão, o agente utiliza `gerarManualEditorial16PaginasPdf`, que entrega as 16 páginas diagramadas e os artefatos complementares.

---

## 7. Novas Ferramentas da Fase C (`extrairPaletaDeImagem`, `gerarPaletaHarmonica`, `validarEspecificacaoManual`, `compararSitesConcorrentes`)

- **`extrairPaletaDeImagem(artifactName, maxCores)`** ([ColorAndWcagTools.java](../src/main/java/br/com/identidadevisual/tools/ColorAndWcagTools.java) + [ColorPaletteExtractor.java](../src/main/java/br/com/identidadevisual/pdf/ColorPaletteExtractor.java)): quantização **Median Cut** em imagens raster (`PNG`, `JPEG`, `WebP`, `GIF`) e parsing de frequência HEX em `SVG`, retornando de `3` a `8` cores dominantes com RGB, CMYK, razão de contraste contra `#FFFFFF`/`#000000` e sugestão de papéis.
- **`gerarPaletaHarmonica(corBaseHex, esquema, modo)`** ([ColorAndWcagTools.java](../src/main/java/br/com/identidadevisual/tools/ColorAndWcagTools.java) + [ColorMath.java](../src/main/java/br/com/identidadevisual/pdf/ColorMath.java)): calcula escala tonal (`50`–`950`), harmonias (`complementar`, `analoga`, `triade`, `split-complementar`, `monocromatica`) e pares Light/Dark ajustados para WCAG AA/AAA.
- **`validarEspecificacaoManual(specJson)`** ([PdfManualTools.java](../src/main/java/br/com/identidadevisual/tools/PdfManualTools.java) + [BrandManualSpecValidator.java](../src/main/java/br/com/identidadevisual/pdf/BrandManualSpecValidator.java)): verifica 8 pares principais de contraste WCAG (`ERROR`/`WARNING`) e limites de caracteres/itens em caixas A4 paisagem antes da renderização.
- **`compararSitesConcorrentes(urls)`** ([WebsiteExtractionTools.java](../src/main/java/br/com/identidadevisual/tools/WebsiteExtractionTools.java)): extrai até 4 URLs públicas com proteção anti-SSRF, apontando `coresComuns`, `fontesComuns`, `distribuicaoTema` e `oportunidadesDiferenciacao`.

---

## 8. Geração de Ativos Visuais via Nano Banana 3 (`gerarImagemMarca` e `gerarKitVisualMarca`)

Implementadas em [BrandImageTools.java](../src/main/java/br/com/identidadevisual/tools/BrandImageTools.java) e apoiadas pelo pacote `br.com.identidadevisual.image` ([BrandAssetType.java](../src/main/java/br/com/identidadevisual/image/BrandAssetType.java), [BrandImagePromptBuilder.java](../src/main/java/br/com/identidadevisual/image/BrandImagePromptBuilder.java) e [GeminiImageGenerationService.java](../src/main/java/br/com/identidadevisual/image/GeminiImageGenerationService.java)), utilizando o modelo **`gemini-nano-banana-3`** (configurável via `ADK_IMAGE_MODEL`).

Quando `app.image.enabled=false`, ambas retornam `status: "disabled"` com `fallbackDisponivel: true` para que o agente siga normalmente com o fallback vetorial SVG.

### 8.1 `gerarImagemMarca(...)`

Gera ou evolui individualmente um ativo visual PNG e o salva na sessão (tanto no `ToolContext` para QA via `load_artifacts` quanto no `ManualArtifactRegistry` para download individual e inclusão no Brand Kit `.zip`).

- **Parâmetros obrigatórios:** `tipoAtivo`, `nomeMarca`, `descricaoVisual`.
- **Parâmetros opcionais (`optional = true`):** `coresHex`, `fundo` (`dark` | `light` | `transparente`), `proporcao` (ex.: `1:1`, `16:9`, `4:5`), `resolucao` (`1K` | `2K` | `4K`), `rotuloAtivo` (sufixo para diferenciar ícones/banners), `referenciaArtifactName` (nome de imagem já salva na sessão para evolução ou consistência visual).
- **Tipos aceitos em `tipoAtivo`:** `logo_simbolo_dark`, `logo_simbolo_light`, `logo_horizontal_dark`, `logo_horizontal_light`, `icone`, `banner_og`, `banner_hero`, `social_post` e `direcao_visual` (além de aliases comuns como `logo`, `favicon`, `wordmark`, `banner`, `instagram`, `moodboard`).

### 8.2 `gerarKitVisualMarca(...)`

Orquestra em **2 etapas** a geração completa do kit visual da marca com consistência estética:

1. **Etapa 1 (âncora sequencial):** gera `logo-simbolo-dark-<slug>.png` (reutilizando `referenciaArtifactName`, se informado).
2. **Etapa 2 (paralela via Virtual Threads):** usando os bytes do símbolo âncora como referência multimodal para as variações de logo e peças da marca, gera simultaneamente:
   - `logo-simbolo-light-<slug>.png`
   - `logo-horizontal-dark-<slug>.png` e `logo-horizontal-light-<slug>.png`
   - **6 ícones PNG individuais** (`icone-01-<label>-<slug>.png` a `icone-06-<label>-<slug>.png`) para a Página 11
   - `direcao-visual-<slug>.png` (`16:9`) para a Página 11
   - `banner-og-<slug>.png` (`16:9`) para a Página 15
   - `social-post-<slug>.png` (`4:5`, opcional — gerado quando `socialPostDescricao` é informado)

- **Parâmetros:** `nomeMarca`, `bigIdea`, `conceitoSimbolo`, `conceitoWordmark`, `coresHex`, `modoPadrao`, `estiloIcones`, `iconesLabelsCsv`, `direcaoVisualDescricao`, `bannerOgDescricao` e os opcionais `socialPostDescricao` e `referenciaArtifactName`.
- **Resiliência:** falhas individuais são isoladas em `falhas` sem descartar os ativos gerados com sucesso (`status: "partial"`).
- **Integração com o PDF:** retorna o objeto `ativosVisuais` pronto para ser passado no `specJson` de `gerarManualEditorial16PaginasPdf`:

```json
{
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
  "bannerOg": "banner-og-rocha-tech.png",
  "socialPost": "social-post-rocha-tech.png"
}
```
