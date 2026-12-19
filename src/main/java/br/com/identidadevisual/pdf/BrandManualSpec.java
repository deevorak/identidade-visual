package br.com.identidadevisual.pdf;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Schema estruturado que alimenta o gerador editorial de 16 paginas (A4 Paisagem)
 * e os artefatos complementares (design-tokens.css, DESIGN.md, logos SVG).
 * Todos os campos sao opcionais e possuem fallbacks inteligentes.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record BrandManualSpec(
        // Identificacao
        String nomeMarca,
        String subtitulo,
        String versao,
        String data,
        String titular,
        String posicionamento,
        String escopo,
        String tagline,
        String dominio,
        String email,
        String telefone,
        String instagram,
        String linkedin,
        String localizacao,

        // Direcao Estetica
        String modoPadrao,       // "dark" ou "light"
        String estiloDisplay,    // "sans" ou "serif"
        Integer raioBordaPx,     // 0 a 12
        String bigIdea,
        String descricaoBigIdea,
        List<ItemDesc> pilaresEsteticos,
        List<ItemAlvo> diferenciacao,

        // Estrategia & Identidade Verbal
        String missao,
        String visao,
        String propostaValor,
        List<ItemDesc> valores,
        String personaPerfil,
        List<String> personaBadges,
        List<String> personaDores,
        List<String> personaDesejos,
        String personaCanais,
        String arquetipo,
        String arquetipoResumo,
        List<String> adjetivos,
        List<ItemDesc> regrasVoz,
        List<MicrocopyRow> microcopy,
        String notaGovernanca,
        String tituloCompliance,
        String textoCompliance,

        // Logotipo
        String monogramaLetras,
        String monogramaSvgInline,
        List<String> wordmarkLinhas,
        String wordmarkDescritor,
        String conceitoSimbolo,
        String conceitoWordmark,
        String regraTerceirosOuCredencial,

        // Paleta Cromatica
        String primaria,
        String secundaria,
        String destaqueLight,
        String destaqueDark,
        String accentSecundarioLight,
        String accentSecundarioDark,
        String bgCanvasLight,
        String bgSurfaceLight,
        String bgCanvasDark,
        String bgSurfaceDark,
        String bgCardDark,
        String textoLight,
        String textoDark,
        String mutedLight,
        String mutedDark,
        String sucessoLight,
        String sucessoDark,
        String erroLight,
        String erroDark,
        String pantonePrimaria,
        String pantoneSecundaria,
        String pantoneDestaqueLight,
        String pantoneDestaqueDark,

        // Tipografia
        String fonteDisplay,
        String fonteDisplayPesos,
        String fonteDisplayDesc,
        String fonteCorpo,
        String fonteCorpoPesos,
        String fonteCorpoDesc,
        String licencaCarregamento,
        List<ScaleRow> escalaTipografica,

        // Direcao Visual & Iconografia
        String grafismosDescricao,
        String iconografiaDescricao,
        List<String> iconesLabels,
        List<ItemDesc> direcaoImagemSpecs,
        List<String> sempreBuscar,
        List<String> evitarCompletamente,

        // Web UX & Arquitetura
        List<String> navLinks,
        String heroH1,
        String heroSubtitulo,
        String ctaPrimario,
        String ctaSecundario,
        List<String> provasHero,
        List<ItemDesc> anatomiaHero,
        List<RotaItem> rotasSite,
        List<SecaoHomeItem> secoesHome,
        List<ItemDesc> regrasEscaneabilidade,
        String frameworkIntegracao,

        // Social & E-mail
        String ogHeadline,
        String ogSubtitulo,
        String instagramHandle,
        String slide1Eyebrow,
        String slide1Titulo,
        String slide1Subtitulo,
        String slide2Titulo,
        String slide2Texto,
        String slide3Titulo,
        String slide3Cta,
        List<String> regrasSociais,
        String rodapeEmail,

        // Ativos Visuais Raster (Nano Banana 3) — opcional
        BrandVisualAssets ativosVisuais
) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record BrandVisualAssets(
            String logoSimboloDark,
            String logoSimboloLight,
            String logoHorizontalDark,
            String logoHorizontalLight,
            List<String> icones,
            String direcaoVisual,
            String bannerOg,
            String socialPost
    ) {}

    public BrandManualSpec(
            String nomeMarca, String subtitulo, String versao, String data, String titular, String posicionamento,
            String escopo, String tagline, String dominio, String email, String telefone, String instagram,
            String linkedin, String localizacao, String modoPadrao, String estiloDisplay, Integer raioBordaPx,
            String bigIdea, String descricaoBigIdea, List<ItemDesc> pilaresEsteticos, List<ItemAlvo> diferenciacao,
            String missao, String visao, String propostaValor, List<ItemDesc> valores, String personaPerfil,
            List<String> personaBadges, List<String> personaDores, List<String> personaDesejos, String personaCanais,
            String arquetipo, String arquetipoResumo, List<String> adjetivos, List<ItemDesc> regrasVoz,
            List<MicrocopyRow> microcopy, String notaGovernanca, String tituloCompliance, String textoCompliance,
            String monogramaLetras, String monogramaSvgInline, List<String> wordmarkLinhas, String wordmarkDescritor,
            String conceitoSimbolo, String conceitoWordmark, String regraTerceirosOuCredencial,
            String primaria, String secundaria, String destaqueLight, String destaqueDark,
            String accentSecundarioLight, String accentSecundarioDark, String bgCanvasLight, String bgSurfaceLight,
            String bgCanvasDark, String bgSurfaceDark, String bgCardDark, String textoLight, String textoDark,
            String mutedLight, String mutedDark, String sucessoLight, String sucessoDark, String erroLight, String erroDark,
            String pantonePrimaria, String pantoneSecundaria, String pantoneDestaqueLight, String pantoneDestaqueDark,
            String fonteDisplay, String fonteDisplayPesos, String fonteDisplayDesc,
            String fonteCorpo, String fonteCorpoPesos, String fonteCorpoDesc,
            String licencaCarregamento, List<ScaleRow> escalaTipografica,
            String grafismosDescricao, String iconografiaDescricao, List<String> iconesLabels,
            List<ItemDesc> direcaoImagemSpecs, List<String> sempreBuscar, List<String> evitarCompletamente,
            List<String> navLinks, String heroH1, String heroSubtitulo, String ctaPrimario, String ctaSecundario,
            List<String> provasHero, List<ItemDesc> anatomiaHero, List<RotaItem> rotasSite,
            List<SecaoHomeItem> secoesHome, List<ItemDesc> regrasEscaneabilidade, String frameworkIntegracao,
            String ogHeadline, String ogSubtitulo, String instagramHandle, String slide1Eyebrow, String slide1Titulo,
            String slide1Subtitulo, String slide2Titulo, String slide2Texto, String slide3Titulo, String slide3Cta,
            List<String> regrasSociais, String rodapeEmail
    ) {
        this(
                nomeMarca, subtitulo, versao, data, titular, posicionamento, escopo, tagline, dominio, email,
                telefone, instagram, linkedin, localizacao, modoPadrao, estiloDisplay, raioBordaPx, bigIdea,
                descricaoBigIdea, pilaresEsteticos, diferenciacao, missao, visao, propostaValor, valores,
                personaPerfil, personaBadges, personaDores, personaDesejos, personaCanais, arquetipo, arquetipoResumo,
                adjetivos, regrasVoz, microcopy, notaGovernanca, tituloCompliance, textoCompliance, monogramaLetras,
                monogramaSvgInline, wordmarkLinhas, wordmarkDescritor, conceitoSimbolo, conceitoWordmark,
                regraTerceirosOuCredencial, primaria, secundaria, destaqueLight, destaqueDark, accentSecundarioLight,
                accentSecundarioDark, bgCanvasLight, bgSurfaceLight, bgCanvasDark, bgSurfaceDark, bgCardDark,
                textoLight, textoDark, mutedLight, mutedDark, sucessoLight, sucessoDark, erroLight, erroDark,
                pantonePrimaria, pantoneSecundaria, pantoneDestaqueLight, pantoneDestaqueDark, fonteDisplay,
                fonteDisplayPesos, fonteDisplayDesc, fonteCorpo, fonteCorpoPesos, fonteCorpoDesc, licencaCarregamento,
                escalaTipografica, grafismosDescricao, iconografiaDescricao, iconesLabels, direcaoImagemSpecs,
                sempreBuscar, evitarCompletamente, navLinks, heroH1, heroSubtitulo, ctaPrimario, ctaSecundario,
                provasHero, anatomiaHero, rotasSite, secoesHome, regrasEscaneabilidade, frameworkIntegracao,
                ogHeadline, ogSubtitulo, instagramHandle, slide1Eyebrow, slide1Titulo, slide1Subtitulo, slide2Titulo,
                slide2Texto, slide3Titulo, slide3Cta, regrasSociais, rodapeEmail, null
        );
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ItemDesc(String titulo, String descricao) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ItemAlvo(String alvo, String texto) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record MicrocopyRow(String contexto, String evitar, String usar) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ScaleRow(String nivel, String familiaPeso, String tamanho, String lineTrack, String exemplo) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record RotaItem(String rota, String descricao) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SecaoHomeItem(String titulo, String descricao, Boolean escuro) {}

    public BrandManualSpec resolved() {
        String brand = or(nomeMarca, "Marca");
        String initials = or(monogramaLetras, deriveInitials(brand));
        boolean darkFirst = "dark".equalsIgnoreCase(or(modoPadrao, "light"));
        boolean serifDisplay = "serif".equalsIgnoreCase(or(estiloDisplay, "sans"));
        int radius = raioBordaPx != null ? Math.max(0, Math.min(16, raioBordaPx)) : (darkFirst ? 0 : 6);

        String cPrim = ColorMath.normalizeHex(primaria, darkFirst ? "#060D1A" : "#14342B");
        String cSec = ColorMath.normalizeHex(secundaria, darkFirst ? "#334155" : "#465550");
        String cAccL = ColorMath.normalizeHex(destaqueLight, darkFirst ? "#0284C7" : "#9E532C");
        String cAccD = ColorMath.normalizeHex(destaqueDark, darkFirst ? "#38BDF8" : "#D68E64");
        String cAcc2L = ColorMath.normalizeHex(accentSecundarioLight, "#0F766E");
        String cAcc2D = ColorMath.normalizeHex(accentSecundarioDark, "#2DD4BF");

        String cBgL = ColorMath.normalizeHex(bgCanvasLight, "#F8FAFC");
        String cSurfL = ColorMath.normalizeHex(bgSurfaceLight, "#F1F5F9");
        String cBgD = ColorMath.normalizeHex(bgCanvasDark, "#060D1A");
        String cSurfD = ColorMath.normalizeHex(bgSurfaceDark, "#0D1628");
        String cCardD = ColorMath.normalizeHex(bgCardDark, "#132038");

        String cTxtL = ColorMath.normalizeHex(textoLight, "#0F172A");
        String cTxtD = ColorMath.normalizeHex(textoDark, "#F8FAFC");
        String cMutL = ColorMath.normalizeHex(mutedLight, "#475569");
        String cMutD = ColorMath.normalizeHex(mutedDark, "#94A3B8");

        String cSucL = ColorMath.normalizeHex(sucessoLight, "#0F766E");
        String cSucD = ColorMath.normalizeHex(sucessoDark, "#2DD4BF");
        String cErrL = ColorMath.normalizeHex(erroLight, "#B91C1C");
        String cErrD = ColorMath.normalizeHex(erroDark, "#FFB4AB");

        String dispFont = or(fonteDisplay, serifDisplay ? "Newsreader" : "Sora");
        String bodyFont = or(fonteCorpo, "Plus Jakarta Sans");
        String todayMonth = LocalDate.now().format(DateTimeFormatter.ofPattern("MMMM 'de' yyyy", Locale.forLanguageTag("pt-BR")));
        String capMonth = todayMonth.substring(0, 1).toUpperCase(Locale.ROOT) + todayMonth.substring(1);

        List<String> wmLines = (wordmarkLinhas != null && !wordmarkLinhas.isEmpty())
                ? wordmarkLinhas
                : List.of(brand.toUpperCase(Locale.ROOT));

        return new BrandManualSpec(
                brand,
                or(subtitulo, "Manual de Identidade Visual e Diretrizes Web"),
                or(versao, "1.0"),
                or(data, capMonth),
                or(titular, brand),
                or(posicionamento, or(bigIdea, "Identidade Estruturada")),
                or(escopo, "Brand Style Guide + Design System Web (Light/Dark)"),
                or(tagline, "Clareza estratégica e precisão visual em cada ponto de contato."),
                or(dominio, "marca.com.br"),
                or(email, "contato@" + or(dominio, "marca.com.br")),
                or(telefone, "+55 11 99999-0000"),
                or(instagram, "@" + initials.toLowerCase(Locale.ROOT) + "_oficial"),
                or(linkedin, "linkedin.com/company/" + initials.toLowerCase(Locale.ROOT)),
                or(localizacao, "Brasil · Atendimento Nacional"),

                darkFirst ? "dark" : "light",
                serifDisplay ? "serif" : "sans",
                radius,
                or(bigIdea, "Arquitetura da Clareza"),
                or(descricaoBigIdea, "Sistema visual que une autoridade técnica, alta legibilidade e consistência entre marca institucional e interface web."),
                orList(pilaresEsteticos, List.of(
                        new ItemDesc("01 · Sobriedade e Foco", "Superfícies respiráveis com alto contraste e zero ruído visual."),
                        new ItemDesc("02 · Precisão Estrutural", "Grid modular 4px/8px, bordas consistentes (" + radius + "px) e hierarquia clara."),
                        new ItemDesc("03 · Presença Consultiva", "Acentos de ação bem definidos para conduzir leitura e conversão.")
                )),
                orList(diferenciacao, List.of(
                        new ItemAlvo("Contra concorrentes genéricos", "Evita templates padronizados, frieza excessiva e falta de identidade verbal."),
                        new ItemAlvo("Contra excessos visuais", "Rejeita promessas sensacionalistas, poluição gráfica e baixo contraste.")
                )),

                or(missao, "Entregar soluções claras, confiáveis e orientadas a resultado real para cada cliente."),
                or(visao, "Ser referência no segmento pela excelência técnica, transparência e consistência de entrega."),
                or(propostaValor, "Atendimento especializado com método claro, execução rigorosa e foco em impacto mensurável."),
                orList(valores, List.of(
                        new ItemDesc("Clareza radical", "comunicação objetiva e transparente."),
                        new ItemDesc("Rigor técnico", "decisões sustentadas por método."),
                        new ItemDesc("Autonomia", "soluções duradouras sem dependências artificiais."),
                        new ItemDesc("Acessibilidade", "leitura confortável em qualquer tela."),
                        new ItemDesc("Consistência", "mesma assinatura em todos os canais.")
                )),
                or(personaPerfil, "Decisores e empresas que buscam parceiro confiável, comunicação direta e execução de alta qualidade."),
                orList(personaBadges, List.of("DECISOR B2B / PME", "ATENDIMENTO DIRETO")),
                orList(personaDores, List.of(
                        "Falta de clareza e previsibilidade nas entregas.",
                        "Processos fragmentados que consomem tempo da equipe.",
                        "Comunicação genérica que não transmite confiança."
                )),
                orList(personaDesejos, List.of(
                        "Solução estruturada e confiável desde o primeiro contato.",
                        "Interlocutor experiente que fale a língua do negócio.",
                        "Crescimento sustentável com autonomia."
                )),
                or(personaCanais, "Site oficial, WhatsApp direto, LinkedIn, Instagram e indicações."),
                or(arquetipo, "Sábio + Parceiro Estratégico"),
                or(arquetipoResumo, "Combina domínio técnico com proximidade prática para orientar decisões seguras."),
                orList(adjetivos, List.of("Clara", "Direta", "Confiável", "Estratégica", "Íntegra")),
                orList(regrasVoz, List.of(
                        new ItemDesc("Direto ao ponto", "Respeitar o tempo do leitor com frases curtas."),
                        new ItemDesc("Didático sem jargões", "Traduzir termos técnicos em benefício concreto."),
                        new ItemDesc("Baseado em evidências", "Substituir adjetivos vagos por fatos e entregas."),
                        new ItemDesc("Postura transparente", "Explicar escopo, limites e próximos passos.")
                )),
                orList(microcopy, List.of(
                        new MicrocopyRow("Hero (H1)", "Soluções incríveis para transformar tudo agora.", or(heroH1, or(tagline, brand))),
                        new MicrocopyRow("Botão CTA", "Clique aqui / Saiba mais", or(ctaPrimario, "Agendar conversa")),
                        new MicrocopyRow("Subtítulo", "Atendimento completo em diversas áreas.", or(heroSubtitulo, or(propostaValor, ""))),
                        new MicrocopyRow("Objeção", "Somos diferentes dos concorrentes ruins.", "Processo estruturado, escopo claro e acompanhamento direto."),
                        new MicrocopyRow("Erro Form", "Erro 400: inválido.", "Informe um e-mail válido para continuar."),
                        new MicrocopyRow("Conformidade", "Resultados garantidos em 24h.", "Análise personalizada conforme escopo e política de privacidade.")
                )),
                or(notaGovernanca, "Este documento rege a aplicação da marca e dos tokens digitais da empresa."),
                or(tituloCompliance, "GOVERNANÇA, PRIVACIDADE & BOAS PRÁTICAS"),
                or(textoCompliance, "Respeitar integralmente as diretrizes de privacidade (LGPD), evitar promessas absolutas sem base técnica e preservar o contraste mínimo WCAG AA em todos os pontos de contato."),

                initials,
                monogramaSvgInline,
                wmLines,
                or(wordmarkDescritor, "IDENTIDADE & ESTRATÉGIA"),
                or(conceitoSimbolo, "Monograma geométrico " + initials + " construído em malha modular 8×8 com barra de acento representando base sólida e precisão."),
                or(conceitoWordmark, "Tipografia de alta legibilidade em caixa alta com espaçamento controlado para presença forte do favicon 16×16px até banners."),
                or(regraTerceirosOuCredencial, "Logotipos de parceiros ou tecnologias de apoio devem ser exibidos em caixas neutras uniformes com nota de propriedade no rodapé."),

                cPrim, cSec, cAccL, cAccD, cAcc2L, cAcc2D,
                cBgL, cSurfL, cBgD, cSurfD, cCardD,
                cTxtL, cTxtD, cMutL, cMutD,
                cSucL, cSucD, cErrL, cErrD,
                or(pantonePrimaria, "Pantone Ref. Primária"),
                or(pantoneSecundaria, "Pantone Ref. Secundária"),
                or(pantoneDestaqueLight, "Pantone Ref. CTA Light"),
                or(pantoneDestaqueDark, "Pantone Ref. CTA Dark"),

                dispFont,
                or(fonteDisplayPesos, "500 · 600 · 700"),
                or(fonteDisplayDesc, "Fonte principal para headlines, títulos de seção e métricas de destaque."),
                bodyFont,
                or(fonteCorpoPesos, "400 · 500 · 600 · 700"),
                or(fonteCorpoDesc, "Fonte de interface e leitura longa; aplicar font-variant-numeric: tabular-nums em números e KPIs."),
                or(licencaCarregamento, "Ambas sob SIL Open Font License 1.1 (uso comercial gratuito). Carregar via WOFF2 self-hosted ou Google Fonts com font-display: swap."),
                orList(escalaTipografica, List.of(
                        new ScaleRow("Display / Hero", dispFont + " 700", "56 / 36px", "1.08 / -0.02em", brand),
                        new ScaleRow("H1 (Título)", dispFont + " 700", "44 / 32px", "1.12 / -0.02em", or(bigIdea, "Clareza")),
                        new ScaleRow("H2 (Seção)", dispFont + " 600", "34 / 26px", "1.18 / -0.01em", "Proposta"),
                        new ScaleRow("H3 (Card)", dispFont + " 600", "24 / 20px", "1.25 / 0", "Diagnóstico"),
                        new ScaleRow("H4 (Subtítulo)", bodyFont + " 600", "18 / 17px", "1.35 / 0", "Pilares"),
                        new ScaleRow("Body Large", bodyFont + " 400", "18 / 17px", "1.60 / 0", "Texto claro"),
                        new ScaleRow("Body Default", bodyFont + " 400", "16 / 16px", "1.60 / 0", "Leitura fluida"),
                        new ScaleRow("CTA Botão", bodyFont + " 600", "15 / 14px", "1.00 / +0.01em", or(ctaPrimario, "Conversar")),
                        new ScaleRow("Eyebrow", bodyFont + " 700", "12 / 11px", "1.20 / +0.10em", "ESTRATÉGIA")
                )),

                or(grafismosDescricao, "Linhas estruturais, divisores de 1px e filetes de destaque em " + cAccL + " / " + cAccD + "."),
                or(iconografiaDescricao, "Ícones lineares de traço constante (1.5px, grid 24×24px) sem mistura com ícones preenchidos pesados."),
                orList(iconesLabels, List.of("Estratégia", "Segurança", "Arquitetura", "Agenda", "Métricas", "Conexão")),
                orList(direcaoImagemSpecs, List.of(
                        new ItemDesc("ILUMINAÇÃO & CLIMA", "Composição limpa, contraste equilibrado e fidelidade à paleta da marca."),
                        new ItemDesc("CENÁRIOS & TELAS", "Ambientes profissionais reais, capturas de sistema e diagramas objetivos."),
                        new ItemDesc("SCRIM PROTETOR", "Overlay escuro ou claro obrigatório sempre que houver texto sobre imagem."),
                        new ItemDesc("OTIMIZAÇÃO WEB", "WebP responsivo, proporção consistente e fetchpriority='high' na dobra.")
                )),
                orList(sempreBuscar, List.of(
                        "Cenas autênticas de trabalho e interfaces reais em produção.",
                        "Enquadramento limpo com área de respiro para textos.",
                        "Diagramas e gráficos minimalistas com dados concretos."
                )),
                orList(evitarCompletamente, List.of(
                        "Fotos genéricas de banco de imagem e poses artificiais.",
                        "Clichês visuais (hologramas neon, robôs 3D ou ostentação).",
                        "Filtros pesados ou saturação exagerada."
                )),

                orList(navLinks, List.of("Sobre", "Soluções", "Diferenciais", "Contato")),
                or(heroH1, or(tagline, brand + " — Estratégia e Execução")),
                or(heroSubtitulo, or(propostaValor, "Soluções estruturadas com clareza, método e foco em resultado.")),
                or(ctaPrimario, "Conversar no WhatsApp"),
                or(ctaSecundario, "Conhecer metodologia"),
                orList(provasHero, List.of("Atendimento direto", "Método estruturado", "Foco em resultado", or(localizacao, "Brasil"))),
                orList(anatomiaHero, List.of(
                        new ItemDesc("1. Header Limpo", "Logotipo à esquerda, navegação objetiva e alternância de tema Light/Dark."),
                        new ItemDesc("2. H1 + Subtítulo", "Proposta de valor compreensível em até 3 segundos com alto contraste."),
                        new ItemDesc("3. Hierarquia de CTA", "Ação principal em destaque (" + cAccL + " / " + cAccD + ") + opção secundária discreta."),
                        new ItemDesc("4. Prova / Apoio", "Elementos objetivos que reforçam credibilidade logo na primeira dobra.")
                )),
                orList(rotasSite, List.of(
                        new RotaItem("/  Home", "Hero, proposta de valor, metodologia, provas e CTA final."),
                        new RotaItem("/sobre", "Trajetória, diferenciais e posicionamento da marca."),
                        new RotaItem("/solucoes", "Detalhamento das frentes de atendimento e entregas."),
                        new RotaItem("/contato", "Canais diretos, WhatsApp e formulário qualificado."),
                        new RotaItem("/privacidade", "Política de Privacidade e conformidade LGPD.")
                )),
                orList(secoesHome, List.of(
                        new SecaoHomeItem("01 · Header + Hero", "Proposta principal, CTAs e provas", true),
                        new SecaoHomeItem("02 · Dores & Impacto", "Comparativo Antes vs. Depois", false),
                        new SecaoHomeItem("03 · Soluções", "Frentes principais de atuação", false),
                        new SecaoHomeItem("04 · Prova / Case", "Resultados reais e evidências", true),
                        new SecaoHomeItem("05 · Diferenciais", "Experiência e método próprio", false),
                        new SecaoHomeItem("06 · Processo & FAQ", "Etapas claras e dúvidas frequentes", false),
                        new SecaoHomeItem("07 · CTA Final + Footer", "Canais diretos e nota legal", true)
                )),
                orList(regrasEscaneabilidade, List.of(
                        new ItemDesc("Largura de leitura", "60 a 68ch em textos corridos para evitar fadiga ocular."),
                        new ItemDesc("Ritmo de blocos", "Parágrafos curtos (2–3 linhas) na página inicial."),
                        new ItemDesc("Números tabulares", "tabular-nums em métricas, tabelas e telefones."),
                        new ItemDesc("Container & Alvos", "Container 1200–1280px e botões/inputs >= 44px.")
                )),
                or(frameworkIntegracao, "Compatível com CSS puro (:root / light-dark()), Bootstrap, React e Tailwind CSS."),

                or(ogHeadline, or(tagline, brand)),
                or(ogSubtitulo, or(propostaValor, "")),
                or(instagramHandle, or(instagram, "@" + initials.toLowerCase(Locale.ROOT))),
                or(slide1Eyebrow, "DESTAQUE ESTRATÉGICO"),
                or(slide1Titulo, or(heroH1, "Como resolver o principal gargalo do setor")),
                or(slide1Subtitulo, "Diagnóstico claro e aplicação prática em etapas."),
                or(slide2Titulo, "Antes vs. Depois na prática"),
                or(slide2Texto, "Substitui retrabalho manual por processo organizado, métricas claras e previsibilidade."),
                or(slide3Titulo, "Quer aplicar na sua operação?"),
                or(slide3Cta, "Link na bio · Conversar"),
                orList(regrasSociais, List.of(
                        "Formato: 1080×1350px (4:5).",
                        "Margem de segurança: 80px.",
                        "Máx. texto/slide: 28 palavras.",
                        "Raio padrão: " + radius + "px.",
                        "Zero clichês ou promessas fáceis."
                )),
                or(rodapeEmail, "Comunicação oficial " + brand + " · Tratamento de dados conforme LGPD."),
                ativosVisuais
        );
    }

    private static String or(String val, String fallback) {
        return (val == null || val.isBlank()) ? fallback : val.trim();
    }

    private static <T> List<T> orList(List<T> list, List<T> fallback) {
        return (list == null || list.isEmpty()) ? fallback : list;
    }

    private static String deriveInitials(String name) {
        String[] parts = name.trim().split("\\s+");
        if (parts.length >= 2) {
            return ("" + parts[0].charAt(0) + parts[1].charAt(0)).toUpperCase(Locale.ROOT);
        }
        String clean = name.replaceAll("[^a-zA-Z0-9]", "");
        if (clean.length() >= 2) {
            return clean.substring(0, 2).toUpperCase(Locale.ROOT);
        }
        return clean.isEmpty() ? "ID" : clean.toUpperCase(Locale.ROOT);
    }
}
