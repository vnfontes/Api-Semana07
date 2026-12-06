package com.ceuma.seguranca.exception;

public class CredenciaisInvalidasException extends RuntimeException {
    public CredenciaisInvalidasException() {
        // Mensagem genérica: não revela se o e-mail existe ou se a senha é que está errada
        super("E-mail ou senha inválidos");
    }
}
