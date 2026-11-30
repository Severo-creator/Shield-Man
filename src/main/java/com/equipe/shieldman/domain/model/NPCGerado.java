package com.equipe.shieldman.domain.model;

/** Resultado da geração; não é uma ficha persistida. */
public record NPCGerado(String primeiroNome, String sobrenome, String ocupacao) {
    public NPCGerado {
        primeiroNome = Validacao.textoObrigatorio(primeiroNome, "Primeiro nome");
        ocupacao = Validacao.textoObrigatorio(ocupacao, "Ocupação");
        if (sobrenome != null) { sobrenome = Validacao.textoObrigatorio(sobrenome, "Sobrenome"); }
    }
    public String nomeCompleto() { return primeiroNome + (sobrenome == null ? "" : " " + sobrenome); }
}
