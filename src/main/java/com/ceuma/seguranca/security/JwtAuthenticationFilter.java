package com.ceuma.seguranca.security;

import com.ceuma.seguranca.service.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * MIDDLEWARE DE AUTENTICAÇÃO: intercepta toda requisição, lê o header
 * "Authorization: Bearer <token>", valida assinatura e expiração e, se estiver
 * tudo certo, registra o usuário (id + perfil) no contexto de segurança.
 * Se o token for inválido, a requisição segue sem autenticação e o
 * RestAuthenticationEntryPoint responde 401.
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    public static final String ATRIBUTO_ERRO = "jwt_erro";

    private final JwtService jwtService;

    public JwtAuthenticationFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {

        String header = request.getHeader("Authorization");

        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7).trim();
            try {
                Claims claims = jwtService.validar(token);
                Long id = Long.valueOf(claims.getSubject());
                String perfil = claims.get("perfil", String.class);

                var autenticacao = new UsernamePasswordAuthenticationToken(
                        id, null, List.of(new SimpleGrantedAuthority("ROLE_" + perfil.toUpperCase())));
                SecurityContextHolder.getContext().setAuthentication(autenticacao);
            } catch (ExpiredJwtException e) {
                request.setAttribute(ATRIBUTO_ERRO, "Token expirado. Faça login novamente");
            } catch (JwtException | IllegalArgumentException | NullPointerException e) {
                request.setAttribute(ATRIBUTO_ERRO, "Token inválido");
            }
        }

        chain.doFilter(request, response);
    }
}
