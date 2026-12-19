# Configuração, Operação, Segurança e Troubleshooting

Guia completo de variáveis de ambiente, execução em produção, medidas de segurança implementadas e resolução de problemas comuns.

---

## 1. Variáveis de Ambiente e Propriedades

Configuradas em [application.properties](../src/main/resources/application.properties), [AgentProperties.java](../src/main/java/br/com/identidadevisual/config/AgentProperties.java), [docker-compose.yml](../docker-compose.yml) e [.env.example](../.env.example).

| Variável de Ambiente | Propriedade Spring | Padrão | Descrição |
| :--- | :--- | :--- | :--- |
| `GOOGLE_API_KEY` | *(lida pelo Google GenAI SDK)* | — | Chave da API do Google AI Studio (Gemini). |
| `GEMINI_API_KEY` | *(fallback no `docker-compose.yml`)* | — | Alias aceito no `docker-compose.yml`. |
| `GOOGLE_GENAI_USE_VERTEXAI` | *(lida pelo Google GenAI SDK)* | `false` | Defina `TRUE` para usar Vertex AI em vez de API Key. |
| `GOOGLE_CLOUD_PROJECT` | *(lida pelo Google GenAI SDK)* | — | ID do projeto GCP (quando usando Vertex AI). |
| `GOOGLE_CLOUD_LOCATION` | *(lida pelo Google GenAI SDK)* | — | Região GCP, ex.: `us-central1` (quando usando Vertex AI). |
| `ADK_MODEL` / `MODEL_NAME` | `app.agent.model` | `gemini-helium` | Modelo Gemini textual/orquestrador executado pelo `LlmAgent`. |
| `ADK_IMAGE_MODEL` / `IMAGE_MODEL_NAME` | `app.image.model` | `gemini-nano-banana-3` | Modelo usado para geração de logotipos, ícones, banners, posts sociais e direção visual. |
| `APP_IMAGE_GENERATION_ENABLED` | `app.image.enabled` | `true` | Habilita/desabilita a geração de imagens via Nano Banana 3 (quando `false`, usa fallback SVG). |
| `APP_IMAGE_DEFAULT_SIZE` | `app.image.default-size` | `1K` | Resolução padrão das imagens geradas (`1K`, `2K` ou `4K`). |
| `APP_IMAGE_TIMEOUT_SECONDS` | `app.image.timeout-seconds` | `60` | Timeout máximo (segundos) por imagem gerada. |
| `SERVER_PORT` | `server.port` | `8080` | Porta HTTP da aplicação Spring Boot. |
| `APP_SKILLS_PATH` | `app.agent.skills-path` | `skills` | Diretório lido pelo `LocalSkillSource` (`/app/skills` no container). |
| `APP_STORAGE_PATH` | `app.agent.storage-path` | `storage/manuals` | Diretório de persistência de artefatos (`/app/storage/manuals` no container). |
| `APP_DEV_UI_ENABLED` | `app.dev-ui.enabled` | `true` | Habilita/desabilita rotas estáticas e redirecionamentos da ADK Web Dev UI (`/dev-ui/`). **Recomenda-se `false` em produção.** |
| `APP_AGENT_TURN_TIMEOUT_SECONDS` | `app.agent.turn-timeout-seconds` | `180` | Timeout máximo (segundos) por turno do agente ADK. |
| `APP_SESSION_TTL_MINUTES` | `app.session.ttl-minutes` | `120` | Tempo de expiração (TTL) de sessões inativas em memória e disco. |
| `APP_SESSION_CLEANUP_INTERVAL_MS` | `app.session.cleanup-interval-ms` | `300000` | Intervalo de execução do job `@Scheduled` de expiração (`5 min`). |
| `APP_SESSION_CLEANUP_ENABLED` | `app.session.cleanup-enabled` | `true` | Habilita o agendamento de limpeza de TTL e buckets. |
| `APP_SECURITY_API_KEY_ENABLED` | `app.security.api-key-enabled` | `false` | Habilita autenticação por `X-API-Key` ou `Authorization: Bearer` em `/api/v1/**`. |
| `APP_SECURITY_API_KEY` | `app.security.api-key` | `""` | Chave secreta validada em tempo constante quando `api-key-enabled=true`. |
| `APP_SECURITY_RATE_LIMIT_ENABLED` | `app.security.rate-limit-enabled` | `true` | Habilita controle de taxa (*token bucket*) por cliente em `/api/v1/**`. |
| `APP_SECURITY_REQUESTS_PER_MINUTE` | `app.security.requests-per-minute` | `60` | Limite por minuto para endpoints gerais `/api/v1/**`. |
| `APP_SECURITY_CHAT_REQUESTS_PER_MINUTE` | `app.security.chat-requests-per-minute` | `15` | Limite por minuto para endpoints `/messages`, `/messages/multipart` e `/messages/stream`. |
| — | `spring.threads.virtual.enabled` | `true` | Habilita Virtual Threads (Java 25) no Spring Boot. |
| — | `management.endpoints.web.exposure.include` | `health,metrics,info` | Endpoints expostos do Actuator (inclui probes `liveness`/`readiness`). |
| — | `app.agent.app-name` | `identidade-visual` | Nome lógico da aplicação no Google ADK. |
| — | `app.agent.max-file-size-bytes` | `15728640` (`15 MB`) | Tamanho máximo validado por arquivo de referência no `ReferenceFileService`. |
| — | `spring.servlet.multipart.max-file-size` | `15MB` | Limite de arquivo individual no Spring Multipart. |
| — | `spring.servlet.multipart.max-request-size` | `50MB` | Limite total da requisição multipart. |
| `JAVA_OPTS` | *(entrypoint Docker)* | `-XX:+UseZGC -Xmx512m -Xms256m` | Opções da JVM no container. |

