package br.com.identidadevisual.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record ChatMessageRequest(
        @NotBlank(message = "A mensagem nao pode estar em branco.")
        @Schema(description = "Mensagem ou resposta do usuario no fluxo do briefing", example = "Quero criar a identidade visual da minha cafeteria artesanal chamada Brasa & Grao.")
        String message,
        @Schema(description = "Identificador opcional do usuario", example = "default-user")
        String userId
) {
}
