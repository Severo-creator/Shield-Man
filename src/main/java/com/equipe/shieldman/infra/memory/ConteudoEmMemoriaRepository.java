package com.equipe.shieldman.infra.memory;

import com.equipe.shieldman.domain.model.*;
import com.equipe.shieldman.domain.repository.ConteudoRepository;
import com.equipe.shieldman.application.Entrada;
import java.util.*;
import java.util.function.Function;

/** Usa o mesmo banco dos cadastros, sem CDI. Uma exceção descarta toda a edição. */
public final class ConteudoEmMemoriaRepository implements ConteudoRepository {
    private final BancoEmMemoria banco;
    public ConteudoEmMemoriaRepository(BancoEmMemoria banco) { this.banco = Objects.requireNonNull(banco); }

    @Override public synchronized Optional<Escudo> buscar(UUID id) {
        Escudo cadastro = banco.escudos.get(id);
        if (cadastro == null) { return Optional.empty(); }
        Escudo salvo = banco.conteudos.get(id);
        Escudo copia = salvo == null ? Escudo.reconstituir(id, cadastro.getMestreId(), cadastro.getNome(), id) : copiar(salvo);
        copia.renomear(cadastro.getNome());
        return Optional.of(copia);
    }
    @Override public synchronized List<Infograma> listar(UUID id, String titulo, TipoInfograma tipo, int pagina, int tamanho) {
        Entrada.paginacao(pagina, tamanho);
        return buscar(id).map(e -> e.getNavInfo().listarInfogramas().stream()
                .filter(i -> tipo == null || TipoInfograma.de(i) == tipo)
                .filter(i -> i.getTitulo().toLowerCase(Locale.ROOT).contains(Entrada.filtro(titulo)))
                .skip((long)pagina * tamanho).limit(tamanho).toList()).orElse(List.of());
    }
    @Override public synchronized <T> Optional<T> alterar(UUID id, Function<Escudo, T> operacao) {
        var existente = buscar(id);
        if (existente.isEmpty()) { return Optional.empty(); }
        Escudo copia = existente.get();
        T retorno = operacao.apply(copia);
        banco.conteudos.put(id, copiar(copia));
        return Optional.of(retorno);
    }
    private static Escudo copiar(Escudo original) {
        Escudo e = Escudo.reconstituir(original.getId(), original.getMestreId(), original.getNome(), original.getPainel().getId());
        original.getNavInfo().listarInfogramas().forEach(i -> e.getNavInfo().adicionarInfograma(copiar(i)));
        original.getPainel().getContainers().forEach(c -> e.getPainel().restaurarContainer(c.getId(), c.getInfograma().getId(),
                c.getX(), c.getY(), c.getLargura(), c.getAltura()));
        return e;
    }
    private static Infograma copiar(Infograma i) {
        if (i instanceof Documento d) { return Documento.reconstituir(i.getId(), i.getTitulo(), d.getTexto()); }
        if (i instanceof BancoNomes b) { return BancoNomes.reconstituir(i.getId(), i.getTitulo(), b.getNomes(), b.getSobrenomes()); }
        Tabela t = (Tabela)i;
        var cids = t.getColunas().stream().map(Coluna::getId).toList();
        var titulos = t.getColunas().stream().map(Coluna::getTitulo).toList();
        var lids = t.getLinhas().stream().map(Linha::getId).toList();
        var valores = t.getLinhas().stream().map(l -> l.getCampos().stream().map(ValorCampo::getCampo).toList()).toList();
        if (i instanceof TabelaRolavel r) {
            TabelaRolavel copia = TabelaRolavel.reconstituir(i.getId(), i.getTitulo(), cids, titulos, lids, valores);
            r.getChances().forEach(c -> copia.definirChance(c.getLinhaId(), c.getValorMinimo(), c.getValorMaximo()));
            return copia;
        }
        return Tabela.reconstituir(i.getId(), i.getTitulo(), cids, titulos, lids, valores);
    }
}
