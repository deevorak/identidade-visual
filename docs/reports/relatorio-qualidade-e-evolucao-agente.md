# Relatório de Qualidade de Código e Evolução do Agente

**Projeto:** `identidade-visual` (Java 25 + Spring Boot 4.2.0 + Google ADK 2.0.0)  
**Data da análise inicial:** 16/12/2026  
**Última atualização (Fases A, B e C concluídas):** 16/12/2026  
**Escopo inspecionado:** 47 arquivos Java principais (`7.896` linhas), templates CSS/XHTML externos (`editorial-manual.css`, `editorial-manual-shell.xhtml`), 17 classes de teste (`43` testes automatizados passando, incluindo suíte ADK Evals `identidade-visual-evalset.json`), `pom.xml`, `Dockerfile`, `docker-compose.yml` e `skills/`.

---

## 1. Resumo Executivo e Scorecard de Qualidade

O projeto apresenta uma **base arquitetural bem concebida** para um agente consultivo em produção: separa o raciocínio do LLM (Google ADK) de ferramentas determinísticas em Java (cálculo WCAG, extração de paleta de imagens por Median Cut, geração de paletas harmônicas e escalas tonais, validação pré-renderização, extração/comparação HTML/CSS/SVG de sites, geração de PDF editorial de 16 páginas, tokens W3C e Brand Kit `.zip`, além de inspeção visual por previews PNG), adota contratos claros com `record` DTOs, padroniza erros via RFC 7807 (`ProblemDetail`) e conta com hardening completo de dependências e sanitização contra SSRF e XSS/XXE em SVG.

Após a conclusão das **Fases A (Quick Wins)**, **B (Robustez de Produção)** e **C (Evolução do Agente)**, todas as frentes técnicas e funcionais planejadas foram entregues:
- **Fase A & B:** Modularização do gerador editorial de `1.720` linhas em 4 capítulos + templates CSS/XHTML externos, unificação de `ColorMath` com limiar WCAG 2.1/2.2 (`0.04045`) e limiar perceptual de texto (`0.179`), TTL de sessões com limpeza `@Scheduled` em memória/disco, Virtual Threads (Java 25), timeout de turno, streaming SSE, métricas Micrometer, MDC, `HEALTHCHECK` Docker, autenticação por API Key opcional e Rate Limiting por token bucket.
- **Fase C:** Adicionadas 4 novas ferramentas ADK (`extrairPaletaDeImagem` via Median Cut, `gerarPaletaHarmonica` com escala `50`–`950` e pares WCAG Light/Dark, `validarEspecificacaoManual` com detecção de contraste e overflow A4, e `compararSitesConcorrentes`), exportação de **W3C Design Tokens (`design-tokens-<slug>.tokens.json`)**, logos monograma dark/light em SVG, empacotamento completo em **Brand Kit `.zip`** (`GET /api/v1/sessions/{sessionId}/manuals/bundle.zip`) e suíte **ADK Evals** determinística (`AgentTrajectoryEvalTest`).

