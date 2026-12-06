package com.ceuma.seguranca.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Token JWT gerado no login")
public record TokenResponse(
        @Schema(example = "eyJhbGciOiJIUzI1NiJ9...")
        String token,
        @Schema(example = "Bearer")
        String tipo,
        @Schema(example = "3600", description = "Validade do token em segundos")
        long expiraEmSegundos
) {
}
