package com.equipe.shieldman.application;

import com.equipe.shieldman.domain.model.*;
import com.equipe.shieldman.domain.repository.ConteudoRepository;
import com.equipe.shieldman.domain.service.GeradorNPC;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class GerarNPC {
    private final GeradorNPC gerador;
    private final ConteudoRepository conteudos;

    public GerarNPC(GeradorNPC gerador, ConteudoRepository conteudos) {
        this.gerador = Objects.requireNonNull(gerador);
        this.conteudos = Objects.requireNonNull(conteudos);
    }
    public NPCGerado executar(CatalogoNPC catalogo) { return gerador.gerar(Objects.requireNonNull(catalogo)); }

    public NPCGerado doBanco(UUID escudoId, UUID infogramaId, List<String> ocupacoes) {
        Escudo escudo = conteudos.buscar(Entrada.id(escudoId))
                .orElseThrow(() -> new RecursoNaoEncontradoException("Escudo não encontrado."));
        Infograma info = escudo.getNavInfo().buscarInfograma(Entrada.id(infogramaId))
                .orElseThrow(() -> new RecursoNaoEncontradoException("Informação não encontrada neste escudo."));
        if (!(info instanceof BancoNomes banco)) { throw new ConflitoException("A informação deve ser um banco de nomes."); }
        // A consulta ao repositório termina antes da chamada de rede.
        return executar(new CatalogoNPC(banco.getNomes(), banco.getSobrenomes(), ocupacoes));
    }
}
