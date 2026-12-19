# Documentação — Agente de Identidade Visual

Bem-vindo à documentação técnica e operacional do **Agente de Manual de Identidade Visual e Guia de Estilo Web**, uma aplicação Java + Spring Boot construída sobre o **Google Agent Development Kit (ADK)**.

O agente atua como **Diretor de Arte Sênior, Estrategista de Marca e Arquiteto de UI**, conduzindo clientes desde o diagnóstico de posicionamento até a entrega de um pacote completo e pronto para uso em produção:

- **Manual Editorial em PDF (16 páginas em A4 Paisagem)** com diagramação profissional, fontes embutidas, malha construtiva `8×8`, matriz WCAG 2.1, mockups Dark/Light, arquitetura de interface e guia de redes sociais (incorporando os ativos PNG gerados via Nano Banana 3, com fallback vetorial SVG).
- **Ativos Visuais PNG via Nano Banana 3 (`gemini-nano-banana-3`)**: logotipos dark/light (símbolo e horizontal), **6 ícones PNG individuais**, imagem de direção visual/fotográfica, banner OpenGraph (`16:9`) e post social opcional (`4:5`), organizados no Brand Kit `.zip`.
- **Tokens CSS & W3C JSON (`design-tokens-<slug>.css` e `design-tokens-<slug>.tokens.json`)** prontos para uso com suporte a `light-dark()`, `.light` / `.dark`, Tailwind v4 e Figma/Tokens Studio.
- **Especificação em Markdown (`DESIGN-<slug>.md`)** com frontmatter YAML, paleta, tabela de contraste WCAG e tipografia.
- **Logotipos vetoriais (`logo-monograma-dark/light-<slug>.svg` e `logo-horizontal-dark/light/mono-<slug>.svg`)** sanitizados em SVG puro como complemento/fallback + download único em **Brand Kit `.zip`**.
- **Previews em PNG (`preview-<base>-pXX.png`)** renderizados via Apache PDFBox para inspeção visual automatizada (QA) antes da resposta final.

---

## Mapa da Documentação

| Documento | O que você encontra |
| :--- | :--- |
| **[Arquitetura, Skills e Fluxo Consultivo](arquitetura-e-fluxo.md)** | Visão em camadas, diagramas Mermaid de arquitetura e sequência, fluxo das 3 Fases (Briefing → Checkpoint → PDF) e papel das 2 skills (`identidade-visual` e `frontend-design`). |
| **[Catálogo de Ferramentas ADK](ferramentas-adk.md)** | Detalhamento técnico das 12 ferramentas em Java (10 determinísticas + 2 de geração visual via Nano Banana 3) + `load_skill` e `load_artifacts`, com contratos, limites, exemplos JSON e schema do `BrandManualSpec`. |
| **[Referência da API REST e Erros](api-rest.md)** | Todos os endpoints HTTP (sessões, chat JSON/multipart, referências, manuais e skills), DTOs de requisição/resposta, exemplos `curl` e catálogo de erros RFC 7807 (`ProblemDetail`). |
| **[Exemplos Práticos e Didáticos de Uso](exemplos-de-uso.md)** | Passo a passo comentado: uso na ADK Web Dev UI (`/dev-ui/`), rebranding por URL, envio multimodal com referências, scripts Bash/Python e dicas de prompting. |
| **[Configuração, Operação e Segurança](configuracao-e-seguranca.md)** | Variáveis de ambiente, Google AI Studio vs. Vertex AI, Docker Compose em produção, camadas de hardening (anti-SSRF, sanitização SVG/HTML, Dev UI toggle) e troubleshooting. |
| **[Relatório de Qualidade e Evolução do Agente](reports/relatorio-qualidade-e-evolucao-agente.md)** | Auditoria técnica de qualidade do código, riscos identificados (isolamento, memória, concorrência), melhorias arquiteturais e roadmap de novas capacidades do agente. |

---

## Stack Técnica

| Componente | Tecnologia / Versão |
| :--- | :--- |
| Linguagem & Runtime | **Java 25** (`eclipse-temurin:25-jdk` / `25-jre`) |
| Framework Web | **Spring Boot 4.2.0** (Tomcat embarcado `11.0.29`, RFC 7807 `ProblemDetail`) |
| Framework de Agentes | **Google ADK `2.0.0`** (`google-adk` + `google-adk-dev`) |
| Modelo LLM textual / orquestrador | **`gemini-helium`** (configurável via `ADK_MODEL`) |
| Modelo de geração de imagens | **`gemini-nano-banana-3`** (configurável via `ADK_IMAGE_MODEL`) |
| Geração de PDF & SVG | **OpenHTMLtoPDF `1.2.7`** + **Apache PDFBox `3.0.8`** + **Apache Batik `1.20`** |
| Parsing & Sanitização | **Jsoup `1.24.1`** |
| Documentação OpenAPI | **SpringDoc OpenAPI `3.3.0`** (`/swagger-ui.html` e `/api-docs`) |

---

## Início Rápido (5 minutos)

### Opção A — Docker Compose (recomendado)

```bash
cp .env.example .env
# Edite .env e informe sua GOOGLE_API_KEY (ou credenciais Vertex AI)

docker compose up -d --build
```

### Opção B — Execução local com Maven Wrapper (JDK 25)

```bash
export GOOGLE_API_KEY="sua_chave_gemini_aqui"
export ADK_MODEL="gemini-helium"
export ADK_IMAGE_MODEL="gemini-nano-banana-3"

# Garanta que JAVA_HOME aponta para o JDK 25
./mvnw spring-boot:run
```

### URLs Principais após subir a aplicação

| Interface / Endpoint | URL | Finalidade |
| :--- | :--- | :--- |
| **Google ADK Web Dev UI** | `http://localhost:8080/dev-ui/` | Interface interativa de chat, inspeção de eventos, tool calls e artefatos (selecione `identidade_visual_agent`). |
| **Swagger UI** | `http://localhost:8080/swagger-ui.html` | Documentação interativa e testes dos endpoints `/api/v1/*`. |
| **OpenAPI JSON** | `http://localhost:8080/api-docs` | Especificação OpenAPI 3. |
| **Healthcheck (Actuator)** | `http://localhost:8080/actuator/health` | Verificação de saúde da aplicação para balanceadores e containers. |
