package com.equipe.shieldman.infra.persistence;

import jakarta.persistence.*;
import java.util.UUID;

/** Mapeamento da tabela valor_campo; o esquema é mantido pelo Flyway. */
@Entity
@Table(name = "valor_campo")
public class ValorCampoJpa {
    @EmbeddedId
    public ValorCampoId id;

    @Column(name = "tabela_id", nullable = false)
    public UUID tabelaId;

    @Column(nullable = false, columnDefinition = "text")
    public String campo = "";

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumns({
        @JoinColumn(name = "linha_id", referencedColumnName = "id", insertable = false, updatable = false),
        @JoinColumn(name = "tabela_id", referencedColumnName = "tabela_id", insertable = false, updatable = false)
    })
    public LinhaJpa linha;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumns({
        @JoinColumn(name = "coluna_id", referencedColumnName = "id", insertable = false, updatable = false),
        @JoinColumn(name = "tabela_id", referencedColumnName = "tabela_id", insertable = false, updatable = false)
    })
    public ColunaJpa coluna;
}

