package com.equipe.shieldman.infra.persistence;

import jakarta.persistence.*;
import java.util.UUID;

/** Mapeamento da tabela documento; o esquema é mantido pelo Flyway. */
@Entity
@Table(name = "documento")
public class DocumentoJpa {
    @Id
    @Column(name = "infograma_id")
    public UUID infogramaId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    public TipoInfogramaJpa tipo = TipoInfogramaJpa.DOCUMENTO;

    @Column(nullable = false, columnDefinition = "text")
    public String texto = "";

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumns({
        @JoinColumn(name = "infograma_id", referencedColumnName = "id", insertable = false, updatable = false),
        @JoinColumn(name = "tipo", referencedColumnName = "tipo", insertable = false, updatable = false)
    })
    public InfogramaJpa infograma;
}

