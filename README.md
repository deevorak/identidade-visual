# Agente de Manual de Identidade Visual (Google ADK + Java 25 + Spring Boot 4.2)

Aplicacao REST em **Java 25** e **Spring Boot 4.2** utilizando o **Google Agent Development Kit (ADK)** (`google-adk:2.0.0`) para conduzir o processo consultivo de criacao de **Manual de Identidade Visual e Guia de Estilo Web** em PDF, com suporte multimodal a arquivos de referencia.

## Arquitetura e Recursos

- **Arquitetura Dual-Model (Gemini Helium + Nano Banana 3)**:
  - **Texto / Orquestracao ADK**: `gemini-helium` (configuravel via `ADK_MODEL`).
  - **Geracao e edicao de imagens**: `gemini-nano-banana-3` (configuravel via `ADK_IMAGE_MODEL`) para logotipos (simbolo e horizontal dark/light), 6 icones PNG individuais, banners (OpenGraph/Hero), posts sociais 4:5 e direcao visual.
- **Google ADK (`LlmAgent` + `Runner` + `LocalSkillSource` + `SkillToolset`)**:
  - Carrega a skill principal [skills/identidade-visual/SKILL.md](skills/identidade-visual/SKILL.md) (entrevista em 5 blocos, checkpoint da Fase 2 e manual em 9 secoes na Fase 3).
  - Carrega sob demanda a skill complementar em [skills/frontend-design/SKILL.md](skills/frontend-design/SKILL.md) (`frontend-design`).
- **Arquivos de Referencia Multimodais**:
  - Aceita imagens (`PNG`, `JPEG`, `WEBP`, `GIF`), `PDF`, `SVG`, textos/Markdown (`TXT`, `MD`) e design tokens (`CSS`, `JSON`).
  - Podem ser enviados previamente via `POST /api/v1/sessions/{sessionId}/references` ou anexados diretamente na mensagem em `POST /api/v1/sessions/{sessionId}/messages/multipart`.
  - Armazenados como artefatos ADK (`InMemoryArtifactService`) e inspecionaveis pelo agente via `LoadArtifactsTool` e `listarArquivosReferencia`.
- **Ferramentas Deterministicas ADK**:
  - `extrairConteudoSite`: extracao estruturada de HTML, metadados OG, JSON-LD, CSS tokens (`--*`), fontes, `favicon.svg` e canais de um site real.
  - `analisarCorEContrasteWcag`: conversao exata HEX/RGB/CMYK e calculo de contraste WCAG 2.1 (AA/AAA).
  - `listarArquivosReferencia`: listagem detalhada das referencias anexadas a sessao.
  - `gerarImagemMarca` e `gerarKitVisualMarca`: geracao de logotipos, icones individuais, banners, posts sociais e direcao visual via `gemini-nano-banana-3`, com suporte a evolucao de logo existente (`referenciaArtifactName`).
  - `gerarManualEditorial16PaginasPdf`: geracao de Manual Editorial completo de **16 paginas em A4 Paisagem** incorporando os ativos PNG gerados (com fallback vetorial SVG), fontes TTF embutidas, malha 8x8, matriz WCAG, mockups Dark/Light, design tokens CSS/W3C JSON e `DESIGN.md`.
  - `renderizarPreviewPaginasPdf`: renderizacao de paginas do PDF em PNG via PDFBox para inspecao visual (QA) pelo agente.
  - `gerarManualIdentidadeVisualPdf`: geracao de PDF A4 retrato a partir de HTML livre (modo legado).
- **Padroes da API e UI**:
  - **Google ADK Web Dev UI** em `http://localhost:8080/dev-ui/` (selecionando o agente `identidade_visual_agent`).
  - Documentacao interativa OpenAPI/Swagger UI em `/swagger-ui.html` (spec em `/api-docs`).
  - Tratamento de erros padronizado em **RFC 7807 (`ProblemDetail`)**.

## Configuracao e Execucao

1. Configure sua credencial Gemini (Google AI Studio) ou Vertex AI (veja `.env.example`):

```bash
export GOOGLE_API_KEY="sua_chave_gemini"
export ADK_MODEL="gemini-helium"
export ADK_IMAGE_MODEL="gemini-nano-banana-3"
```

2. Execute os testes automatizados:

```bash
./mvnw test
```

3. Inicie a aplicacao localmente ou via Docker Compose:

```bash
./mvnw spring-boot:run
# ou
docker compose up -d --build
```

Acesse:
- **ADK Web Dev UI**: `http://localhost:8080/dev-ui/`
- **Swagger UI**: `http://localhost:8080/swagger-ui.html`

## Fluxo de Uso via `curl`

### 1. Criar sessao

```bash
SESSION_ID=$(curl -s -X POST http://localhost:8080/api/v1/sessions \
  -H "Content-Type: application/json" \
  -d '{"userId":"cliente-1"}' | jq -r '.sessionId')
echo "Sessao: $SESSION_ID"
```

### 2. Enviar mensagem com arquivos de referencia (multipart)

```bash
curl -X POST "http://localhost:8080/api/v1/sessions/$SESSION_ID/messages/multipart?userId=cliente-1" \
  -F 'message=Ola! Quero criar o manual de identidade visual da cafeteria Brasa & Grao seguindo essas referencias.' \
  -F 'files=@moodboard.png' \
  -F 'descriptions=Paleta e atmosfera desejada'
```

### 3. Ou enviar referencias antes e conversar em JSON

```bash
curl -X POST "http://localhost:8080/api/v1/sessions/$SESSION_ID/references?userId=cliente-1" \
  -F 'files=@logo-atual.svg' \
  -F 'descriptions=Logotipo atual para evolucao'

curl -X POST "http://localhost:8080/api/v1/sessions/$SESSION_ID/messages" \
  -H "Content-Type: application/json" \
  -d '{"userId":"cliente-1","message":"Analise o logo enviado e inicie o Bloco 1 do briefing."}'
```

### 4. Listar e baixar o Manual PDF gerado

```bash
curl "http://localhost:8080/api/v1/sessions/$SESSION_ID/manuals?userId=cliente-1"

curl -o manual.pdf \
  "http://localhost:8080/api/v1/sessions/$SESSION_ID/manuals/manual-identidade-visual-brasa-e-grao-v1-0.pdf?userId=cliente-1"
```

## Documentacao Completa

Consulte a pasta `docs/` para guias detalhados e exemplos passo a passo:

- [Indice Geral e Inicio Rapido](docs/README.md)
- [Arquitetura, Skills e Fluxo Consultivo](docs/arquitetura-e-fluxo.md)
- [Catalogo de Ferramentas ADK](docs/ferramentas-adk.md)
- [Referencia da API REST e Erros RFC 7807](docs/api-rest.md)
- [Exemplos Praticos e Didaticos de Uso](docs/exemplos-de-uso.md)
- [Configuracao, Operacao, Seguranca e Troubleshooting](docs/configuracao-e-seguranca.md)
