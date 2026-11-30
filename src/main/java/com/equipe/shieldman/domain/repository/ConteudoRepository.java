package com.equipe.shieldman.domain.repository;

import com.equipe.shieldman.domain.model.*;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

/** A alteração deve ser atômica e serializada por escudo para evitar perda de edições. */
public interface ConteudoRepository {
    Optional<Escudo> buscar(UUID escudoId);
    default boolean existe(UUID escudoId) { return buscar(escudoId).isPresent(); }
    List<Infograma> listar(UUID escudoId, String titulo, TipoInfograma tipo, int pagina, int tamanho);
    <T> Optional<T> alterar(UUID escudoId, Function<Escudo, T> alteracao);
}
