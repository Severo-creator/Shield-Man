package com.equipe.shieldman.api;

import com.equipe.shieldman.application.GerarNPC;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;
import org.eclipse.microprofile.openapi.annotations.parameters.RequestBody;
import org.eclipse.microprofile.openapi.annotations.media.*;
import org.eclipse.microprofile.openapi.annotations.responses.*;

@Path("/npcs")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(name = "Geração de NPCs", description = "API Java chamando o serviço Go por gRPC.")
@APIResponses({
    @APIResponse(responseCode = "400", description = "Catálogo inválido.", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiExceptionMapper.Problema.class))),
    @APIResponse(responseCode = "415", description = "Envie application/json.", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiExceptionMapper.Problema.class))),
    @APIResponse(responseCode = "502", description = "Falha ou resposta inválida do serviço Go.", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiExceptionMapper.Problema.class))),
    @APIResponse(responseCode = "503", description = "Serviço Go indisponível.", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiExceptionMapper.Problema.class))),
    @APIResponse(responseCode = "504", description = "Tempo de resposta do serviço Go excedido.", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiExceptionMapper.Problema.class))),
    @APIResponse(responseCode = "500", description = "Falha inesperada na API.", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiExceptionMapper.Problema.class)))
})
public class NPCResource {
    private final GerarNPC gerarNPC;
    @Inject public NPCResource(GerarNPC gerarNPC) { this.gerarNPC = gerarNPC; }

    @POST
    @Path("/gerar")
    @Operation(operationId = "gerarNPC", summary = "Gerar NPC pelo serviço Go",
        description = "Envia as listas ao Go por gRPC e devolve o resultado. Não cria registro persistido; retorna 200.")
    @APIResponse(responseCode = "200", description = "NPC gerado pelo Go.", content = @Content(mediaType = "application/json", schema = @Schema(implementation = NPCHttp.Resposta.class)))
    public NPCHttp.Resposta gerarNPC(@RequestBody(required = true, content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = NPCHttp.Pedido.class), examples = @ExampleObject(value = "{\"primeirosNomes\":[\"Aria\",\"Tor\"],\"sobrenomes\":[\"Pedra\"],\"ocupacoes\":[\"Ferreira\",\"Taverneiro\"]}")))
            @NotNull @Valid NPCHttp.Pedido pedido) {
        return NPCHttp.resposta(gerarNPC.executar(EntradaHttp.corpo(pedido).catalogo()));
    }
}
