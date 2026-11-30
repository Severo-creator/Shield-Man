package com.equipe.shieldman.application;

import com.equipe.shieldman.domain.model.*;
import com.equipe.shieldman.domain.repository.ConteudoRepository;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

public final class GerenciarConteudos {
    private final ConteudoRepository repository;
    public GerenciarConteudos(ConteudoRepository repository) { this.repository = java.util.Objects.requireNonNull(repository); }

    public Escudo consultar(UUID escudo) {
        return repository.buscar(Entrada.id(escudo)).orElseThrow(() -> new RecursoNaoEncontradoException("Escudo não encontrado."));
    }
    public List<Infograma> listar(UUID escudo, String titulo, TipoInfograma tipo, int pagina, int tamanho) {
        Entrada.paginacao(pagina, tamanho);
        if (titulo != null && titulo.length() > 150) { throw new IllegalArgumentException("Filtro de título deve ter até 150 caracteres."); }
        if (!repository.existe(Entrada.id(escudo))) { throw new RecursoNaoEncontradoException("Escudo não encontrado."); }
        return repository.listar(escudo, titulo, tipo, pagina, tamanho);
    }
    public Infograma buscar(UUID escudo, UUID info) { return info(consultar(escudo), info); }
    public Infograma criar(UUID escudo, InfogramaDados dados) {
        Infograma novo = dados.construir(UUID.randomUUID());
        return alterar(escudo, e -> { e.getNavInfo().adicionarInfograma(novo); return novo; });
    }
    public Infograma atualizar(UUID escudo, UUID id, InfogramaDados dados) {
        Infograma novo = dados.construir(Entrada.id(id));
        return alterar(escudo, e -> {
            if (TipoInfograma.de(info(e, id)) != dados.tipo()) { throw new ConflitoException("Não é permitido trocar o tipo do infograma."); }
            e.substituirInfograma(novo); return novo;
        });
    }
    public void excluir(UUID escudo, UUID id) {
        alterar(escudo, e -> { info(e, id); e.excluirInfograma(id); return true; });
    }
    public Container adicionar(UUID escudo, UUID infoId, double x, double y, double largura, double altura) {
        return alterar(escudo, e -> {
            info(e, infoId);
            if (e.getPainel().getContainers().stream().anyMatch(c -> c.getInfograma().getId().equals(infoId))) {
                throw new ConflitoException("Essa informação já está no painel.");
            }
            Container c = e.getPainel().adicionarContainer(infoId, x, y);
            c.redimensionar(largura, altura); return c;
        });
    }
    public Container mover(UUID escudo, UUID id, double x, double y, double largura, double altura) {
        return alterar(escudo, e -> { Container c = container(e, id); c.moverPara(x, y); c.redimensionar(largura, altura); return c; });
    }
    public Container buscarContainer(UUID escudo, UUID id) { return container(consultar(escudo), id); }
    public void remover(UUID escudo, UUID id) {
        alterar(escudo, e -> { container(e, id); e.getPainel().removerContainer(id); return true; });
    }
    public String gerar(UUID escudo, UUID id) {
        Infograma info = buscar(escudo, id);
        try {
            if (info instanceof TabelaRolavel tabela) { return tabela.rolarResultado(); }
            if (info instanceof BancoNomes banco) { return banco.gerarNome(); }
            throw new ConflitoException("Somente tabela rolável e banco de nomes geram resultados.");
        } catch (IllegalStateException erro) { throw new ConflitoException(erro.getMessage()); }
    }
    private <T> T alterar(UUID escudo, Function<Escudo, T> operacao) {
        return repository.alterar(Entrada.id(escudo), operacao).orElseThrow(() -> new RecursoNaoEncontradoException("Escudo não encontrado."));
    }
    private static Infograma info(Escudo e, UUID id) {
        return e.getNavInfo().buscarInfograma(Entrada.id(id)).orElseThrow(() -> new RecursoNaoEncontradoException("Informação não encontrada neste escudo."));
    }
    private static Container container(Escudo e, UUID id) {
        return e.getPainel().buscarContainer(Entrada.id(id)).orElseThrow(() -> new RecursoNaoEncontradoException("Contêiner não encontrado neste painel."));
    }
}
