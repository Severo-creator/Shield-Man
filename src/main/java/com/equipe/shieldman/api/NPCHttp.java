package com.equipe.shieldman.api;

import com.equipe.shieldman.domain.model.CatalogoNPC;
import com.equipe.shieldman.domain.model.NPCGerado;
import jakarta.validation.constraints.*;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import java.util.List;

public final class NPCHttp {
    private NPCHttp() { }

    @Schema(name = "GerarNPCPedidoHttp", description = "Catálogo enviado ao serviço Go por gRPC. Textos com até 150 caracteres após remover espaços externos.")
    public record Pedido(@NotNull @Size(min = 1, max = 1000) List<@NotBlank String> primeirosNomes,
            @Size(max = 1000) List<@NotBlank String> sobrenomes,
            @NotNull @Size(min = 1, max = 1000) List<@NotBlank String> ocupacoes) {
        public CatalogoNPC catalogo() { return new CatalogoNPC(primeirosNomes, sobrenomes, ocupacoes); }
    }
    @Schema(name = "OcupacoesNPCPedido", description = "Ocupações usadas com os nomes do banco cadastrado no escudo.")
    public record OcupacoesPedido(@NotNull @Size(min = 1, max = 1000) List<@NotBlank String> ocupacoes) { }

    @Schema(name = "NPCGeradoResposta", description = "Resultado devolvido pelo serviço Go; esta operação não salva uma ficha.")
    public record Resposta(String primeiroNome, String sobrenome, String ocupacao, String nomeCompleto) { }

    public static Resposta resposta(NPCGerado npc) {
        return new Resposta(npc.primeiroNome(), npc.sobrenome(), npc.ocupacao(), npc.nomeCompleto());
    }
}
