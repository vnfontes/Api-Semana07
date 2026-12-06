package com.ceuma.seguranca.model;

import com.fasterxml.jackson.annotation.JsonValue;

public enum Perfil {
    COMUM("comum"),
    ADMIN("admin");

    private final String valor;

    Perfil(String valor) {
        this.valor = valor;
    }

    /** No JSON o perfil aparece como "comum" ou "admin". */
    @JsonValue
    public String getValor() {
        return valor;
    }
}