---

## 2. Execução Local e Deploy com Docker

### Execução local (Maven + JDK 25)

O projeto compila com **Java 25** (`<java.version>25</java.version>`). Se houver múltiplos JDKs instalados na máquina, garanta que `JAVA_HOME` aponte para o JDK 25:

```bash
export JAVA_HOME=/usr/lib/jvm/java-25-openjdk-amd64
export GOOGLE_API_KEY="sua_chave_gemini"
./mvnw spring-boot:run
```

### Build e execução em container (Produção)

O [Dockerfile](../Dockerfile) usa build multi-estágio (`eclipse-temurin:25-jdk` → `eclipse-temurin:25-jre`) e executa como usuário não-root `adkuser` (`UID 1001`).

Em produção, recomenda-se:
1. Definir `APP_DEV_UI_ENABLED=false` no `.env` para não expor `/dev-ui/` sem autenticação.
2. Opcionalmente desabilitar Swagger em produção (`SPRINGDOC_API_DOCS_ENABLED=false`, `SPRINGDOC_SWAGGER_UI_ENABLED=false`).
3. Manter o volume persistente `identidade_storage:/app/storage` mapeado no [docker-compose.yml](../docker-compose.yml).
4. Colocar a aplicação atrás de um proxy reverso TLS com autenticação (ex.: Nginx, Traefik ou Cloud Run IAM), já que a API REST não implementa autenticação própria.

```bash
docker compose up -d --build
```

---

## 3. Camadas de Segurança Implementadas

Além de manter as dependências livres de CVEs conhecidas no [pom.xml](../pom.xml), o código aplica defesa em profundidade nas fronteiras de entrada:

### A. Proteção contra SSRF em `extrairConteudoSite` ([WebsiteExtractionTools.java](../src/main/java/br/com/identidadevisual/tools/WebsiteExtractionTools.java))
- Aceita apenas esquemas `http` e `https`.
- Valida todos os IPs retornados por `InetAddress.getAllByName(host)`, bloqueando:
  - `localhost`, `.local`, `.internal`
  - Loopback (`127.0.0.0/8`, `::1`), `0.0.0.0/8`, `::`, multicast
  - Redes privadas IPv4 (`10.0.0.0/8`, `172.16.0.0/12`, `192.168.0.0/16`) e IPv6 ULA (`fc00::/7`)
  - CGNAT (`100.64.0.0/10`)
  - Link-local / Cloud Metadata (`169.254.0.0/16`, `fe80::/10`)
- Usa `HttpClient.Redirect.NEVER` e acompanha redirecionamentos manualmente (máximo **3 saltos**), revalidando cada cabeçalho `Location` antes de disparar a próxima requisição.
- Revalida também as URLs de folha de estilo CSS e `favicon.svg` antes de buscá-las.

