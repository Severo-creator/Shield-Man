package com.equipe.shieldman.infra.persistence;

import jakarta.persistence.*;
import java.util.UUID;

/** Mapeamento da tabela container; o esquema é mantido pelo Flyway. */
@Entity
@Table(name = "container")
public class ContainerJpa {
    @Id
    public UUID id;

    @Column(name = "painel_id", nullable = false)
    public UUID painelId;

    @Column(name = "escudo_id", nullable = false)
    public UUID escudoId;

    @Column(name = "infograma_id", nullable = false)
    public UUID infogramaId;

    @Column(nullable = false)
    public int ordem;

    @Column(nullable = false)
    public double x;

    @Column(nullable = false)
    public double y;

    @Column(nullable = false)
    public double largura;

    @Column(nullable = false)
    public double altura;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumns({
        @JoinColumn(name = "painel_id", referencedColumnName = "id", insertable = false, updatable = false),
        @JoinColumn(name = "escudo_id", referencedColumnName = "escudo_id", insertable = false, updatable = false)
    })
    public PainelJpa painel;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumns({
        @JoinColumn(name = "infograma_id", referencedColumnName = "id", insertable = false, updatable = false),
        @JoinColumn(name = "escudo_id", referencedColumnName = "escudo_id", insertable = false, updatable = false)
    })
    public InfogramaJpa infograma;
}

