package com.equipe.shieldman.infra.persistence;

import jakarta.persistence.*;
import java.util.UUID;

/** Mapeamento da tabela painel; o esquema é mantido pelo Flyway. */
@Entity
@Table(name = "painel")
public class PainelJpa {
    @Id
    public UUID id;

    @Column(name = "escudo_id", nullable = false, unique = true)
    public UUID escudoId;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "escudo_id", insertable = false, updatable = false)
    public NavInfoJpa navInfo;
}

