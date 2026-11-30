package com.equipe.shieldman.domain.model;

public enum TipoInfograma {
    DOCUMENTO, TABELA, TABELA_ROLAVEL, BANCO_NOMES;

    public static TipoInfograma de(Infograma info) {
        if (info instanceof Documento) { return DOCUMENTO; }
        if (info instanceof TabelaRolavel) { return TABELA_ROLAVEL; }
        if (info instanceof Tabela) { return TABELA; }
        if (info instanceof BancoNomes) { return BANCO_NOMES; }
        throw new IllegalArgumentException("Tipo de infograma não suportado.");
    }
}
