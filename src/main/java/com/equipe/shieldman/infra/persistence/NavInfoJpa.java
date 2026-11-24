package com.equipe.shieldman.infra.persistence;

import jakarta.persistence.*;
import java.util.UUID;

/** Mapeamento da tabela navinfo; o esquema é mantido pelo Flyway. */
@Entity
@Table(name = "navinfo")
public class NavInfoJpa {
    @Id
    @Column(name = "escudo_id", nullable = false)
    public UUID escudoId;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "escudo_id", insertable = false, updatable = false)
    public EscudoJpa escudo;
}

