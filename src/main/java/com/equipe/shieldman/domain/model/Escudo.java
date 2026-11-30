package com.equipe.shieldman.domain.model;

import java.util.Objects;
import java.util.UUID;

/** Organização de informações de uma campanha ou sessão. */
public final class Escudo {
    private final UUID id;
    private final UUID mestreId;
    private String nome;
    private final NavInfo navInfo;
    private final Painel painel;

    Escudo(UUID mestreId, String nome) {
        this(UUID.randomUUID(), mestreId, nome);
    }

    private Escudo(UUID id, UUID mestreId, String nome) {
        this(id, mestreId, nome, UUID.randomUUID());
    }

    private Escudo(UUID id, UUID mestreId, String nome, UUID painelId) {
        this.id = Objects.requireNonNull(id);
        this.mestreId = Objects.requireNonNull(mestreId);
        renomear(nome);
        this.navInfo = new NavInfo();
        this.painel = new Painel(painelId, navInfo);
    }

    public static Escudo reconstituir(
            UUID id, UUID mestreId, String nome) {
        return new Escudo(id, mestreId, nome);
    }
    public UUID getId() {
        return id;
    }

    public static Escudo reconstituir(UUID id, UUID mestreId, String nome, UUID painelId) {
        return new Escudo(id, mestreId, nome, painelId);
    }

    public void excluirInfograma(UUID id) {
        navInfo.removerInfograma(id);
        painel.getContainers().stream().filter(c -> c.getInfograma().getId().equals(id))
                .toList().forEach(c -> painel.removerContainer(c.getId()));
    }

    public void substituirInfograma(Infograma info) {
        navInfo.substituirInfograma(info);
        var anteriores = painel.getContainers();
        anteriores.forEach(c -> painel.removerContainer(c.getId()));
        anteriores.forEach(c -> painel.restaurarContainer(c.getId(), c.getInfograma().getId(),
                c.getX(), c.getY(), c.getLargura(), c.getAltura()));
    }

    public UUID getMestreId() {
        return mestreId;
    }

    public String getNome() {
        return nome;
    }

    public void renomear(String nome) {
        this.nome = Validacao.textoObrigatorio(nome, "Nome do escudo");
    }

    public Painel getPainel() {
        return painel;
    }

    public NavInfo getNavInfo() {
        return navInfo;
    }
}
