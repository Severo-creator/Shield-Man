package com.equipe.shieldman.infra.persistence;

import jakarta.persistence.*;
import java.util.UUID;

/** Mapeamento da tabela banco_nomes; o esquema é mantido pelo Flyway. */
@Entity
@Table(name = "banco_nomes")
public class BancoNomesJpa {
    @Id
    @Column(name = "infograma_id")
    public UUID infogramaId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    public TipoInfogramaJpa tipo = TipoInfogramaJpa.BANCO_NOMES;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumns({
        @JoinColumn(name = "infograma_id", referencedColumnName = "id", insertable = false, updatable = false),
        @JoinColumn(name = "tipo", referencedColumnName = "tipo", insertable = false, updatable = false)
    })
    public InfogramaJpa infograma;
}

