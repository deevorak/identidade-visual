package br.com.identidadevisual.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.tags.Tag;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Configuracao da especificacao OpenAPI / Swagger UI.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI identidadeVisualOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Identidade Visual Agent API")
                        .version("1.0.0")
                        .description("""
                                API REST do agente consultivo construido com Google ADK (Java 25 + Spring Boot 4.2) \
                                para conducao de briefing de marca, analise multimodal de arquivos de referencia \
                                (imagens, PDFs, SVGs, briefings, design tokens) e geracao de Manual de Identidade \
                                Visual + Guia de Estilo Web em PDF.""")
                        .contact(new Contact().name("Equipe Identidade Visual")))
                .tags(List.of(
                        new Tag().name("Sessoes").description("Criacao, consulta e remocao de sessoes de briefing"),
                        new Tag().name("Conversa com o Agente").description("Interacao consultiva em texto ou multipart com anexos"),
                        new Tag().name("Arquivos de Referencia").description("Upload e listagem de arquivos de referencia da marca"),
                        new Tag().name("Manuais PDF").description("Listagem e download dos manuais de identidade visual gerados"),
                        new Tag().name("Skills").description("Skills locais carregadas pelo agente via Google ADK SkillToolset")
                ));
    }
}
