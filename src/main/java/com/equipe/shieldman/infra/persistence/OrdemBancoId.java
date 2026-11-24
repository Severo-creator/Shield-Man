package com.equipe.shieldman.infra.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

/** Identidade composta preservada pelo banco e pelo contexto de persistência. */
@Embeddable
public class OrdemBancoId implements Serializable {
    private static final long serialVersionUID = 1L;

    @Column(name = "banco_nomes_id", nullable = false)
    public UUID bancoNomesId;

    @Column(name = "ordem", nullable = false)
    public int ordem;

    public OrdemBancoId() { }

    public OrdemBancoId(UUID bancoNomesId, int ordem) {
        this.bancoNomesId = Objects.requireNonNull(bancoNomesId);
        this.ordem = ordem;
    }

    @Override
    public boolean equals(Object outro) {
        return this == outro || outro instanceof OrdemBancoId chave
                && Objects.equals(bancoNomesId, chave.bancoNomesId) && ordem == chave.ordem;
    }

    @Override
    public int hashCode() { return Objects.hash(bancoNomesId, ordem); }
}

