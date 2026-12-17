package br.com.identidadevisual.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record CreateSessionRequest(
        @Schema(description = "Identificador opcional do usuario", example = "cliente-acme")
        String userId
) {
}
