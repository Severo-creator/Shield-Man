package com.equipe.shieldman.domain.model;

import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class CatalogoNPCTest {
    @Test void normalizaCopiaListasEPreservaRepeticoes() {
        var nomes = new ArrayList<>(List.of(" Aria ", "Aria"));
        var catalogo = new CatalogoNPC(nomes, null, List.of(" Ferreira "));
        nomes.clear();
        assertEquals(List.of("Aria", "Aria"), catalogo.primeirosNomes());
        assertTrue(catalogo.sobrenomes().isEmpty());
        assertEquals(List.of("Ferreira"), catalogo.ocupacoes());
        assertThrows(UnsupportedOperationException.class, () -> catalogo.ocupacoes().add("Outra"));
    }
    @Test void validaDadosAntesDaChamadaRemota() {
        assertThrows(IllegalArgumentException.class, () -> new CatalogoNPC(List.of(), null, List.of("Ferreira")));
        assertThrows(IllegalArgumentException.class, () -> new CatalogoNPC(List.of("Aria"), null, List.of()));
        for (String invalido : List.of(" ", "a".repeat(151), "\uD800")) {
            assertThrows(IllegalArgumentException.class, () -> new CatalogoNPC(List.of(invalido), null, List.of("Ferreira")));
        }
        assertDoesNotThrow(() -> new CatalogoNPC(List.of("😀".repeat(150)), null, List.of("Ferreira")));
    }
}