| Dimensão | Inicial | Pós-Fase A | Pós-Fase B | Pós-Fase C | Situação Atual |
| :--- | :---: | :---: | :---: | :---: | :--- |
| **Arquitetura & Separação de Responsabilidades** | 8,0 | 8,0 | 9,2 | **9,5 / 10** | `EditorialBrandManualGenerator` (`107` linhas) em 4 capítulos + `ColorMath`, `ColorPaletteExtractor` e `BrandManualSpecValidator` desacoplados. |
| **Legibilidade & Manutenibilidade** | 6,5 | 7,0 | 8,8 | **9,1 / 10** | Templates CSS/XHTML externos, `ObjectMapper` compartilhado em `PdfManualTools` e utilitários cromáticos/HSL centralizados em `ColorMath`. |
| **Confiabilidade & Concorrência** | 6,0 | 7,5 | 9,0 | **9,3 / 10** | `AtomicBoolean`, stream limitado, TTL + limpeza de disco, Virtual Threads, timeout de turno, streaming SSE e `BrandManualSpecValidator` pré-renderização. |
| **Segurança & Isolamento** | 7,5 | 8,8 | 9,5 | **9,5 / 10** | Isolamento `(userId, sessionId)`, *magic bytes*, escape CSS/YAML, anti-SSRF também em `compararSitesConcorrentes`, API Key em tempo constante e Rate Limiting `429`. |
| **Cobertura de Testes** | 6,5 | 7,8 | 9,0 | **9,5 / 10** | `43` testes passando em `17` classes incluindo unitários, Spring Boot integration e **ADK Evals** ponta a ponta com `Runner` + `SkillToolset`. |
| **Observabilidade & Operação** | 5,5 | 5,5 | 8,8 | **9,0 / 10** | MDC (`sessionId`/`userId`), métricas Micrometer (`turn.duration`, `tool.calls`, `pdf.generation.duration`, `wcag.checks`, `palette.extractions`, `palette.harmonies`, `sessions.evicted`), probes e `HEALTHCHECK`. |
| **Capacidades do Agente** | 8,0 | 8,5 | 8,8 | **9,6 / 10** | 10 ferramentas Java determinísticas + 2 nativas: extração de paleta de imagens, paleta harmônica WCAG, comparação de concorrentes, validação pré-PDF, W3C `tokens.json` e Brand Kit `.zip`. |

---

## 2. Métricas do Código-Fonte e Mapa de Cobertura

### Distribuição de tamanho (`src/main/java` — atualizado pós-Fase C)

| Arquivo | Linhas | % da Base | Observação |
| :--- | :---: | :---: | :--- |
| [WebsiteExtractionTools.java](../../src/main/java/br/com/identidadevisual/tools/WebsiteExtractionTools.java) | `667` | `8,4%` | Extração HTML/CSS/SVG + `compararSitesConcorrentes` com proteção anti-SSRF e stream limitado. |
| [BrandArtifactsGenerator.java](../../src/main/java/br/com/identidadevisual/pdf/BrandArtifactsGenerator.java) | `539` | `6,8%` | Gera `design-tokens.css`, W3C `design-tokens.tokens.json`, `DESIGN.md` e SVGs sanitizados. |
| [PdfManualGenerator.java](../../src/main/java/br/com/identidadevisual/pdf/PdfManualGenerator.java) | `495` | `6,3%` | Modo legado A4 retrato; reutiliza `ColorMath` e `BrandArtifactsGenerator`. |
| [VisualIdentityAgentService.java](../../src/main/java/br/com/identidadevisual/service/VisualIdentityAgentService.java) | `465` | `5,9%` | Orquestração ADK síncrona/SSE (Virtual Threads), timeout, MDC, Micrometer, TTL e `buildManualsBundleZip`. |
| [BrandManualSpec.java](../../src/main/java/br/com/identidadevisual/pdf/BrandManualSpec.java) | `405` | `5,1%` | Schema rico com 85+ campos e `.resolved()` resiliente. |
| [PdfManualTools.java](../../src/main/java/br/com/identidadevisual/tools/PdfManualTools.java) | `401` | `5,1%` | `validarEspecificacaoManual`, 3 tools PDF/preview, 8 artefatos complementares e `bundleDownloadUrl`. |
| Capítulos editoriais (`EditorialIdentityPages`, `BrandSystem`, `DesignSystem`, `Applications`) | `1.467` | `18,6%` | 4 classes modulares (`339`–`381` linhas) + `EditorialTemplateSupport` (`105`) + `EditorialBrandManualGenerator` (`107`). |
| Núcleo cromático & QA (`ColorPaletteExtractor`, `ColorMath`, `BrandManualSpecValidator`) | `768` | `9,7%` | Quantização Median Cut, conversões HSL/RGB/CMYK, escalas `50`–`950` e validação WCAG/overflow. |
| [ReferenceFileService.java](../../src/main/java/br/com/identidadevisual/service/ReferenceFileService.java) | `347` | `4,4%` | Validação (*magic bytes*) e entrega multimodal atômica. |
| [ColorAndWcagTools.java](../../src/main/java/br/com/identidadevisual/tools/ColorAndWcagTools.java) | `335` | `4,2%` | `analisarCorEContrasteWcag`, `extrairPaletaDeImagem` e `gerarPaletaHarmonica`. |
| Segurança & Ciclo de vida (`RateLimitingFilter`, `ApiKeyAuthenticationFilter`, `SessionLifecycleManager`) | `369` | `4,7%` | Filtros RFC 7807 (`401` / `429`) e limpeza automática de sessões/disco por TTL. |
| Demais arquivos (`config`, `controller`, `dto`, `exception`, etc.) | `1.638` | `20,7%` | Classes enxutas e coesas (`7` a `197` linhas). |
| **Total** | **`7.896`** | **100%** | 47 arquivos Java principais. |

