package com.ceuma.seguranca.service;

import com.ceuma.seguranca.dto.LoginRequest;
import com.ceuma.seguranca.dto.RegisterRequest;
import com.ceuma.seguranca.dto.TokenResponse;
import com.ceuma.seguranca.dto.UsuarioResponse;
import com.ceuma.seguranca.exception.CredenciaisInvalidasException;
import com.ceuma.seguranca.exception.EmailJaCadastradoException;
import com.ceuma.seguranca.model.Perfil;
import com.ceuma.seguranca.model.Usuario;
import com.ceuma.seguranca.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UsuarioRepository repository;
    private final PasswordEncoder encoder;
    private final JwtService jwtService;

    public AuthService(UsuarioRepository repository, PasswordEncoder encoder, JwtService jwtService) {
        this.repository = repository;
        this.encoder = encoder;
        this.jwtService = jwtService;
    }

    public UsuarioResponse registrar(RegisterRequest req) {
        String email = req.email().trim().toLowerCase();
        if (repository.existsByEmail(email)) {
            throw new EmailJaCadastradoException(email);
        }
        // O hash é gerado ANTES de salvar: a senha original nunca chega ao banco
        Usuario novo = new Usuario(req.nome().trim(), email, encoder.encode(req.senha()), Perfil.COMUM);
        return UsuarioResponse.de(repository.save(novo));
    }

    public TokenResponse login(LoginRequest req) {
        Usuario usuario = repository.findByEmail(req.email().trim().toLowerCase())
                .orElseThrow(CredenciaisInvalidasException::new);

        // Compara a senha enviada com o hash salvo no banco
        if (!encoder.matches(req.senha(), usuario.getSenha())) {
            throw new CredenciaisInvalidasException();
        }
        return new TokenResponse(jwtService.gerar(usuario), "Bearer", jwtService.getExpiracaoSegundos());
    }
}
