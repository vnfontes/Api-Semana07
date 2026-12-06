package com.ceuma.seguranca.controller;

import com.ceuma.seguranca.dto.ErroResponse;
import com.ceuma.seguranca.dto.UsuarioResponse;
import com.ceuma.seguranca.exception.RecursoNaoEncontradoException;
import com.ceuma.seguranca.repository.UsuarioRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@Tag(name = "Usuários", description = "Rotas protegidas por JWT (e por perfil, no caso das administrativas)")
public class UsuarioController {

    private final UsuarioRepository repository;

    public UsuarioController(UsuarioRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/perfil")
    @Operation(summary = "Retorna os dados do usuário logado (qualquer perfil)")
    @ApiResponse(responseCode = "200", description = "Dados do usuário",
            content = @Content(schema = @Schema(implementation = UsuarioResponse.class)))
    @ApiResponse(responseCode = "401", description = "Token ausente, inválido ou expirado",
            content = @Content(schema = @Schema(implementation = ErroResponse.class)))
    public UsuarioResponse perfil(Authentication authentication) {
        Long id = (Long) authentication.getPrincipal(); // id extraído do token pelo filtro JWT
        return repository.findById(id)
                .map(UsuarioResponse::de)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado"));
    }

    @GetMapping("/usuarios")
    @Operation(summary = "Lista todos os usuários (somente admin)")
    @ApiResponse(responseCode = "200", description = "Lista de usuários",
            content = @Content(array = @ArraySchema(schema = @Schema(implementation = UsuarioResponse.class))))
    @ApiResponse(responseCode = "401", description = "Não autenticado",
            content = @Content(schema = @Schema(implementation = ErroResponse.class)))
    @ApiResponse(responseCode = "403", description = "Perfil sem permissão",
            content = @Content(schema = @Schema(implementation = ErroResponse.class)))
    public List<UsuarioResponse> listar() {
        return repository.findAll().stream().map(UsuarioResponse::de).toList();
    }

    @DeleteMapping("/usuarios/{id}")
    @Operation(summary = "Remove um usuário (somente admin)")
    @ApiResponse(responseCode = "204", description = "Usuário removido")
    @ApiResponse(responseCode = "401", description = "Não autenticado",
            content = @Content(schema = @Schema(implementation = ErroResponse.class)))
    @ApiResponse(responseCode = "403", description = "Perfil sem permissão",
            content = @Content(schema = @Schema(implementation = ErroResponse.class)))
    @ApiResponse(responseCode = "404", description = "Usuário não encontrado",
            content = @Content(schema = @Schema(implementation = ErroResponse.class)))
    public ResponseEntity<Void> remover(@PathVariable Long id) {
        if (!repository.existsById(id)) {
            throw new RecursoNaoEncontradoException("Usuário " + id + " não encontrado");
        }
        repository.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
