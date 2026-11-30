package com.equipe.shieldman.infra.persistence;

import com.equipe.shieldman.domain.model.*;
import jakarta.persistence.EntityManager;
import java.util.*;

/** Único ponto de reconstituição e gravação do grafo de conteúdos. */
public final class ConteudoMapper {
    private ConteudoMapper() { }

    public static Escudo carregar(EntityManager em, EscudoJpa registro) {
        var paineis = em.createQuery("from PainelJpa where escudoId = :id", PainelJpa.class).setParameter("id", registro.id).getResultList();
        Escudo escudo = Escudo.reconstituir(registro.id, registro.mestre.id, registro.nome,
                paineis.isEmpty() ? registro.id : paineis.getFirst().id);
        em.createQuery("from InfogramaJpa where escudoId = :id order by ordem", InfogramaJpa.class)
                .setParameter("id", registro.id).getResultList()
                .forEach(i -> escudo.getNavInfo().adicionarInfograma(carregarInfograma(em, i)));
        em.createQuery("from ContainerJpa where escudoId = :id order by ordem", ContainerJpa.class)
                .setParameter("id", registro.id).getResultList().forEach(c -> escudo.getPainel().restaurarContainer(
                        c.id, c.infogramaId, c.x, c.y, c.largura, c.altura));
        return escudo;
    }

    public static Infograma carregarInfograma(EntityManager em, InfogramaJpa i) {
        switch (i.tipo) {
            case DOCUMENTO -> { return Documento.reconstituir(i.id, i.titulo, em.find(DocumentoJpa.class, i.id).texto); }
            case BANCO_NOMES -> {
                return BancoNomes.reconstituir(i.id, i.titulo,
                        em.createQuery("select n.nome from NomeBancoJpa n where n.id.bancoNomesId = :id order by n.id.ordem", String.class)
                                .setParameter("id", i.id).getResultList(),
                        em.createQuery("select n.sobrenome from SobrenomeBancoJpa n where n.id.bancoNomesId = :id order by n.id.ordem", String.class)
                                .setParameter("id", i.id).getResultList());
            }
            default -> {
                var colunas = em.createQuery("from ColunaJpa where tabelaId = :id order by ordem", ColunaJpa.class).setParameter("id", i.id).getResultList();
                var linhas = em.createQuery("from LinhaJpa where tabelaId = :id order by ordem", LinhaJpa.class).setParameter("id", i.id).getResultList();
                Map<ValorCampoId, String> campos = new HashMap<>();
                em.createQuery("from ValorCampoJpa where tabelaId = :id", ValorCampoJpa.class).setParameter("id", i.id).getResultList()
                        .forEach(c -> campos.put(c.id, c.campo));
                var valores = linhas.stream().map(l -> colunas.stream().map(c -> Objects.requireNonNull(
                        campos.get(new ValorCampoId(l.id, c.id)), "Célula ausente no banco.")).toList()).toList();
                var cids = colunas.stream().map(c -> c.id).toList();
                var titulos = colunas.stream().map(c -> c.titulo).toList();
                var lids = linhas.stream().map(l -> l.id).toList();
                if (i.tipo == TipoInfogramaJpa.TABELA) { return Tabela.reconstituir(i.id, i.titulo, cids, titulos, lids, valores); }
                TabelaRolavel tabela = TabelaRolavel.reconstituir(i.id, i.titulo, cids, titulos, lids, valores);
                em.createQuery("from ValorChanceJpa where tabelaId = :id", ValorChanceJpa.class).setParameter("id", i.id).getResultList()
                        .forEach(c -> tabela.definirChance(c.linhaId, c.valorMinimo, c.valorMaximo));
                return tabela;
            }
        }
    }

