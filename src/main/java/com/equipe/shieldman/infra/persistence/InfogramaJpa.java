package com.equipe.shieldman.infra.persistence;

import jakarta.persistence.*;
import java.util.UUID;

/** Mapeamento da tabela infograma; o esquema é mantido pelo Flyway. */
@Entity
@Table(name = "infograma")
public class InfogramaJpa {
    @Id
    public UUID id;

    @Column(name = "escudo_id", nullable = false)
    public UUID escudoId;

    @Column(nullable = false, columnDefinition = "text")
    public String titulo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    public TipoInfogramaJpa tipo;

    @Column(nullable = false)
    public int ordem;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "escudo_id", insertable = false, updatable = false)
    public NavInfoJpa navInfo;
}

