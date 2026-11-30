package com.equipe.shieldman.application;

import com.equipe.shieldman.domain.model.*;
import com.equipe.shieldman.infra.memory.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class GerenciarConteudosTest {
    GerenciarConteudos casos;
    ConteudoEmMemoriaRepository conteudos;
    UUID escudo;
    UUID outro;
    @BeforeEach void preparar() {
        var banco = new BancoEmMemoria();
        var mestres = new MestreEmMemoriaRepository(banco);
        var escudos = new EscudoEmMemoriaRepository(banco);
        var mestre = new Mestre("Mestre"); mestres.salvar(mestre);
        var e = mestre.criarEscudo("Campanha"); escudos.salvar(e); escudo = e.getId();
        e = mestre.criarEscudo("Outra"); escudos.salvar(e); outro = e.getId();
        conteudos = new ConteudoEmMemoriaRepository(banco); casos = new GerenciarConteudos(conteudos);
    }
    static InfogramaDados documento(String titulo, String texto) {
        return new InfogramaDados(TipoInfograma.DOCUMENTO, titulo, texto, null, null, null, null, null);
    }
    @Test void bibliotecaEPainelCompartilhamEdicoesSemMisturarEscudos() {
        var info = casos.criar(escudo, documento("Notas", "Primeira versão"));
        var c = casos.adicionar(escudo, info.getId(), 20, 40, 300, 200);
        UUID painelId = c.getPainelId();
        casos.atualizar(escudo, info.getId(), documento("Notas editadas", "Nova versão"));
        var bloco = casos.buscarContainer(escudo, c.getId());
        assertEquals("Nova versão", ((Documento)bloco.getInfograma()).getTexto());
        assertEquals(painelId, bloco.getPainelId());
        assertEquals(c.getId(), bloco.getId());
        assertThrows(ConflitoException.class, () -> casos.adicionar(escudo, info.getId(), 0, 0, 10, 10));
        assertThrows(RecursoNaoEncontradoException.class, () -> casos.buscar(outro, info.getId()));
        assertThrows(RecursoNaoEncontradoException.class, () -> casos.adicionar(outro, info.getId(), 0, 0, 10, 10));
        assertTrue(casos.consultar(outro).getNavInfo().listarInfogramas().isEmpty());
    }
    @Test void removerBlocoPreservaInformacaoExcluirInformacaoRemoveBloco() {
        var info = casos.criar(escudo, documento("Notas", "Texto"));
        var bloco = casos.adicionar(escudo, info.getId(), 0, 0, 10, 10);
        casos.remover(escudo, bloco.getId());
        assertNotNull(casos.buscar(escudo, info.getId()));
        casos.adicionar(escudo, info.getId(), 0, 0, 10, 10);
        casos.excluir(escudo, info.getId());
        assertTrue(casos.consultar(escudo).getPainel().getContainers().isEmpty());
        assertThrows(RecursoNaoEncontradoException.class, () -> casos.buscar(escudo, info.getId()));
    }
    @Test void falhaDescartaEdicaoECopiasNaoModificamBanco() {
        var info = casos.criar(escudo, documento("Notas", "Texto"));
        assertThrows(IllegalArgumentException.class, () -> casos.adicionar(escudo, info.getId(), 0, 0, -1, 10));
        assertTrue(casos.consultar(escudo).getPainel().getContainers().isEmpty());
        ((Documento)casos.buscar(escudo, info.getId())).editarTexto("Não salvo");
        assertEquals("Texto", ((Documento)casos.buscar(escudo, info.getId())).getTexto());
        conteudos.alterar(escudo, e -> { e.getNavInfo().listarInfogramas().getFirst().renomear("Temporário"); return true; });
        assertEquals("Temporário", casos.buscar(escudo, info.getId()).getTitulo());
    }
    @Test void tabelasReconstituemIdsCelulasEChancesEPermitemSorteio() {
        var dados = new InfogramaDados(TipoInfograma.TABELA_ROLAVEL, "Encontros", null,
                List.of("Criatura"), List.of(List.of("Goblin")), List.of(new InfogramaDados.Chance(0, 1, 6)), null, null);
        var t = (TabelaRolavel)casos.criar(escudo, dados);
        var recarregada = (TabelaRolavel)casos.buscar(escudo, t.getId());
        assertEquals(t.getLinhas().getFirst().getId(), recarregada.getLinhas().getFirst().getId());
        assertEquals(t.getColunas().getFirst().getId(), recarregada.getColunas().getFirst().getId());
        assertSame(recarregada.getLinhas().getFirst().getCampos().getFirst(), recarregada.getColunas().getFirst().getCampos().getFirst());
        assertEquals("Goblin", casos.gerar(escudo, t.getId()));
        assertThrows(ConflitoException.class, () -> casos.atualizar(escudo, t.getId(), documento("Notas", "Não pode trocar tipo")));
    }
    @Test void validaEstruturaTiposEIntervalosIncorretos() {
        assertThrows(IllegalArgumentException.class, () -> casos.criar(escudo,
                new InfogramaDados(TipoInfograma.TABELA, "Tabela", null, List.of("A"), List.of(List.of()), null, null, null)));
        assertThrows(IllegalArgumentException.class, () -> casos.criar(escudo,
                new InfogramaDados(TipoInfograma.DOCUMENTO, "Texto", "OK", List.of("Inválido"), null, null, null, null)));
        assertThrows(IllegalArgumentException.class, () -> casos.criar(escudo,
                new InfogramaDados(TipoInfograma.TABELA_ROLAVEL, "Tabela", null, List.of("A"), List.of(List.of("a")),
                        List.of(new InfogramaDados.Chance(1, 1, 6)), null, null)));
    }
    @Test void paginacaoFiltroLiteralENomes() {
        casos.criar(escudo, documento("Notas 100%", "A"));
        casos.criar(escudo, documento("Notas", "B"));
        var nomes = casos.criar(escudo, new InfogramaDados(TipoInfograma.BANCO_NOMES, "Nomes", null, null, null, null, List.of("Aria"), List.of("Silva")));
        assertEquals("Aria Silva", casos.gerar(escudo, nomes.getId()));
        assertEquals(1, casos.listar(escudo, "%", null, 0, 20).size());
        assertEquals(1, casos.listar(escudo, null, TipoInfograma.DOCUMENTO, 1, 1).size());
        assertThrows(IllegalArgumentException.class, () -> casos.listar(escudo, null, null, Integer.MAX_VALUE, 100));
    }
}