### Cobertura de Testes (Pós-Fase C)

Atualmente existem **17 classes de teste (`43` testes passando com 0 falhas)**:
- **Cobertura completa das camadas principais:** `SkillSourceVerificationTest` (1), `BrandArtifactsW3cTokensTest` (1), `ColorMathTest` (3), `BrandManualSpecValidatorTest` (3), `EditorialBrandManualGeneratorTest` (3), `PdfManualGeneratorTest` (2), `PdfManualToolsTest` (1), `WebsiteExtractionToolsTest` (5), `ColorAndWcagToolsTest` (5), `ManualArtifactRegistryTest` (1), `ReferenceFileServiceTest` (3), `SessionLifecycleManagerTest` (1), `VisualIdentityAgentServiceTest` (4), `VisualIdentityControllerTest` (5), `AdkWebUiDisabledTest` (1), `AgentTrajectoryEvalTest` (1) e `SecurityFiltersTest` (3).
- **Lacunas residuais (baixa prioridade):** cobertura automatizada via JaCoCo/Spotless no pipeline CI e testes E2E com `GOOGLE_API_KEY` real em ambiente de staging.

---

## 3. Pontos Fortes Identificados

1. **Ferramentas Determinísticas para Tarefas Críticas:** O LLM não calcula RGB/CMYK/WCAG nem "desenha" o PDF livremente — delega para `ColorMath`, `EditorialBrandManualGenerator` e `BrandArtifactsGenerator`, garantindo exatidão matemática e diagramação reproduzível.
2. **Loop de Autoinspeção Visual (QA):** A combinação `renderizarPreviewPaginasPdf` + `load_artifacts` permite ao modelo enxergar os PNGs renderizados antes de entregar a resposta final ao usuário.
3. **Contrato Flexível em `BrandManualSpec.resolved()`:** O uso de `@JsonIgnoreProperties(ignoreUnknown = true)` somado a *fallbacks* semânticos em cada campo evita que omissões parciais do LLM quebrem a geração do manual.
4. **Hardening de Segurança Aplicado:** Dependências alinhadas contra CVEs conhecidas, sanitização estrita de SVG/XHTML, `FSUriResolver` bloqueado no OpenHTMLtoPDF, proteção anti-SSRF multi-IP e de redirecionamentos em `WebsiteExtractionTools`, e toggle `app.dev-ui.enabled` para produção.
5. **Ergonomia de API e Empacotamento:** Swagger UI (`/swagger-ui.html`), RFC 7807 `ProblemDetail` consistente e `Dockerfile` multi-estágio enxuto com usuário não-root `adkuser` e ZGC.

---

## 4. Achados de Qualidade, Bugs Sutis e Riscos Técnicos

### ✅ Resolvido na Fase A — Quebra de isolamento por `userId` no download de artefatos (IDOR)

