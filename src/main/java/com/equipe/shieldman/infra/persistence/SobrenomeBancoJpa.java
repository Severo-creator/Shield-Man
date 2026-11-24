package com.equipe.shieldman.infra.persistence;

import jakarta.persistence.*;
import java.util.UUID;

/** Mapeamento da tabela sobrenome_banco; o esquema é mantido pelo Flyway. */
@Entity
@Table(name = "sobrenome_banco")
public class SobrenomeBancoJpa {
    @EmbeddedId
    public OrdemBancoId id;

    @Column(nullable = false, columnDefinition = "text")
    public String sobrenome;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "banco_nomes_id", insertable = false, updatable = false)
    public BancoNomesJpa bancoNomes;
}