    /** Chamado com o escudo bloqueado e dentro de uma transação. Preserva os UUIDs. */
    public static void salvar(EntityManager em, Escudo escudo) {
        if (em.find(NavInfoJpa.class, escudo.getId()) == null) {
            var nav = new NavInfoJpa(); nav.escudoId = escudo.getId(); em.persist(nav); em.flush();
        }
        if (em.find(PainelJpa.class, escudo.getPainel().getId()) == null) {
            var painel = new PainelJpa(); painel.id = escudo.getPainel().getId(); painel.escudoId = escudo.getId();
            em.persist(painel); em.flush();
        }
        // Sincroniza o agregado em uma transação; nenhuma exclusão intermediária é publicada.
        em.createNativeQuery("DELETE FROM container WHERE escudo_id = ?1").setParameter(1, escudo.getId()).executeUpdate();
        em.createNativeQuery("DELETE FROM infograma WHERE escudo_id = ?1").setParameter(1, escudo.getId()).executeUpdate();
        em.clear();
        int ordem = 0;
        for (Infograma info : escudo.getNavInfo().listarInfogramas()) { salvarInfograma(em, escudo.getId(), info, ordem++); }
        ordem = 0;
        for (var c : escudo.getPainel().getContainers()) {
            var registro = new ContainerJpa(); registro.id = c.getId(); registro.escudoId = escudo.getId();
            registro.painelId = escudo.getPainel().getId(); registro.infogramaId = c.getInfograma().getId();
            registro.ordem = ordem++; registro.x = c.getX(); registro.y = c.getY();
            registro.largura = c.getLargura(); registro.altura = c.getAltura(); em.persist(registro);
        }
        em.flush();
    }

    private static void salvarInfograma(EntityManager em, UUID escudoId, Infograma info, int ordem) {
        var registro = new InfogramaJpa(); registro.id = info.getId(); registro.escudoId = escudoId;
        registro.titulo = info.getTitulo(); registro.tipo = TipoInfogramaJpa.valueOf(TipoInfograma.de(info).name()); registro.ordem = ordem;
        em.persist(registro); em.flush();
        if (info instanceof Documento documento) {
            var d = new DocumentoJpa(); d.infogramaId = info.getId(); d.texto = documento.getTexto(); em.persist(d);
        } else if (info instanceof BancoNomes banco) {
            var b = new BancoNomesJpa(); b.infogramaId = info.getId(); em.persist(b); em.flush();
            for (int n = 0; n < banco.getNomes().size(); n++) {
                var nome = new NomeBancoJpa(); nome.id = new OrdemBancoId(info.getId(), n); nome.nome = banco.getNomes().get(n); em.persist(nome);
            }
            for (int n = 0; n < banco.getSobrenomes().size(); n++) {
                var nome = new SobrenomeBancoJpa(); nome.id = new OrdemBancoId(info.getId(), n); nome.sobrenome = banco.getSobrenomes().get(n); em.persist(nome);
            }
        } else if (info instanceof Tabela tabela) {
            var t = new TabelaJpa(); t.infogramaId = info.getId(); t.tipo = registro.tipo; em.persist(t); em.flush();
            if (info instanceof TabelaRolavel) {
                var tr = new TabelaRolavelJpa(); tr.tabelaId = info.getId(); em.persist(tr); em.flush();
            }
            for (var coluna : tabela.getColunas()) {
                var c = new ColunaJpa(); c.id = coluna.getId(); c.tabelaId = info.getId(); c.titulo = coluna.getTitulo(); c.ordem = coluna.getOrdem(); em.persist(c);
            }
            for (var linha : tabela.getLinhas()) {
                var l = new LinhaJpa(); l.id = linha.getId(); l.tabelaId = info.getId(); l.ordem = linha.getOrdem(); em.persist(l);
            }
            em.flush();
            for (var linha : tabela.getLinhas()) {
                for (var campo : linha.getCampos()) {
                    var c = new ValorCampoJpa(); c.id = new ValorCampoId(campo.getLinhaId(), campo.getColunaId());
                    c.tabelaId = info.getId(); c.campo = campo.getCampo(); em.persist(c);
                }
            }
            if (tabela instanceof TabelaRolavel rolavel) {
                for (var chance : rolavel.getChances()) {
                    var c = new ValorChanceJpa(); c.linhaId = chance.getLinhaId(); c.tabelaId = info.getId();
                    c.valorMinimo = chance.getValorMinimo(); c.valorMaximo = chance.getValorMaximo(); em.persist(c);
                }
            }
        }
        em.flush();
    }
}