### B. Sanitização de SVG/XHTML e isolamento do motor PDF
- **[BrandArtifactsGenerator.java](../src/main/java/br/com/identidadevisual/pdf/BrandArtifactsGenerator.java):** `sanitizeSvgDocument` remove elementos de risco (`script`, `foreignObject`, `color-profile`, `image`, `feImage`, `font`, `font-face*`, `iframe`, `object`, `embed`, `a`, `handler`, `set`, `animate*`), `<style>` com `@import` ou `url(...)` externo, atributos `xml:base`/`:base`, handlers `on*` e `href`/`xlink:href` externos (preservando apenas referências internas `#id`).
- **[PdfManualGenerator.java](../src/main/java/br/com/identidadevisual/pdf/PdfManualGenerator.java):** `sanitizeToXhtml` aplica sanitização equivalente sobre o HTML/SVG livre no modo legado.
- **[EditorialBrandManualGenerator.java](../src/main/java/br/com/identidadevisual/pdf/EditorialBrandManualGenerator.java):** configura `useUriResolver` para permitir **apenas** `data:image/png;base64,`, `data:image/jpeg;base64,` e `data:image/webp;base64,` (resolvidos exclusivamente a partir de artefatos isolados na sessão do usuário via `ResolvedBrandAssets`), mantendo bloqueio total a `http://`, `https://`, `file://` e `data:image/svg+xml`. As fontes continuam vindo exclusivamente do classpath via `BundledFontsRegistrar`.
- **[PdfManualGenerator.java](../src/main/java/br/com/identidadevisual/pdf/PdfManualGenerator.java):** no modo legado, mantém `builder.useUriResolver((baseUri, uri) -> null)` no OpenHTMLtoPDF, impedindo qualquer resolução externa ou acesso a `file://` durante a renderização pelo Batik/PDFBox.

### C. Proteção contra Path Traversal e uploads inválidos
- **[ReferenceFileService.java](../src/main/java/br/com/identidadevisual/service/ReferenceFileService.java):** sanitiza nomes de arquivo enviados (`sanitizeFilename`), valida whitelist estrita de tipos MIME/extensões e impõe limite por arquivo.
- **[ManualArtifactRegistry.java](../src/main/java/br/com/identidadevisual/service/ManualArtifactRegistry.java):** sanitiza `sessionId` e valida via `resolveWithin` que o caminho resolvido permanece dentro do diretório da sessão.

### D. Endurecimento da Dev UI, Autenticação, Rate Limiting e Ciclo de Vida
- **[AdkWebUiConfig.java](../src/main/java/br/com/identidadevisual/config/AdkWebUiConfig.java):** permite desabilitar `/dev-ui/**` e os redirecionamentos `/` → `/dev-ui/` via `APP_DEV_UI_ENABLED=false` mantendo os beans obrigatórios do ADK funcionando.
- **[ApiKeyAuthenticationFilter.java](../src/main/java/br/com/identidadevisual/security/ApiKeyAuthenticationFilter.java):** filtro opcional (`APP_SECURITY_API_KEY_ENABLED=true`) que exige `X-API-Key` ou `Authorization: Bearer <token>` em `/api/v1/**` usando comparação em tempo constante (`MessageDigest.isEqual`) e resposta `401` em RFC 7807.
- **[RateLimitingFilter.java](../src/main/java/br/com/identidadevisual/security/RateLimitingFilter.java):** *token bucket* por IP/tier (quota geral vs. `/messages*`) retornando `429 Too Many Requests` + `Retry-After` em RFC 7807.
- **[SessionLifecycleManager.java](../src/main/java/br/com/identidadevisual/service/SessionLifecycleManager.java):** expiração por TTL (`APP_SESSION_TTL_MINUTES`) com limpeza automática `@Scheduled` da memória e dos arquivos em disco.

---

## 4. Suíte de Testes Automatizados (`43` testes em `17` classes)

Execute toda a suíte com JDK 25:

```bash
JAVA_HOME=/usr/lib/jvm/java-25-openjdk-amd64 ./mvnw clean test
```

