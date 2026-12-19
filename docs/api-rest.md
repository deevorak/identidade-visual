# Referência da API REST e Erros RFC 7807

A API expõe endpoints REST sob `/api/v1` para gerenciar sessões, enviar arquivos de referência, conversar com o agente e baixar os artefatos gerados. Toda a especificação interativa também está disponível em `/swagger-ui.html` (`/api-docs`).

---

## Resumo dos Endpoints

| Grupo | Método | Path | Descrição |
| :--- | :--- | :--- | :--- |
| **Sessões** | `POST` | `/api/v1/sessions` | Cria uma nova sessão de briefing (`201 Created`). |
| **Sessões** | `GET` | `/api/v1/sessions/{sessionId}` | Consulta detalhes, referências e manuais da sessão (`200 OK`). |
| **Sessões** | `DELETE` | `/api/v1/sessions/{sessionId}` | Remove a sessão e seus registros associados (`204 No Content`). |
| **Skills** | `GET` | `/api/v1/skills` | Lista as skills locais carregadas pelo ADK `SkillToolset` (`200 OK`). |
| **Chat** | `POST` | `/api/v1/sessions/{sessionId}/messages` | Envia mensagem JSON para o agente (`200 OK`). |
| **Chat** | `POST` | `/api/v1/sessions/{sessionId}/messages/stream` | Envia mensagem JSON com eventos progressivos via SSE (`text/event-stream`). |
| **Chat** | `POST` | `/api/v1/sessions/{sessionId}/messages/multipart` | Envia mensagem + arquivos de referência em `multipart/form-data` (`200 OK`). |
| **Referências** | `POST` | `/api/v1/sessions/{sessionId}/references` | Faz upload prévio de arquivos de referência (`201 Created`). |
| **Referências** | `GET` | `/api/v1/sessions/{sessionId}/references` | Lista os arquivos de referência da sessão (`200 OK`). |
| **Manuais** | `GET` | `/api/v1/sessions/{sessionId}/manuals` | Lista os artefatos gerados na sessão (`200 OK`). |
| **Manuais** | `GET` | `/api/v1/sessions/{sessionId}/manuals/{artifactName}` | Baixa o artefato gerado (`.pdf`, `.css`, `.md`, `.svg` ou `.png`). |

> **Observação sobre `userId`:** Quando omitido ou em branco, o `userId` assume o valor padrão `default-user`. As sessões são indexadas por `(appName, userId, sessionId)` — informe sempre o mesmo `userId` usado na criação da sessão.

---

## Detalhamento dos Endpoints

### 1. Criar Sessão — `POST /api/v1/sessions`

Corpo opcional (`application/json`):

```json
{
  "userId": "cliente-acme"
}
```

**Exemplo `curl`:**

```bash
curl -s -X POST http://localhost:8080/api/v1/sessions \
  -H "Content-Type: application/json" \
  -d '{"userId":"cliente-acme"}'
```

**Resposta (`201 Created` — `SessionResponse`):**

```json
{
  "sessionId": "5a8b9c12-7d34-4b90-8c1e-123456789abc",
  "userId": "cliente-acme",
  "appName": "identidade-visual",
  "availableSkills": ["frontend-design", "identidade-visual"],
  "referenceFiles": [],
  "generatedManuals": []
}
```

---

### 2. Consultar Sessão — `GET /api/v1/sessions/{sessionId}`

- **Query param:** `userId` (opcional, padrão `default-user`).

```bash
curl -s "http://localhost:8080/api/v1/sessions/5a8b9c12-7d34-4b90-8c1e-123456789abc?userId=cliente-acme"
```

Retorna `200 OK` com `SessionResponse` contendo `referenceFiles` e `generatedManuals` atualizados.

---

### 3. Remover Sessão — `DELETE /api/v1/sessions/{sessionId}`

- **Query param:** `userId` (opcional, padrão `default-user`).

```bash
curl -i -X DELETE "http://localhost:8080/api/v1/sessions/5a8b9c12-7d34-4b90-8c1e-123456789abc?userId=cliente-acme"
```

