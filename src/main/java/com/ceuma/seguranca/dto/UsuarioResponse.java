package com.ceuma.seguranca.dto;

import com.ceuma.seguranca.model.Perfil;
import com.ceuma.seguranca.model.Usuario;
import io.swagger.v3.oas.annotations.media.Schema;

/** Resposta pública do usuário. Propositalmente NÃO possui o campo senha. */
@Schema(description = "Dados públicos do usuário (nunca inclui a senha)")
public record UsuarioResponse(
        @Schema(example = "1") Long id,
        @Schema(example = "Vinícius Fontes") String nome,
        @Schema(example = "vinicius@email.com") String email,
        @Schema(example = "comum", allowableValues = {"comum", "admin"}) Perfil perfil
) {
    public static UsuarioResponse de(Usuario u) {
        return new UsuarioResponse(u.getId(), u.getNome(), u.getEmail(), u.getPerfil());
    }
}
