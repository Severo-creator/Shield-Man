package com.equipe.shieldman.infra.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

/** Identidade composta preservada pelo banco e pelo contexto de persistência. */
@Embeddable
public class ValorCampoId implements Serializable {
    private static final long serialVersionUID = 1L;

    @Column(name = "linha_id", nullable = false)
    public UUID linhaId;

    @Column(name = "coluna_id", nullable = false)
    public UUID colunaId;

    public ValorCampoId() { }

    public ValorCampoId(UUID linhaId, UUID colunaId) {
        this.linhaId = Objects.requireNonNull(linhaId);
        this.colunaId = Objects.requireNonNull(colunaId);
    }

    @Override
    public boolean equals(Object outro) {
        return this == outro || outro instanceof ValorCampoId chave
                && Objects.equals(linhaId, chave.linhaId) && Objects.equals(colunaId, chave.colunaId);
    }

    @Override
    public int hashCode() { return Objects.hash(linhaId, colunaId); }
}

