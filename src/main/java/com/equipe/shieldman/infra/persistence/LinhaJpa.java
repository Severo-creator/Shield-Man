package com.equipe.shieldman.infra.persistence;

import jakarta.persistence.*;
import java.util.UUID;

/** Mapeamento da tabela linha; o esquema é mantido pelo Flyway. */
@Entity
@Table(name = "linha")
public class LinhaJpa {
    @Id
    public UUID id;

    @Column(name = "tabela_id", nullable = false)
    public UUID tabelaId;

    @Column(nullable = false)
    public int ordem;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tabela_id", insertable = false, updatable = false)
    public TabelaJpa tabela;
}