Retorna `204 No Content`.

---

### 4. Listar Skills — `GET /api/v1/skills`

```bash
curl -s http://localhost:8080/api/v1/skills
```

**Resposta (`200 OK` — `List<SkillSummaryResponse>`):**

```json
[
  {
    "name": "frontend-design",
    "description": "Guidance for distinctive, intentional visual design when building new UI or reshaping an existing one..."
  },
  {
    "name": "identidade-visual",
    "description": "Conduz uma entrevista consultiva por blocos para coletar tudo o que é necessário para construir a identidade visual..."
  }
]
```

---

### 5. Enviar Mensagem JSON — `POST /api/v1/sessions/{sessionId}/messages`

Corpo obrigatório (`application/json` — `ChatMessageRequest`):
- `message` (`String`, `@NotBlank`): mensagem ou resposta do usuário.
- `userId` (`String`, opcional): padrão `default-user`.

```bash
curl -s -X POST "http://localhost:8080/api/v1/sessions/$SESSION_ID/messages" \
  -H "Content-Type: application/json" \
  -d '{
    "userId": "cliente-acme",
    "message": "Quero criar a identidade visual da minha cafeteria artesanal chamada Brasa & Grao."
  }'
```

**Resposta (`200 OK` — `ChatResponse`):**

```json
{
  "sessionId": "5a8b9c12-7d34-4b90-8c1e-123456789abc",
  "userId": "cliente-acme",
  "reply": "Otimo! Vamos comecar pelo Bloco 1 — Diagnostico do Negocio...",
  "toolsUsed": ["load_skill"],
  "attachedReferences": [],
  "generatedManuals": []
}
```

> **Entrega automática de referências pendentes:** Se você enviou arquivos previamente via `POST /references`, eles serão injetados automaticamente como `Part`s multimodais nesta primeira chamada de mensagem (ou na próxima mensagem multipart) e marcados como entregues.

---

### 6. Enviar Mensagem com Arquivos (Multipart) — `POST /api/v1/sessions/{sessionId}/messages/multipart`

- **Consome:** `multipart/form-data`
- **Partes e parâmetros:**
  - `message` (`@RequestPart`, obrigatório, não pode estar em branco)
  - `files` (`@RequestPart`, opcional, lista de `MultipartFile`)
  - `userId` (`@RequestParam`, opcional, padrão `default-user`)
  - `descriptions` (`@RequestParam`, opcional, lista posicional de descrições alinhada a `files`)

```bash
curl -s -X POST "http://localhost:8080/api/v1/sessions/$SESSION_ID/messages/multipart?userId=cliente-acme" \
  -F 'message=Considere este moodboard e logo atual para iniciar o Bloco 1.' \
  -F 'files=@moodboard.png' \
  -F 'files=@logo-atual.svg' \
  -F 'descriptions=Atmosfera e paleta desejada' \
  -F 'descriptions=Logo atual para evolucao'
```

Retorna `200 OK` com `ChatResponse` incluindo `attachedReferences`.

---

### 6.1 Streaming Progressivo (SSE) — `POST /api/v1/sessions/{sessionId}/messages/stream`

- **Consome:** `application/json` (`ChatMessageRequest`)
- **Produz:** `text/event-stream`

Emite eventos progressivos enquanto o agente executa ferramentas e gera a resposta final:
- `event: tool_call` → `{"tool": "analisarCorEContrasteWcag"}`
- `event: message` → `{"text": "...", "finalResponse": false|true}`
- `event: done` → objeto completo `ChatResponse`
- `event: error` → `{"message": "..."}` em caso de falha durante a execução.

```bash
curl -N -X POST "http://localhost:8080/api/v1/sessions/$SESSION_ID/messages/stream" \
  -H "Content-Type: application/json" \
  -d '{"userId":"cliente-acme","message":"Gere o manual completo."}'
```

---

### 7. Upload Prévio de Referências — `POST /api/v1/sessions/{sessionId}/references`

