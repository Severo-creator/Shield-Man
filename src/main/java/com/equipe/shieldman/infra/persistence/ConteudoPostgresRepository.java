package com.equipe.shieldman.infra.persistence;

import com.equipe.shieldman.domain.model.*;
import com.equipe.shieldman.domain.repository.ConteudoRepository;
import com.equipe.shieldman.application.Entrada;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.transaction.Transactional;
import java.util.*;
import java.util.function.Function;

@ApplicationScoped
public class ConteudoPostgresRepository implements ConteudoRepository {
    @Inject EntityManager em;

    @Override @Transactional
    public Optional<Escudo> buscar(UUID id) {
        EscudoJpa escudo = em.find(EscudoJpa.class, id, LockModeType.PESSIMISTIC_READ);
        return escudo == null ? Optional.empty() : Optional.of(ConteudoMapper.carregar(em, escudo));
    }

    @Override @Transactional
    public boolean existe(UUID id) { return em.find(EscudoJpa.class, id) != null; }

    @Override @Transactional
    public List<Infograma> listar(UUID id, String titulo, TipoInfograma tipo, int pagina, int tamanho) {
        Entrada.paginacao(pagina, tamanho);
        if (em.find(EscudoJpa.class, id, LockModeType.PESSIMISTIC_READ) == null) { return List.of(); }
        var consulta = em.createQuery("from InfogramaJpa where escudoId = :id and lower(titulo) like :titulo escape '!'"
                + (tipo == null ? "" : " and tipo = :tipo") + " order by ordem, id", InfogramaJpa.class)
                .setParameter("id", id).setParameter("titulo", ConsultaNome.padrao(titulo));
        if (tipo != null) { consulta.setParameter("tipo", TipoInfogramaJpa.valueOf(tipo.name())); }
        return consulta.setFirstResult(Math.toIntExact((long)pagina * tamanho)).setMaxResults(tamanho)
                .getResultList().stream().map(i -> ConteudoMapper.carregarInfograma(em, i)).toList();
    }

    @Override @Transactional
    public <T> Optional<T> alterar(UUID id, Function<Escudo, T> operacao) {
        EscudoJpa registro = em.find(EscudoJpa.class, id, LockModeType.PESSIMISTIC_WRITE);
        if (registro == null) { return Optional.empty(); }
        Escudo escudo = ConteudoMapper.carregar(em, registro);
        T resultado = operacao.apply(escudo);
        ConteudoMapper.salvar(em, escudo);
        return Optional.of(resultado);
    }
}
