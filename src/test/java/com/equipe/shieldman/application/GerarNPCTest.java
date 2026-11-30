package com.equipe.shieldman.application;

import com.equipe.shieldman.domain.model.*;
import com.equipe.shieldman.infra.memory.*;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.jupiter.api.Assertions.*;

class GerarNPCTest {
    @Test void usaBancoPersistidoDoEscudoEEnviaOcupacoesDoPedido() {
        var banco = new BancoEmMemoria();
        var mestre = new Mestre("Mestre");
        new MestreEmMemoriaRepository(banco).salvar(mestre);
        var escudo = mestre.criarEscudo("Campanha");
        var outro = mestre.criarEscudo("Outra");
        var escudos = new EscudoEmMemoriaRepository(banco);
        escudos.salvar(escudo); escudos.salvar(outro);
        var conteudos = new ConteudoEmMemoriaRepository(banco);
        var cadastro = new GerenciarConteudos(conteudos);
        var info = cadastro.criar(escudo.getId(), new InfogramaDados(TipoInfograma.BANCO_NOMES, "Nomes", null, null, null, null, List.of("Aria"), List.of("Pedra")));
        var enviado = new AtomicReference<CatalogoNPC>();
        var caso = new GerarNPC(c -> { enviado.set(c); return new NPCGerado("Aria", "Pedra", "Ferreira"); }, conteudos);
        assertEquals("Aria Pedra", caso.doBanco(escudo.getId(), info.getId(), List.of("Ferreira")).nomeCompleto());
        assertEquals(List.of("Aria"), enviado.get().primeirosNomes());
        assertEquals(List.of("Pedra"), enviado.get().sobrenomes());
        assertEquals(List.of("Ferreira"), enviado.get().ocupacoes());
        assertThrows(RecursoNaoEncontradoException.class, () -> caso.doBanco(outro.getId(), info.getId(), List.of("Ferreira")));
        var documento = cadastro.criar(escudo.getId(), new InfogramaDados(TipoInfograma.DOCUMENTO, "Notas", "Texto", null, null, null, null, null));
        assertThrows(ConflitoException.class, () -> caso.doBanco(escudo.getId(), documento.getId(), List.of("Ferreira")));
    }
}