- **Consome:** `multipart/form-data`
- **Partes e parâmetros:** `files` (obrigatório), `userId` (opcional, padrão `default-user`), `descriptions` (opcional).
- **Formatos aceitos:** `PNG`, `JPEG`, `WEBP`, `GIF`, `PDF`, `SVG`, `TXT`, `MD`, `CSS` e `JSON` (máx. `15 MB` por arquivo / `50 MB` por requisição).

```bash
curl -s -X POST "http://localhost:8080/api/v1/sessions/$SESSION_ID/references?userId=cliente-acme" \
  -F 'files=@tokens.json' \
  -F 'descriptions=Design tokens atuais do sistema'
```

**Resposta (`201 Created` — `List<ReferenceFileResponse>`):**

```json
[
  {
    "artifactName": "ref_8f31a2b4_tokens.json",
    "originalFilename": "tokens.json",
    "mimeType": "application/json",
    "sizeBytes": 1248,
    "description": "Design tokens atuais do sistema",
    "uploadedAt": "2026-12-16T21:40:00Z"
  }
]
```

---

### 8. Listar Referências — `GET /api/v1/sessions/{sessionId}/references`

```bash
curl -s "http://localhost:8080/api/v1/sessions/$SESSION_ID/references?userId=cliente-acme"
```

---

### 9. Listar Manuais e Artefatos Gerados — `GET /api/v1/sessions/{sessionId}/manuals`

```bash
curl -s "http://localhost:8080/api/v1/sessions/$SESSION_ID/manuals?userId=cliente-acme"
```

**Resposta (`200 OK` — `List<ManualArtifactResponse>`):**

```json
[
  {
    "artifactName": "manual-identidade-visual-brasa-e-grao-v1-0.pdf",
    "brandName": "Brasa & Grao",
    "version": "1.0",
    "sizeBytes": 184230,
    "downloadUrl": "/api/v1/sessions/5a8b9c12-.../manuals/manual-identidade-visual-brasa-e-grao-v1-0.pdf",
    "generatedAt": "2026-12-16T21:42:10Z"
  }
]
```

---

### 10. Baixar Artefato — `GET /api/v1/sessions/{sessionId}/manuals/{artifactName}`

- **Query param:** `userId` (opcional, padrão `default-user`).
- **Content-Type automático por extensão:**
  - `.css` → `text/css;charset=UTF-8`
  - `.json` → `application/json`
  - `.md` → `text/markdown;charset=UTF-8`
  - `.svg` → `image/svg+xml`
  - `.png` → `image/png`
  - `.jpg` / `.jpeg` → `image/jpeg`
  - `.webp` → `image/webp`
  - `.zip` → `application/zip`
  - outros (`.pdf`) → `application/pdf`
- Retorna `Content-Disposition: attachment; filename="<artifactName>"`.

```bash
curl -o manual.pdf \
  "http://localhost:8080/api/v1/sessions/$SESSION_ID/manuals/manual-identidade-visual-brasa-e-grao-v1-0.pdf?userId=cliente-acme"
```

---

### 10.1 Baixar Brand Kit Completo (`.zip`) — `GET /api/v1/sessions/{sessionId}/manuals/bundle.zip`

- **Query param:** `userId` (opcional, padrão `default-user`).
- **Produces:** `application/zip` (`Content-Disposition: attachment; filename="brand-kit-<slug>.zip"`).
- **Estrutura do arquivo ZIP:**
  - Raiz: PDF do manual, `DESIGN-<slug>.md` e `README-BRAND-KIT.txt` com manifesto de tamanhos.
  - `tokens/`: `design-tokens-<slug>.css` e `design-tokens-<slug>.tokens.json` (W3C DTCG).
  - `logos/`: variações vetoriais `.svg` (`logo-monograma-dark/light`, `logo-horizontal-dark/light/mono`) e logotipos raster PNG/JPEG/WebP gerados via Nano Banana 3 (`logo-simbolo-dark/light-<slug>.png`, `logo-horizontal-dark/light-<slug>.png`).
  - `icons/`: 6 ícones PNG individuais (`icone-01-*.png` a `icone-06-*.png`).
  - `banners/`: banners OpenGraph/Hero (`banner-*.png`).
  - `visuals/`: imagem de direção visual/fotográfica (`direcao-visual-*.png`) e peças sociais (`social-*.png`).
  - `previews/`: PNGs de inspeção visual renderizados na sessão (`preview-*.png`).

