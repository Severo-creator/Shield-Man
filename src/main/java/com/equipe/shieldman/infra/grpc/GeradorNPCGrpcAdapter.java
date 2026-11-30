package com.equipe.shieldman.infra.grpc;

import com.equipe.shieldman.application.FalhaGeradorException;
import com.equipe.shieldman.domain.model.CatalogoNPC;
import com.equipe.shieldman.domain.model.NPCGerado;
import com.equipe.shieldman.domain.service.GeradorNPC;
import com.equipe.shieldman.grpc.nomes.v1.GeradorNPCGrpc;
import com.equipe.shieldman.grpc.nomes.v1.GerarNPCPedido;
import io.grpc.StatusRuntimeException;
import io.quarkus.grpc.GrpcClient;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import java.util.concurrent.TimeUnit;
import static com.equipe.shieldman.application.FalhaGeradorException.Motivo.*;

@ApplicationScoped
public class GeradorNPCGrpcAdapter implements GeradorNPC {
    private final GeradorNPCGrpc.GeradorNPCBlockingStub cliente;
    private final long timeoutMs;

    @Inject
    public GeradorNPCGrpcAdapter(@GrpcClient("nomes") GeradorNPCGrpc.GeradorNPCBlockingStub cliente,
            @ConfigProperty(name = "shieldman.nomes.timeout-ms") long timeoutMs) {
        if (timeoutMs <= 0) { throw new IllegalArgumentException("O prazo do gerador deve ser positivo."); }
        this.cliente = cliente;
        this.timeoutMs = timeoutMs;
    }

    @Override
    public NPCGerado gerar(CatalogoNPC catalogo) {
        var pedido = GerarNPCPedido.newBuilder().addAllPrimeirosNomes(catalogo.primeirosNomes())
                .addAllSobrenomes(catalogo.sobrenomes()).addAllOcupacoes(catalogo.ocupacoes()).build();
        try {
            var resposta = cliente.withDeadlineAfter(timeoutMs, TimeUnit.MILLISECONDS).gerar(pedido);
            try {
                NPCGerado npc = new NPCGerado(resposta.getPrimeiroNome(), resposta.hasSobrenome() ? resposta.getSobrenome() : null, resposta.getOcupacao());
                if (!catalogo.primeirosNomes().contains(npc.primeiroNome()) || !catalogo.ocupacoes().contains(npc.ocupacao())
                        || (catalogo.sobrenomes().isEmpty() ? npc.sobrenome() != null : !catalogo.sobrenomes().contains(npc.sobrenome()))
                        || !npc.nomeCompleto().equals(resposta.getNomeCompleto())) {
                    throw new IllegalArgumentException("Resposta inconsistente com o catálogo enviado.");
                }
                return npc;
            } catch (IllegalArgumentException erro) { throw new FalhaGeradorException(RESPOSTA_INVALIDA, erro); }
        } catch (StatusRuntimeException erro) {
            throw switch (erro.getStatus().getCode()) {
                case INVALID_ARGUMENT -> new IllegalArgumentException("O serviço recusou os dados de geração de NPC.", erro);
                case DEADLINE_EXCEEDED -> new FalhaGeradorException(TEMPO_ESGOTADO, erro);
                case UNAVAILABLE, RESOURCE_EXHAUSTED, CANCELLED -> new FalhaGeradorException(INDISPONIVEL, erro);
                default -> new FalhaGeradorException(RESPOSTA_INVALIDA, erro);
            };
        }
    }
}