- **Onde:** [VisualIdentityAgentService.java#L124-L166](../../src/main/java/br/com/identidadevisual/service/VisualIdentityAgentService.java#L124-L166), [ManualArtifactRegistry.java](../../src/main/java/br/com/identidadevisual/service/ManualArtifactRegistry.java), [ReferenceFileRegistry.java](../../src/main/java/br/com/identidadevisual/service/ReferenceFileRegistry.java), [ReferenceFileTools.java](../../src/main/java/br/com/identidadevisual/tools/ReferenceFileTools.java) e [PdfManualTools.java](../../src/main/java/br/com/identidadevisual/tools/PdfManualTools.java).
- **Resolução aplicada:** Ambos os registros agora utilizam chave composta `SessionKey(userId, sessionId)` (normalizando `default-user`), o armazenamento em disco foi isolado sob `<storagePath>/<safeUser>/<safeSession>/` e todos os serviços/tools repassam o `userId` do chamador. Coberto por [ManualArtifactRegistryTest.java](../../src/test/java/br/com/identidadevisual/service/ManualArtifactRegistryTest.java) e [ReferenceFileServiceTest.java](../../src/test/java/br/com/identidadevisual/service/ReferenceFileServiceTest.java).

### ✅ Resolvido na Fase B — Estado 100% em memória sem TTL e arquivos órfãos em disco

- **Onde:** [SessionLifecycleManager.java](../../src/main/java/br/com/identidadevisual/service/SessionLifecycleManager.java), [SessionLifecycleProperties.java](../../src/main/java/br/com/identidadevisual/config/SessionLifecycleProperties.java), [SchedulingConfig.java](../../src/main/java/br/com/identidadevisual/config/SchedulingConfig.java), [ManualArtifactRegistry.java](../../src/main/java/br/com/identidadevisual/service/ManualArtifactRegistry.java) e [VisualIdentityAgentService.java](../../src/main/java/br/com/identidadevisual/service/VisualIdentityAgentService.java).
- **Resolução aplicada:** Implementado rastreamento de último acesso (`touch`), expiração periódica `@Scheduled` (`app.session.ttl-minutes=120`) removendo sessões ADK, registros e arquivos em disco, além de exclusão recursiva de diretórios em `deleteSession`. Coberto por [SessionLifecycleManagerTest.java](../../src/test/java/br/com/identidadevisual/service/SessionLifecycleManagerTest.java).

### ✅ Resolvido na Fase A — Leitura HTTP sem limite em stream antes do truncamento

- **Onde:** [WebsiteExtractionTools.java#L365-L410](../../src/main/java/br/com/identidadevisual/tools/WebsiteExtractionTools.java#L365-L410).
- **Resolução aplicada:** `fetchText` agora utiliza `HttpResponse.BodyHandlers.ofInputStream()` com `try-with-resources` e `readBoundedUtf8(InputStream, int maxChars)`, interrompendo a leitura de rede assim que atinge o teto de bytes (`Math.max(1024, maxChars * 4)`). Coberto por [WebsiteExtractionToolsTest.java](../../src/test/java/br/com/identidadevisual/tools/WebsiteExtractionToolsTest.java).

### ✅ Resolvido na Fase B — Bloqueio de thread do servidor durante chamadas ao LLM

- **Onde:** [application.properties](../../src/main/resources/application.properties), [AgentProperties.java](../../src/main/java/br/com/identidadevisual/config/AgentProperties.java), [VisualIdentityAgentService.java](../../src/main/java/br/com/identidadevisual/service/VisualIdentityAgentService.java) e [AgentInteractionController.java](../../src/main/java/br/com/identidadevisual/controller/AgentInteractionController.java).
- **Resolução aplicada:** Habilitado `spring.threads.virtual.enabled=true` (Java 25), adicionado timeout configurável (`app.agent.turn-timeout-seconds=120`) via `.timeout(...)` no `Flowable`, criado endpoint SSE `POST /api/v1/sessions/{sessionId}/messages/stream` com Virtual Threads, adicionado `MDC` (`sessionId`/`userId`) e métricas Micrometer. Coberto por [VisualIdentityAgentServiceTest.java](../../src/test/java/br/com/identidadevisual/service/VisualIdentityAgentServiceTest.java).

### ✅ Resolvido na Fase B — God Class e fragilidade de formatação em `EditorialBrandManualGenerator`

- **Onde:** [EditorialBrandManualGenerator.java](../../src/main/java/br/com/identidadevisual/pdf/EditorialBrandManualGenerator.java), [EditorialTemplateSupport.java](../../src/main/java/br/com/identidadevisual/pdf/EditorialTemplateSupport.java), [EditorialIdentityPages.java](../../src/main/java/br/com/identidadevisual/pdf/EditorialIdentityPages.java), [EditorialBrandSystemPages.java](../../src/main/java/br/com/identidadevisual/pdf/EditorialBrandSystemPages.java), [EditorialDesignSystemPages.java](../../src/main/java/br/com/identidadevisual/pdf/EditorialDesignSystemPages.java), [EditorialApplicationsPages.java](../../src/main/java/br/com/identidadevisual/pdf/EditorialApplicationsPages.java), [editorial-manual.css](../../src/main/resources/templates/editorial-manual.css) e [editorial-manual-shell.xhtml](../../src/main/resources/templates/editorial-manual-shell.xhtml).
- **Resolução aplicada:** CSS e shell XHTML extraídos para `src/main/resources/templates/` com placeholders nomeados (`{{...}}`) e o gerador de `1.720` linhas dividido em 4 capítulos coesos + orquestrador de `99` linhas.

### ✅ Resolvido na Fase A — Race condition na entrega de referências pendentes

- **Onde:** [ReferenceFileRegistry.java#L27-L85](../../src/main/java/br/com/identidadevisual/service/ReferenceFileRegistry.java#L27-L85) e [ReferenceFileService.java#L140-L165](../../src/main/java/br/com/identidadevisual/service/ReferenceFileService.java#L140-L165).
- **Resolução aplicada:** `deliveredToConversation` foi convertido para `AtomicBoolean` e `consumePendingReferenceParts` agora executa `meta.markDeliveredIfPending()` (`compareAndSet(false, true)`) antes de anexar o artefato ao turno.

### ✅ Resolvido na Fase A — Risco de quebra de sintaxe/injeção em CSS e YAML gerados

- **Onde:** [BrandArtifactsGenerator.java#L148-L218](../../src/main/java/br/com/identidadevisual/pdf/BrandArtifactsGenerator.java#L148-L218) e `sanitizeCssComment` / `escapeCssQuoted` / `escapeYamlQuoted`.
- **Resolução aplicada:** Cabeçalhos comentados, nomes de fontes em `design-tokens.css` e valores com aspas duplas no frontmatter YAML de `DESIGN.md` agora passam por sanitização/escape dedicados. Coberto por [EditorialBrandManualGeneratorTest.java](../../src/test/java/br/com/identidadevisual/pdf/EditorialBrandManualGeneratorTest.java).

### ✅ Resolvido na Fase A — Validação de upload sem verificação de assinatura binária (*Magic Bytes*)

- **Onde:** [ReferenceFileService.java#L240-L315](../../src/main/java/br/com/identidadevisual/service/ReferenceFileService.java#L240-L315).
- **Resolução aplicada:** Adicionado `validateContentSignature`, validando assinaturas binárias de `PNG`, `JPEG`, `GIF`, `WEBP` e `PDF`, além de rejeitar bytes nulos/UTF-8 inválido em tipos textuais e exigir `<svg` em `image/svg+xml`. Coberto por [ReferenceFileServiceTest.java](../../src/test/java/br/com/identidadevisual/service/ReferenceFileServiceTest.java).

### Médio — Código duplicado, fórmulas divergentes e APIs depreciadas

- **✅ Resolvido na Fase B — Duplicação em `PdfManualGenerator`:** `normalizeHex`, `isLightColor`, `escapeXml` e `hasUnsafeCssValue` removidos e unificados via [ColorMath.java](../../src/main/java/br/com/identidadevisual/pdf/ColorMath.java) e [BrandArtifactsGenerator.java](../../src/main/java/br/com/identidadevisual/pdf/BrandArtifactsGenerator.java).
- **✅ Resolvido na Fase B/C — Limiar WCAG 2.1/2.2 e contraste perceptual:** [ColorMath.java#L134](../../src/main/java/br/com/identidadevisual/pdf/ColorMath.java#L134) atualizado para `0.04045` na linearização sRGB e `ColorMath.isLight` recalibrado na Fase C para `0.179` (ponto exato WCAG onde texto escuro supera `#FFFFFF` em fundos médios como `#D68E64`).
- **✅ Resolvido na Fase C — `ObjectMapper` por instância em `PdfManualTools`:** [PdfManualTools.java](../../src/main/java/br/com/identidadevisual/tools/PdfManualTools.java) consolidou `SPEC_MAPPER` estático compartilhado e `BrandArtifactsGenerator` utiliza `TOKENS_JSON_MAPPER` compartilhado.
- **Pendente (baixo impacto, bloqueio externo do ADK):**
  - [AdkWebUiConfig.java#L70-L74](../../src/main/java/br/com/identidadevisual/config/AdkWebUiConfig.java#L70-L74) mantém `extendMessageConverters` + `MappingJackson2HttpMessageConverter` enquanto `google-adk-dev` depender de Jackson 2 (`JsonBaseModel`).

### Baixo — Higiene de dependências, testes e nomes de app

- **✅ Resolvido na Fase A — Dependência não usada:** `org.projectlombok:lombok` removida do [pom.xml](../../pom.xml) (incluindo `annotationProcessorPaths` e `excludes`).
- **✅ Resolvido na Fase A — Caminho hardcoded em teste:** Bloco com caminho absoluto local removido de [EditorialBrandManualGeneratorTest.java](../../src/test/java/br/com/identidadevisual/pdf/EditorialBrandManualGeneratorTest.java).
- **✅ Resolvido na Fase A — Conflito no classpath de teste:** `com.vaadin.external.google:android-json` excluído de `spring-boot-starter-test` no [pom.xml](../../pom.xml); warning `Found multiple occurrences of org.json.JSONObject` eliminado do Surefire.
- **Pendente — Nomes distintos entre API REST e Dev UI:** [application.properties#L23](../../src/main/resources/application.properties#L23) define `app.agent.app-name=identidade-visual`, enquanto [AdkConfig.java#L103](../../src/main/java/br/com/identidadevisual/config/AdkConfig.java#L103) define `.name("identidade_visual_agent")`. A unificação (ou documentação explícita) evita confusão ao listar sessões criadas via REST vs. `/dev-ui/`.

---

## 5. Sugestões de Melhorias de Engenharia e Arquitetura

1. **Refatoração da Geração PDF com Templates Externos (JTE / Thymeleaf):**
   - Extrair as 16 páginas de `EditorialBrandManualGenerator` para templates XHTML + arquivos CSS dedicados em `src/main/resources/templates/`.
   - Consolidar `ColorMath`, `XmlEscaper` e `SvgSanitizer` em utilitários únicos, removendo duplicações de `PdfManualGenerator` e `BrandArtifactsGenerator`.
2. **Persistência Real e Gerenciamento de Ciclo de Vida:**
   - Adicionar abstração de armazenamento (com implementação local + TTL em disco/memória por padrão, e opção S3/GCS ou PostgreSQL para sessões em cluster).
   - Implementar limpeza automática agendada (`@Scheduled`) por TTL e limpeza efetiva de diretório em `deleteSession`.
3. **Execução Assíncrona, Virtual Threads e Streaming (SSE):**
   - Habilitar `spring.threads.virtual.enabled=true` para Java 25.
   - Criar endpoint `POST /api/v1/sessions/{sessionId}/messages/stream` (`text/event-stream`) emitindo eventos conforme o agente aciona ferramentas (*"Extraindo site..."*, *"Validando contraste WCAG..."*, *"Gerando PDF 16 páginas..."*, *"Executando QA visual..."*).
   - Configurar timeout explícito na chamada ao `Runner`.
4. **Segurança Corporativa e Controle de Custos:**
   - Suporte opcional a autenticação na API (`API Key` via filtro HTTP ou `OAuth2 Resource Server`), além de CORS configurável.
   - **Rate Limiting** por IP/`userId` (ex.: Bucket4j) especialmente em `/messages`, `/messages/multipart` e `extrairConteudoSite`, protegendo a cota do Gemini e a CPU usada na renderização PDF/PNG.
   - Adicionar `HEALTHCHECK` no `Dockerfile` apontando para `/actuator/health` e habilitar `management.endpoint.health.probes.enabled=true`.
5. **Observabilidade Estruturada:**
   - Adicionar `MDC` (`sessionId`, `userId`) por requisição e logar métricas de uso por turno (ferramentas chamadas, tempo de geração de PDF, tamanho dos artefatos).
   - Expor métricas Micrometer (`identidade.pdf.generation.duration`, `identidade.wcag.checks.total`, `identidade.site.extraction.errors`) no `/actuator/metrics`.
6. **Qualidade Contínua no CI:**
   - Adicionar `JaCoCo` (meta mínima 80% nas camadas `service`, `tools` e `pdf`), `Spotless` para formatação uniforme e `Trivy` / `OSV-Scanner` no pipeline de build para detectar novas CVEs automaticamente.

---

## 6. Acréscimos Funcionais Implementados (Fase C)

Todas as 6 capacidades funcionais projetadas foram implementadas e integradas ao agente:

1. **✅ Tool `extrairPaletaDeImagem(artifactName, maxCores)` (Visão + Determinismo):**
   - Implementada em [ColorPaletteExtractor.java](../../src/main/java/br/com/identidadevisual/pdf/ColorPaletteExtractor.java) e [ColorAndWcagTools.java](../../src/main/java/br/com/identidadevisual/tools/ColorAndWcagTools.java). Extrai de `3` a `8` cores dominantes reais via quantização **Median Cut** em imagens raster (`PNG`, `JPEG`, `WebP`, `GIF`) e análise de frequência HEX em `SVG`, já devolvendo RGB, CMYK, razão de contraste contra `#FFFFFF`/`#000000` e sugestão de papéis.
2. **✅ Tool `gerarPaletaHarmonica(corBaseHex, esquema, modo)`:**
   - Implementada em [ColorMath.java](../../src/main/java/br/com/identidadevisual/pdf/ColorMath.java) e [ColorAndWcagTools.java](../../src/main/java/br/com/identidadevisual/tools/ColorAndWcagTools.java). Gera escala tonal completa (`50` a `950`), harmonias (*complementar*, *análoga*, *tríade*, *split-complementar*, *monocromática*) e pares `bgCanvas`, `bgSurface`, `texto`, `textoSecundario`, `destaque` e `textoBotaoCta` para Light/Dark Mode ajustados deterministicamente via `ColorMath.ensureContrast` para **WCAG AA/AAA**.
3. **✅ Validador Pré-Renderização (`BrandManualSpecValidator`) + Tool `validarEspecificacaoManual`:**
   - Implementado em [BrandManualSpecValidator.java](../../src/main/java/br/com/identidadevisual/pdf/BrandManualSpecValidator.java) e exposto em [PdfManualTools.java](../../src/main/java/br/com/identidadevisual/tools/PdfManualTools.java). Avalia 8 pares principais WCAG antes de gerar o PDF (`ERROR` < `4.5:1` em texto / < `3.0:1` em destaque), sinaliza risco de overflow em 19 campos/listas da diagramação A4 paisagem (`WARNING`) e embute `validacaoPreRenderizacao` no retorno de `gerarManualEditorial16PaginasPdf`.
4. **✅ Entrega em "Brand Kit `.zip`" + W3C Design Tokens (`tokens.json`):**
   - Novo endpoint `GET /api/v1/sessions/{sessionId}/manuals/bundle.zip` em [AgentInteractionController.java](../../src/main/java/br/com/identidadevisual/controller/AgentInteractionController.java) e `buildManualsBundleZip` em [VisualIdentityAgentService.java](../../src/main/java/br/com/identidadevisual/service/VisualIdentityAgentService.java), empacotando PDF, `design-tokens-<slug>.css`, **`design-tokens-<slug>.tokens.json`** (W3C DTCG com `$type`/`$value`, gerado em [BrandArtifactsGenerator.java](../../src/main/java/br/com/identidadevisual/pdf/BrandArtifactsGenerator.java)), `DESIGN-<slug>.md`, monogramas Light/Dark SVG, logos horizontais Dark/Light/Mono SVG, previews PNG e `README-BRAND-KIT.txt`.
5. **✅ Tool `compararSitesConcorrentes(urls)`:**
   - Implementada em [WebsiteExtractionTools.java](../../src/main/java/br/com/identidadevisual/tools/WebsiteExtractionTools.java). Extrai até 4 URLs públicas com a mesma proteção anti-SSRF, consolidando paleta, fontes, raios, navegação, CTAs, `coresComuns`, `fontesComuns`, `distribuicaoTema` e `oportunidadesDiferenciacao`.
6. **✅ Suíte de Avaliação do Agente (ADK Evals):**
   - Implementada em [identidade-visual-evalset.json](../../src/test/resources/evals/identidade-visual-evalset.json) e [AgentTrajectoryEvalTest.java](../../src/test/java/br/com/identidadevisual/evals/AgentTrajectoryEvalTest.java), validando o contrato de `AdkConfig.SYSTEM_INSTRUCTION` e executando 3 cenários ponta a ponta no `Runner` real do Google ADK com todas as 10 ferramentas Java determinísticas, `SkillToolset` e `LoadArtifactsTool`.

---

## 7. Roadmap Priorizado (Esforço × Impacto)

```mermaid
flowchart LR
    A["Fase A: Quick Wins<br/>(Concluida)"] --> B["Fase B: Robustez de Producao<br/>(Concluida)"]
    B --> C["Fase C: Evolucao do Agente<br/>(Concluida)"]
```

| Fase | Ação | Impacto | Esforço | Status |
| :--- | :--- | :---: | :---: | :--- |
| **A — Quick Wins** | Corrigir isolamento por `userId` em `loadManualPdf` / registries (IDOR). | Crítico | Baixo | **✅ Concluído (16/12/2026)** |
| **A — Quick Wins** | Trocar `volatile boolean` por `AtomicBoolean` em `ReferenceFileMetadata`. | Médio | Baixo | **✅ Concluído (16/12/2026)** |
| **A — Quick Wins** | Limitar stream de leitura em bytes em `WebsiteExtractionTools.fetchText`. | Alto | Baixo | **✅ Concluído (16/12/2026)** |
| **A — Quick Wins** | Escapar strings em `generateDesignTokensCss` / `generateDesignMarkdown`, validar *magic bytes* em uploads, remover Lombok não usado, excluir `android-json` em teste e remover caminho hardcoded do teste. | Médio | Baixo | **✅ Concluído (16/12/2026)** |
| **A — Quick Wins** | Exportar também os logos horizontais SVG gerados por `BrandArtifactsGenerator.generateHorizontalLogoSvg` nos artefatos da Fase 3. | Alto | Baixo | **✅ Concluído (16/12/2026)** |
| **B — Produção** | Implementar TTL + remoção de arquivos no `deleteSession` + job `@Scheduled` de expiração. | Crítico | Médio | **✅ Concluído (16/12/2026)** |
| **B — Produção** | Quebrar `EditorialBrandManualGenerator` (`1.720` linhas) em módulos + templates CSS/XHTML externos e unificar `ColorMath`. | Alto | Alto | **✅ Concluído (16/12/2026)** |
| **B — Produção** | Habilitar Virtual Threads, timeout por turno, endpoint SSE de streaming, `HEALTHCHECK` Docker, métricas Micrometer e testes unitários para `VisualIdentityAgentService`/`ColorMath`/`AdkWebUiConfig`. | Alto | Médio | **✅ Concluído (16/12/2026)** |
| **B — Produção** | Adicionar autenticação configurável + Rate Limiting para proteção da API Gemini. | Alto | Médio | **✅ Concluído (16/12/2026)** |
| **C — Produto/Agente** | Criar tools `extrairPaletaDeImagem` e `gerarPaletaHarmonica` + `BrandManualSpecValidator`. | Alto | Médio | **✅ Concluído (16/12/2026)** |
| **C — Produto/Agente** | Adicionar Brand Kit `.zip` + formato W3C `tokens.json` + comparação de concorrentes + ADK Evals. | Alto | Médio | **✅ Concluído (16/12/2026)** |
