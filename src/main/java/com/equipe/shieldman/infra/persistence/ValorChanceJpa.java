package com.equipe.shieldman.infra.persistence;

import jakarta.persistence.*;
import java.util.UUID;

/** Mapeamento da tabela valor_chance; o esquema é mantido pelo Flyway. */
@Entity
@Table(name = "valor_chance")
public class ValorChanceJpa {
    @Id
    @Column(name = "linha_id")
    public UUID linhaId;

    @Column(name = "tabela_id", nullable = false)
    public UUID tabelaId;

    @Column(name = "valor_minimo", nullable = false)
    public int valorMinimo;

    @Column(name = "valor_maximo", nullable = false)
    public int valorMaximo;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumns({
        @JoinColumn(name = "linha_id", referencedColumnName = "id", insertable = false, updatable = false),
        @JoinColumn(name = "tabela_id", referencedColumnName = "tabela_id", insertable = false, updatable = false)
    })
    public LinhaJpa linha;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tabela_id", insertable = false, updatable = false)
    public TabelaRolavelJpa tabela;
}

