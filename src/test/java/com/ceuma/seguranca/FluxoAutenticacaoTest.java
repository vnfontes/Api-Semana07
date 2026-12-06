package com.ceuma.seguranca;

import com.ceuma.seguranca.model.Perfil;
import com.ceuma.seguranca.model.Usuario;
import com.ceuma.seguranca.repository.UsuarioRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "jwt.secret=segredo-de-teste-com-mais-de-32-caracteres-ok",
        "jwt.expiration-minutes=5"
})
@AutoConfigureMockMvc
@ActiveProfiles("h2")
class FluxoAutenticacaoTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper om;
    @Autowired UsuarioRepository repository;
    @Autowired PasswordEncoder encoder;

    private String registrar(String email) throws Exception {
        String corpo = """
                {"nome":"Teste","email":"%s","senha":"Senha@123"}""".formatted(email);
        String resposta = mvc.perform(post("/register").contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return om.readTree(resposta).get("id").asText();
    }

    private String login(String email, String senha) throws Exception {
        String corpo = """
                {"email":"%s","senha":"%s"}""".formatted(email, senha);
        String resposta = mvc.perform(post("/login").contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return om.readTree(resposta).get("token").asText();
    }

    @Test
    void registroNaoRetornaSenhaEGuardaHash() throws Exception {
        String corpo = """
                {"nome":"Ana","email":"ana@teste.com","senha":"Senha@123"}""";
        mvc.perform(post("/register").contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.senha").doesNotExist())
                .andExpect(jsonPath("$.perfil").value("comum"));

        String salvo = repository.findByEmail("ana@teste.com").orElseThrow().getSenha();
        assertNotEquals("Senha@123", salvo);
    }

    @Test
    void emailDuplicadoRetorna409() throws Exception {
        registrar("dup@teste.com");
        String corpo = """
                {"nome":"Outro","email":"dup@teste.com","senha":"Senha@123"}""";
        mvc.perform(post("/register").contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isConflict());
    }

    @Test
    void dadosInvalidosRetornam400() throws Exception {
        mvc.perform(post("/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"\",\"email\":\"x\",\"senha\":\"123\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void senhaErradaRetorna401() throws Exception {
        registrar("erro@teste.com");
        mvc.perform(post("/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"erro@teste.com\",\"senha\":\"errada123\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void perfilExigeToken() throws Exception {
        registrar("perfil@teste.com");
        String token = login("perfil@teste.com", "Senha@123");

        mvc.perform(get("/perfil")).andExpect(status().isUnauthorized());
        mvc.perform(get("/perfil").header("Authorization", "Bearer token-invalido"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/perfil").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("perfil@teste.com"))
                .andExpect(jsonPath("$.senha").doesNotExist());
    }

    @Test
    void usuarioComumRecebe403NaRotaAdmin() throws Exception {
        String id = registrar("comum@teste.com");
        String token = login("comum@teste.com", "Senha@123");

        mvc.perform(delete("/usuarios/" + id).header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminConsegueRemoverUsuario() throws Exception {
        repository.save(new Usuario("Admin", "admin@teste.com", encoder.encode("Admin@123"), Perfil.ADMIN));
        String alvo = registrar("alvo@teste.com");
        String token = login("admin@teste.com", "Admin@123");

        mvc.perform(delete("/usuarios/" + alvo).header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
        mvc.perform(delete("/usuarios/" + alvo).header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }
}
