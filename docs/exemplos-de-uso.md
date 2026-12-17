# Exemplos Práticos e Didáticos de Uso

Este guia apresenta quatro cenários completos de uso do agente — desde a conversa interativa no navegador até scripts automatizados e boas práticas de *prompting*.

---

## Cenário 1 — Jornada Completa na ADK Web Dev UI (`/dev-ui/`)

A forma mais didática de experimentar o agente é pela interface visual integrada:

1. Inicie a aplicação e abra `http://localhost:8080/dev-ui/`.
2. No seletor de agente no topo, escolha **`identidade_visual_agent`**.
3. Crie uma nova sessão e envie uma mensagem inicial simples:

> *"Olá! Quero construir a identidade visual e o guia de estilo web da **Clínica Horizonte**, uma clínica de fisioterapia esportiva em Curitiba."*

### O que acontece nos bastidores
1. Na primeira mensagem, o agente chama `load_skill('identidade-visual')`.
2. Ele inicia a **Fase 1 (Bloco 1 — Diagnóstico do Negócio)** fazendo de 4 a 6 perguntas objetivas por vez.
3. Você responde naturalmente bloco a bloco (Blocos 1 → 5). Se não souber responder algum ponto (por exemplo, arquétipo ou valores), pode pedir sugestões: o agente propõe 2 ou 3 caminhos estratégicos.
4. Ao final do Bloco 5, o agente executa `analisarCorEContrasteWcag` e apresenta o **Checkpoint da Fase 2**:
   - Big Idea + 3 pilares estéticos;
   - 2 opções de paleta com códigos HEX, RGB, CMYK e notas WCAG AA/AAA;
   - Par tipográfico (Display + Corpo) e conceito de logotipo/*Above the Fold*;
   - Pergunta de validação: *"Essas diretrizes traduzem o posicionamento da marca? Deseja ajustar alguma cor, fonte ou conceito antes de eu gerar o PDF completo?"*
5. Você pode pedir ajustes (ex.: *"Gostei da Opção 2, mas quero modo claro como padrão e cantos arredondados de 8px"*) ou aprovar diretamente (*"Aprovado, pode gerar o manual completo"*).
6. Na **Fase 3**, o agente chama:
   - `gerarManualEditorial16PaginasPdf(specJson)` → gera o PDF de 16 páginas + CSS + `DESIGN.md` + SVG;
   - `renderizarPreviewPaginasPdf(artifactName, "1,5,8,12,15,16")` + `load_artifacts` → realiza a inspeção visual (QA);
   - Responde listando todos os artefatos com os respectivos caminhos de download.

> **Dica na Dev UI:** Na aba lateral de eventos/artefatos da Dev UI você consegue visualizar cada chamada de ferramenta (`extrairConteudoSite`, `analisarCorEContrasteWcag`, `gerarManualEditorial16PaginasPdf`) e abrir as imagens de preview PNG geradas durante o QA.

---

## Cenário 2 — Rebranding a Partir de um Site Existente (URL via API REST)

Quando a marca já possui um site (ou quer usar um concorrente/referência como contexto), basta informar a URL. O agente aciona `extrairConteudoSite(url)` automaticamente antes de propor qualquer direção.

```bash
# 1. Criar sessão
SESSION_ID=$(curl -s -X POST http://localhost:8080/api/v1/sessions \
  -H "Content-Type: application/json" \
  -d '{"userId":"rebranding-demo"}' | jq -r '.sessionId')

# 2. Enviar URL do site atual + objetivo de rebranding
curl -s -X POST "http://localhost:8080/api/v1/sessions/$SESSION_ID/messages" \
  -H "Content-Type: application/json" \
  -d '{
    "userId": "rebranding-demo",
    "message": "Nosso site atual e https://exemplo.com.br. Extraia o conteudo e os tokens atuais, mantenha nossos canais reais e proponha um alinhamento (Fase 2) para reposicionamento mais premium."
  }' | jq -r '.reply'
```

### Por que informar a URL ajuda?
- O agente captura **textos, seções, rotas, JSON-LD, canais reais** (`mailto:`, WhatsApp, Instagram, LinkedIn) e **CSS custom properties (`--*`)** reais, evitando inventar dados fictícios no manual.
- Se o site tiver `favicon.svg`, ele é salvo como `site-favicon.svg` e pode ser reutilizado ou evoluído em `monogramaSvgInline`.

---

## Cenário 3 — Envio de Arquivos de Referência Multimodais

Você tem duas estratégias equivalentes para anexar referências (logos em PNG/SVG, moodboards, prints, PDFs institucionais, `tokens.json`, `styles.css`):

### Estratégia A — Envio direto na mesma chamada (`POST /messages/multipart`)

Ideal quando você já quer mandar os arquivos junto com o pedido:

```bash
curl -s -X POST "http://localhost:8080/api/v1/sessions/$SESSION_ID/messages/multipart?userId=cliente-1" \
  -F 'message=Analise meu logo atual e o moodboard em anexo. Quero evoluir a marca mantendo a cor verde-floresta como primaria e ja seguir para o Checkpoint da Fase 2.' \
  -F 'files=@logo-atual.svg' \
  -F 'files=@moodboard.png' \
  -F 'files=@tokens-atuais.json' \
  -F 'descriptions=Logotipo vetorizado atual' \
  -F 'descriptions=Referencia de atmosfera e fotografia' \
  -F 'descriptions=Tokens CSS/JSON em uso no app' | jq .
```

### Estratégia B — Upload prévio (`POST /references`) + conversa em JSON (`POST /messages`)

Ideal para interfaces web onde o usuário arrasta os arquivos primeiro para uma área de anexos e envia a mensagem depois:

```bash
# Passo 1: Upload dos arquivos de referencia
curl -s -X POST "http://localhost:8080/api/v1/sessions/$SESSION_ID/references?userId=cliente-1" \
  -F 'files=@briefing-rascunho.md' \
  -F 'files=@paleta-antiga.png' \
  -F 'descriptions=Rascunho de briefing do cliente' \
  -F 'descriptions=Print da paleta antiga para comparacao'

# Passo 2: Conferir arquivos anexados na sessao
curl -s "http://localhost:8080/api/v1/sessions/$SESSION_ID/references?userId=cliente-1" | jq .

# Passo 3: Conversar normalmente via JSON (os anexos pendentes sao entregues ao modelo)
curl -s -X POST "http://localhost:8080/api/v1/sessions/$SESSION_ID/messages" \
  -H "Content-Type: application/json" \
  -d '{
    "userId": "cliente-1",
    "message": "Leia as referencias anexadas e apresente o Checkpoint da Fase 2."
  }' | jq -r '.reply'
```

---

## Cenário 4 — Automação Ponta a Ponta (Modo Direto / Integração)

Se você já possui o briefing completo em um sistema externo e deseja gerar o manual em poucos passos via API:

### Script Bash completo (gera e baixa todos os artefatos)

```bash
#!/usr/bin/env bash
set -euo pipefail

BASE_URL="http://localhost:8080"
USER_ID="automacao-1"

# 1. Criar sessao
SESSION_ID=$(curl -s -X POST "$BASE_URL/api/v1/sessions" \
  -H "Content-Type: application/json" \
  -d "{\"userId\":\"$USER_ID\"}" | jq -r '.sessionId')

echo "Sessao criada: $SESSION_ID"

# 2. Enviar briefing completo pedindo avanco direto para Fase 2 ou Fase 3
PAYLOAD=$(jq -n --arg uid "$USER_ID" '{
  userId: $uid,
  message: "Briefing completo — pode avancar direto para a Fase 3 e gerar o Manual Editorial de 16 paginas + artefatos:\n- Marca: Aurora Dados (consultoria de engenharia de dados e BI)\n- Tagline: Dados confiaveis, decisoes sem atrito.\n- Dominio: auroradados.com.br | E-mail: contato@auroradados.com.br\n- Publico: Diretores de Operacoes e CFOs de medio porte.\n- Direcao estetica: Modo dark padrao, estilo display sans, cantos 4px, primaria #0B1324, destaque dark #38BDF8, destaque light #0284C7.\n- Fontes: Sora (display) e Plus Jakarta Sans (corpo).\n- Site: gerar leads via diagnostico tecnico; CTA primario: Agendar diagnostico; CTA secundario: Ver arquitetura."
}')

RESPONSE=$(curl -s -X POST "$BASE_URL/api/v1/sessions/$SESSION_ID/messages" \
  -H "Content-Type: application/json" \
  -d "$PAYLOAD")

echo "--- Resposta do Agente ---"
echo "$RESPONSE" | jq -r '.reply'

echo "--- Ferramentas usadas ---"
echo "$RESPONSE" | jq -r '.toolsUsed[]'

# 3. Baixar todos os artefatos gerados (PDF, CSS, MD, SVG, previews PNG)
mkdir -p "./saida-$SESSION_ID"
for NAME in $(curl -s "$BASE_URL/api/v1/sessions/$SESSION_ID/manuals?userId=$USER_ID" | jq -r '.[].artifactName'); do
  echo "Baixando $NAME..."
  curl -s -o "./saida-$SESSION_ID/$NAME" \
    "$BASE_URL/api/v1/sessions/$SESSION_ID/manuals/$NAME?userId=$USER_ID"
done

echo "Arquivos salvos em ./saida-$SESSION_ID/"
ls -lh "./saida-$SESSION_ID/"
```

### Exemplo equivalente em Python (`requests`)

```python
import os
import requests

BASE_URL = "http://localhost:8080"
USER_ID = "python-client"

# 1. Criar sessão
session = requests.post(f"{BASE_URL}/api/v1/sessions", json={"userId": USER_ID}).json()
session_id = session["sessionId"]

# 2. Enviar mensagem inicial (ou multipart com files=[("files", open("logo.svg", "rb"))])
chat = requests.post(
    f"{BASE_URL}/api/v1/sessions/{session_id}/messages",
    json={
        "userId": USER_ID,
        "message": "Quero iniciar o Bloco 1 para a marca NovaVet (clinica veterinaria 24h em Campinas)."
    },
).json()

print("Ferramentas acionadas:", chat["toolsUsed"])
print("Resposta:\n", chat["reply"])

# 3. Após concluir Fase 2 e Fase 3, listar e baixar os artefatos
manuals = requests.get(
    f"{BASE_URL}/api/v1/sessions/{session_id}/manuals",
    params={"userId": USER_ID},
).json()

os.makedirs("downloads", exist_ok=True)
for item in manuals:
    r = requests.get(f"{BASE_URL}{item['downloadUrl']}", params={"userId": USER_ID})
    with open(os.path.join("downloads", item["artifactName"]), "wb") as f:
        f.write(r.content)
    print("Salvo:", item["artifactName"], f"({item['sizeBytes']} bytes)")
```

---

## Boas Práticas de Prompting para Melhores Manuais

| Situação | Como conduzir o agente |
| :--- | :--- |
| **Você ainda está descobrindo a marca** | Comece apenas com nome e segmento e deixe o agente guiar os **5 blocos** um por vez. |
| **Já tem site publicado** | Informe a **URL completa** na primeira mensagem para o agente extrair tokens, fontes, seções e contatos reais. |
| **Quer pular a entrevista** | Envie o briefing estruturado (marca, público, tom de voz, cores/restrições, objetivo do site) e peça explicitamente: *"pode avançar direto para a Fase 2"* (ou *"Fase 3"*). |
| **Quer evitar clichês ou cores específicas** | Deixe explícito no Bloco 4 (ex.: *"não quero roxo neon nem ilustrações 3D genéricas"*). |
| **Quer ajustar o resultado antes do PDF** | Use o **Checkpoint da Fase 2** para pedir troca de fonte, tema padrão (`dark`/`light`), raio de borda (`0px` a `16px`) ou contraste de botões. |
| **Quer gerar uma nova versão na mesma sessão** | Após baixar o PDF, peça ajustes específicos (*"mude a cor de destaque para #0F766E e gere a versão 1.1"*); o agente recalcula WCAG e gera novos artefatos. |
