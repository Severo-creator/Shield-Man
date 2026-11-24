package com.equipe.shieldman.infra.persistence;

import jakarta.persistence.*;
import java.util.UUID;

/** Mapeamento da tabela tabela; o esquema é mantido pelo Flyway. */
@Entity
@Table(name = "tabela")
public class TabelaJpa {
    @Id
    @Column(name = "infograma_id")
    public UUID infogramaId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    public TipoInfogramaJpa tipo = TipoInfogramaJpa.TABELA;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumns({
        @JoinColumn(name = "infograma_id", referencedColumnName = "id", insertable = false, updatable = false),
        @JoinColumn(name = "tipo", referencedColumnName = "tipo", insertable = false, updatable = false)
    })
    public InfogramaJpa infograma;
}

