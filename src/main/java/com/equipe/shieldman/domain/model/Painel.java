package com.equipe.shieldman.domain.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Área central do escudo, que contém e organiza os contêineres. */
public final class Painel {
    private final UUID id;
    private final NavInfo navInfo;
    private final List<Container> containers = new ArrayList<>();

    Painel(NavInfo navInfo) {
        this(UUID.randomUUID(), navInfo);
    }

    Painel(UUID id, NavInfo navInfo) {
        this.id = Objects.requireNonNull(id);
        this.navInfo = Objects.requireNonNull(navInfo);
    }

    public UUID getId() {
        return id;
    }

    public List<Container> getContainers() {
        return List.copyOf(containers);
    }

    public Container adicionarContainer(UUID infogramaId, double x, double y) {
        return restaurarContainer(UUID.randomUUID(), infogramaId, x, y, 240, 160);
    }

    public Container restaurarContainer(UUID containerId, UUID infogramaId, double x, double y, double largura, double altura) {
        if (buscarContainer(containerId).isPresent()) { throw new IllegalArgumentException("Contêiner já está no painel."); }
        boolean jaAdicionado = containers.stream()
                .anyMatch(container -> container.getInfograma().getId().equals(infogramaId));
        if (jaAdicionado) {
            throw new IllegalArgumentException("Infograma já está neste painel.");
        }
        Container container = Container.reconstituir(containerId, id, navInfo, infogramaId, x, y, largura, altura);
        containers.add(container);
        return container;
    }

    public Optional<Container> buscarContainer(UUID containerId) {
        return containers.stream().filter(container -> container.getId().equals(containerId)).findFirst();
    }

    public void removerContainer(UUID containerId) {
        Container container = buscarContainer(containerId)
                .orElseThrow(() -> new IllegalArgumentException("Contêiner não pertence a este painel."));
        containers.remove(container);
    }
}