```bash
curl -o brand-kit.zip \
  "http://localhost:8080/api/v1/sessions/$SESSION_ID/manuals/bundle.zip?userId=cliente-acme"
```

---

## Erros Padronizados (RFC 7807 `ProblemDetail`)

A aplicação habilita `spring.mvc.problemdetails.enabled=true` e usa [GlobalExceptionHandler.java](../src/main/java/br/com/identidadevisual/exception/GlobalExceptionHandler.java) para retornar `application/problem+json`.

| HTTP Status | `type` | `title` | Quando ocorre |
| :--- | :--- | :--- | :--- |
| `400 Bad Request` | `urn:identidade-visual:error:invalid-reference-file` | `Arquivo de referencia invalido` | Arquivo vazio, extensão/MIME não suportado ou arquivo maior que `max-file-size-bytes`. |
| `400 Bad Request` | `urn:identidade-visual:error:validation-error` | `Erro de validacao nos dados enviados` | Falha em `@Valid` (ex.: `message` em branco em `ChatMessageRequest`); inclui propriedade `errors`. |
| `400 Bad Request` | `urn:identidade-visual:error:constraint-violation` | `Parametros da requisicao invalidos` | Violação de `@NotBlank` em `@RequestPart` / parâmetros do controller; inclui `errors`. |
| `400 Bad Request` | `urn:identidade-visual:error:invalid-argument` | `Requisicao invalida` | Argumento inválido (ex.: tentativa de path traversal no nome do artefato). |
| `401 Unauthorized` | `urn:identidade-visual:error:unauthorized` | `Autenticacao obrigatoria` | Quando `app.security.api-key-enabled=true` e `X-API-Key` / `Authorization: Bearer` está ausente ou inválido. |
| `404 Not Found` | `urn:identidade-visual:error:session-not-found` | `Sessao nao encontrada` | `sessionId` inexistente para o `userId` informado. |
| `404 Not Found` | `urn:identidade-visual:error:artifact-not-found` | `Artefato nao encontrado` | `artifactName` inexistente na sessão informada. |
| `413 Payload Too Large` | `urn:identidade-visual:error:file-too-large` | `Arquivo excede o tamanho maximo permitido` | Upload excede `spring.servlet.multipart.max-file-size` (`15MB`) ou `max-request-size` (`50MB`). |
| `429 Too Many Requests` | `urn:identidade-visual:error:rate-limit-exceeded` | `Limite de requisicoes excedido` | Quota por minuto excedida no `RateLimitingFilter` (inclui header `Retry-After`). |
| `500 Internal Server Error` | `urn:identidade-visual:error:manual-generation-error` | `Erro ao gerar manual PDF` | Falha interna de renderização PDF ou escrita em disco. |
| `500 Internal Server Error` | `urn:identidade-visual:error:internal-error` | `Erro interno inesperado` | Exceção não mapeada. |
| `502 Bad Gateway` | `urn:identidade-visual:error:agent-execution-error` | `Falha na execucao do agente ADK` | Erro na execução do `Runner` ou na comunicação com a API Gemini/Vertex AI. |

### Exemplo de resposta de erro (`400 Bad Request`)

```json
{
  "type": "urn:identidade-visual:error:validation-error",
  "title": "Erro de validacao nos dados enviados",
  "status": 400,
  "detail": "Um ou mais campos contem valores invalidos.",
  "instance": "/api/v1/sessions/5a8b9c12-.../messages",
  "timestamp": "2026-12-16T21:45:00.123456Z",
  "errors": [
    {
      "field": "message",
      "message": "A mensagem nao pode estar em branco."
    }
  ]
}
```
