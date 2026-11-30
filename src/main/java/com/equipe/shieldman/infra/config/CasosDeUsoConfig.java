package com.equipe.shieldman.infra.config;

import com.equipe.shieldman.application.ConsultarEscudo;
import com.equipe.shieldman.application.GerenciarEscudos;
import com.equipe.shieldman.application.GerenciarMestres;
import com.equipe.shieldman.domain.repository.EscudoRepository;
import com.equipe.shieldman.domain.repository.MestreRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;

/** Monta o caso de uso com o repositório PostgreSQL selecionado pelo CDI. */
@ApplicationScoped
public class CasosDeUsoConfig {
    @Produces
    public com.equipe.shieldman.application.GerarNPC gerarNPC(
            com.equipe.shieldman.domain.service.GeradorNPC gerador,
            com.equipe.shieldman.domain.repository.ConteudoRepository conteudos) {
        return new com.equipe.shieldman.application.GerarNPC(gerador, conteudos);
    }
    @Produces
    public com.equipe.shieldman.application.GerenciarConteudos gerenciarConteudos(
            com.equipe.shieldman.domain.repository.ConteudoRepository repository) {
        return new com.equipe.shieldman.application.GerenciarConteudos(repository);
    }
    @Produces
    public GerenciarMestres gerenciarMestres(MestreRepository mestres) {
        return new GerenciarMestres(mestres);
    }

    @Produces
    public GerenciarEscudos gerenciarEscudos(EscudoRepository escudos, MestreRepository mestres) {
        return new GerenciarEscudos(escudos, mestres);
    }

    @Produces
    public ConsultarEscudo consultarEscudo(EscudoRepository repository) {
        return new ConsultarEscudo(repository);
    }
}