| Classe de Teste | O que valida |
| :--- | :--- |
| [SkillSourceVerificationTest.java](../src/test/java/br/com/identidadevisual/skills/SkillSourceVerificationTest.java) | Carregamento das 2 skills (`identidade-visual` e `frontend-design`) e estrutura da skill principal. |
| [BrandArtifactsW3cTokensTest.java](../src/test/java/br/com/identidadevisual/pdf/BrandArtifactsW3cTokensTest.java) | Geração de Design Tokens JSON no padrão W3C (`$type`/`$value`, escala tonal, fontes e dimensões). |
| [ColorMathTest.java](../src/test/java/br/com/identidadevisual/pdf/ColorMathTest.java) | Normalização HEX, conversões RGB/CMYK, limiar sRGB `0.04045`, limiar `isLight` `0.179` e badges WCAG. |
| [BrandManualSpecValidatorTest.java](../src/test/java/br/com/identidadevisual/pdf/BrandManualSpecValidatorTest.java) | Detecção pré-renderização de falhas WCAG (`ERROR`) e risco de overflow A4 (`WARNING`). |
| [EditorialBrandManualGeneratorTest.java](../src/test/java/br/com/identidadevisual/pdf/EditorialBrandManualGeneratorTest.java) | Geração exata de 16 páginas A4 Paisagem, escape CSS/YAML e sanitização de SVGs maliciosos. |
| [PdfManualGeneratorTest.java](../src/test/java/br/com/identidadevisual/pdf/PdfManualGeneratorTest.java) | Geração de PDF A4 retrato legado e sanitização de payloads HTML/SVG perigosos. |
| [PdfManualToolsTest.java](../src/test/java/br/com/identidadevisual/tools/PdfManualToolsTest.java) | Exportação do PDF + 8 artefatos complementares (CSS, W3C JSON, MD, 5 SVGs), validação pré-renderização e `bundleDownloadUrl` com escopo por `userId`. |
| [ColorAndWcagToolsTest.java](../src/test/java/br/com/identidadevisual/tools/ColorAndWcagToolsTest.java) | Conversões HEX/RGB/CMYK, WCAG AA/AAA, `extrairPaletaDeImagem` (PNG/SVG) e `gerarPaletaHarmonica`. |
| [WebsiteExtractionToolsTest.java](../src/test/java/br/com/identidadevisual/tools/WebsiteExtractionToolsTest.java) | Extração HTML/CSS/SVG, leitura limitada em stream, `compararSitesConcorrentes` e bloqueio SSRF. |
| [ManualArtifactRegistryTest.java](../src/test/java/br/com/identidadevisual/service/ManualArtifactRegistryTest.java) | Isolamento por `userId` e bloqueio de path traversal. |
| [ReferenceFileServiceTest.java](../src/test/java/br/com/identidadevisual/service/ReferenceFileServiceTest.java) | Isolamento por `userId`, entrega única, *magic bytes* e conversão multimodal. |
| [SessionLifecycleManagerTest.java](../src/test/java/br/com/identidadevisual/service/SessionLifecycleManagerTest.java) | Expiração por TTL removendo sessões ADK da memória e arquivos do disco. |
| [VisualIdentityAgentServiceTest.java](../src/test/java/br/com/identidadevisual/service/VisualIdentityAgentServiceTest.java) | Orquestração de turno, métricas Micrometer, streaming SSE, isolamento de download e limpeza em `deleteSession`. |
| [VisualIdentityControllerTest.java](../src/test/java/br/com/identidadevisual/controller/VisualIdentityControllerTest.java) | Testes de integração Spring Boot: `/api/v1/skills`, `/api-docs`, sessões, uploads, `bundle.zip`, `ProblemDetail` e `/dev-ui/`. |
| [AdkWebUiDisabledTest.java](../src/test/java/br/com/identidadevisual/controller/AdkWebUiDisabledTest.java) | Garantia de desativação de `/dev-ui` com `app.dev-ui.enabled=false`. |
| [AgentTrajectoryEvalTest.java](../src/test/java/br/com/identidadevisual/evals/AgentTrajectoryEvalTest.java) | Suíte ADK Evals validando contrato de prompt e 3 trajetórias ponta a ponta no `Runner` real. |
| [SecurityFiltersTest.java](../src/test/java/br/com/identidadevisual/security/SecurityFiltersTest.java) | Autenticação `X-API-Key`/Bearer (`401`) e Rate Limiting por tier (`429` + `Retry-After`). |

---

## 5. Troubleshooting

| Sintoma | Causa provável | Solução |
| :--- | :--- | :--- |
| `Fatal error compiling: error: release version 25 not supported` | `JAVA_HOME` está apontando para Java 21 ou anterior. | Exporte `JAVA_HOME=/usr/lib/jvm/java-25-openjdk-amd64` antes de rodar `./mvnw`. |
| Erro `502 Bad Gateway` (`agent-execution-error`) ao enviar mensagem | `GOOGLE_API_KEY` ausente/inválida ou `ADK_MODEL` indisponível na conta. | Verifique `.env` / variáveis de ambiente e teste com um modelo acessível na sua chave/projeto Vertex AI. |
| Erro `404` (`session-not-found`) após reiniciar a aplicação | Sessões ficam em memória (`InMemorySessionService`). | Crie uma nova sessão em `POST /api/v1/sessions` (os PDFs anteriores permanecem salvos em `storage/manuals/`). |
| `extrairConteudoSite` retorna `Enderecos de rede privada/local nao sao permitidos` | A URL informada resolve para IP local/privado/reservado (bloqueio anti-SSRF). | Use uma URL pública acessível na internet ou envie o HTML/CSS/SVG como arquivo de referência. |
| `NoClassDefFoundError` em teste após edição no IDE | Compilação incremental mista entre IDE e Maven. | Rode `./mvnw clean test` para limpar `target/` e recompilar todas as classes com `javac`. |
