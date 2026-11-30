package com.equipe.shieldman.application;

public final class FalhaGeradorException extends RuntimeException {
    public enum Motivo { INDISPONIVEL, TEMPO_ESGOTADO, RESPOSTA_INVALIDA }
    private final Motivo motivo;

    public FalhaGeradorException(Motivo motivo, Throwable causa) {
        super(switch (motivo) {
            case INDISPONIVEL -> "O serviço de geração de NPCs está indisponível. Tente novamente em instantes.";
            case TEMPO_ESGOTADO -> "O serviço de geração de NPCs excedeu o tempo de resposta.";
            case RESPOSTA_INVALIDA -> "Não foi possível obter uma resposta válida do serviço de geração de NPCs.";
        }, causa);
        this.motivo = motivo;
    }
    public Motivo getMotivo() { return motivo; }
}
