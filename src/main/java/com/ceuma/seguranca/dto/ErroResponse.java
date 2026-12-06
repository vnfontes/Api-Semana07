package com.ceuma.seguranca.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

@Schema(description = "Padrão de erro da API")
public record ErroResponse(
        @Schema(example = "403") int status,
        @Schema(example = "Forbidden") String error,
        @Schema(example = "Acesso negado: esta rota exige o perfil admin") String message,
        List<String> details,
        @Schema(example = "2026-12-06T15:30:00Z") String timestamp
) {
    public static ErroResponse de(int status, String error, String message, List<String> details) {
        return new ErroResponse(status, error, message, details, Instant.now().toString());
    }
}
