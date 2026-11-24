package com.equipe.shieldman.infra.persistence;

import jakarta.persistence.*;
import java.util.UUID;

/** Mapeamento da tabela tabela_rolavel; o esquema é mantido pelo Flyway. */
@Entity
@Table(name = "tabela_rolavel")
public class TabelaRolavelJpa {
    @Id
    @Column(name = "tabela_id")
    public UUID tabelaId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    public TipoInfogramaJpa tipo = TipoInfogramaJpa.TABELA_ROLAVEL;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumns({
        @JoinColumn(name = "tabela_id", referencedColumnName = "infograma_id", insertable = false, updatable = false),
        @JoinColumn(name = "tipo", referencedColumnName = "tipo", insertable = false, updatable = false)
    })
    public TabelaJpa tabela;
}

