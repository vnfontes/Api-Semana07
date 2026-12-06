package com.ceuma.seguranca.config;

import com.ceuma.seguranca.model.Perfil;
import com.ceuma.seguranca.model.Usuario;
import com.ceuma.seguranca.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Cria o primeiro administrador a partir do .env (ADMIN_EMAIL / ADMIN_SENHA).
 * Isso é necessário porque POST /register é público e SEMPRE cria perfil "comum":
 * se qualquer um pudesse escolher "admin" no cadastro, o RBAC não serviria para nada.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private final UsuarioRepository repository;
    private final PasswordEncoder encoder;
    private final String adminEmail;
    private final String adminSenha;

    public DataInitializer(UsuarioRepository repository, PasswordEncoder encoder,
                           @Value("${app.admin.email:}") String adminEmail,
                           @Value("${app.admin.senha:}") String adminSenha) {
        this.repository = repository;
        this.encoder = encoder;
        this.adminEmail = adminEmail;
        this.adminSenha = adminSenha;
    }

    @Override
    public void run(String... args) {
        if (adminEmail.isBlank() || adminSenha.isBlank()) {
            return;
        }
        String email = adminEmail.trim().toLowerCase();
        if (!repository.existsByEmail(email)) {
            repository.save(new Usuario("Administrador", email, encoder.encode(adminSenha), Perfil.ADMIN));
        }
    }
}
