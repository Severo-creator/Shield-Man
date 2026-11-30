package com.equipe.shieldman.domain.model;

import java.util.Objects;

/** Primeiro tipo de infograma: anotações ou regras em texto livre. */
public final class Documento extends Infograma {
    private String texto;

    public Documento(String titulo, String texto) {
        super(titulo);
        editarTexto(texto);
    }

    public String getTexto() {
        return texto;
    }

    private Documento(java.util.UUID id, String titulo, String texto) {
        super(id, titulo);
        editarTexto(texto);
    }

    public static Documento reconstituir(java.util.UUID id, String titulo, String texto) {
        return new Documento(id, titulo, texto);
    }

    public void editarTexto(String texto) {
        this.texto = Objects.requireNonNull(texto, "Texto deve ser informado; pode ser vazio.");
    }
}
