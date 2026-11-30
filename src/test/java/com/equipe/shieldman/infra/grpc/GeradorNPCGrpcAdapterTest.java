package com.equipe.shieldman.infra.grpc;

import com.equipe.shieldman.api.ApiExceptionMapper;
import com.equipe.shieldman.application.FalhaGeradorException;
import com.equipe.shieldman.domain.model.CatalogoNPC;
import com.equipe.shieldman.grpc.nomes.v1.*;
import io.grpc.*;
import io.grpc.inprocess.*;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.*;
import java.util.List;
import java.util.UUID;
import java.util.function.BiConsumer;
import static org.junit.jupiter.api.Assertions.*;

class GeradorNPCGrpcAdapterTest {
    private Server servidor;
    private ManagedChannel canal;
    private BiConsumer<GerarNPCPedido, StreamObserver<GerarNPCResposta>> comportamento;
    private final CatalogoNPC catalogo = new CatalogoNPC(List.of("Aria"), List.of("Pedra"), List.of("Ferreira"));

    @BeforeEach void preparar() throws Exception {
        String nome = UUID.randomUUID().toString();
        servidor = InProcessServerBuilder.forName(nome).directExecutor().addService(new GeradorNPCGrpc.GeradorNPCImplBase() {
            @Override public void gerar(GerarNPCPedido pedido, StreamObserver<GerarNPCResposta> resposta) { comportamento.accept(pedido, resposta); }
        }).build().start();
        canal = InProcessChannelBuilder.forName(nome).directExecutor().build();
    }
    @AfterEach void encerrar() { canal.shutdownNow(); servidor.shutdownNow(); }
    private GeradorNPCGrpcAdapter adapter(long prazo) { return new GeradorNPCGrpcAdapter(GeradorNPCGrpc.newBlockingStub(canal), prazo); }

    @Test void serializaPedidoEDesserializaRespostaComSobrenomeOpcional() {
        comportamento = (pedido, resposta) -> {
            assertEquals(List.of("Aria"), pedido.getPrimeirosNomesList());
            assertEquals(List.of("Ferreira"), pedido.getOcupacoesList());
            var npc = GerarNPCResposta.newBuilder().setPrimeiroNome("Aria").setOcupacao("Ferreira");
            if (pedido.getSobrenomesCount() > 0) { npc.setSobrenome("Pedra").setNomeCompleto("Aria Pedra"); }
            else { npc.setNomeCompleto("Aria"); }
            resposta.onNext(npc.build()); resposta.onCompleted();
        };
        assertEquals("Aria Pedra", adapter(3000).gerar(catalogo).nomeCompleto());
        var npc = adapter(3000).gerar(new CatalogoNPC(List.of("Aria"), null, List.of("Ferreira")));
        assertNull(npc.sobrenome());
        assertEquals("Aria", npc.nomeCompleto());
    }
    @Test void converteErrosGrpcEmProblemDetailsSemExporDetalhes() {
        for (var caso : List.of(new Object[]{Status.UNAVAILABLE, 503}, new Object[]{Status.DEADLINE_EXCEEDED, 504},
                new Object[]{Status.INTERNAL, 502}, new Object[]{Status.INVALID_ARGUMENT, 400})) {
            Status status = (Status)caso[0]; int esperado = (int)caso[1];
            comportamento = (pedido, resposta) -> resposta.onError(status.withDescription("detalhe privado").asRuntimeException());
            Exception erro = assertThrows(RuntimeException.class, () -> adapter(3000).gerar(catalogo));
            try (var resposta = new ApiExceptionMapper().toResponse(erro)) {
                assertEquals(esperado, resposta.getStatus());
                assertEquals("application/problem+json", resposta.getMediaType().toString());
                assertFalse(((ApiExceptionMapper.Problema)resposta.getEntity()).detail().contains("detalhe privado"));
            }
        }
    }
    @Test void aplicaPrazoMesmoQuandoServidorNaoResponde() {
        comportamento = (pedido, resposta) -> { };
        var erro = assertThrows(FalhaGeradorException.class, () -> adapter(50).gerar(catalogo));
        assertEquals(FalhaGeradorException.Motivo.TEMPO_ESGOTADO, erro.getMotivo());
    }
    @Test void rejeitaRespostaForaDoCatalogoOuComNomeCompletoIncorreto() {
        for (var npc : List.of(
                GerarNPCResposta.newBuilder().setPrimeiroNome("Outra").setOcupacao("Ferreira").setNomeCompleto("Outra").build(),
                GerarNPCResposta.newBuilder().setPrimeiroNome("Aria").setSobrenome("Pedra").setOcupacao("Ferreira").setNomeCompleto("Incorreto").build())) {
            comportamento = (pedido, resposta) -> { resposta.onNext(npc); resposta.onCompleted(); };
            var erro = assertThrows(FalhaGeradorException.class, () -> adapter(3000).gerar(catalogo));
            assertEquals(FalhaGeradorException.Motivo.RESPOSTA_INVALIDA, erro.getMotivo());
        }
    }
}
