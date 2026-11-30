package com.equipe.shieldman.domain.model;

import java.util.List;

/** Dados da geração, independentes de HTTP, gRPC e persistência. */
public record CatalogoNPC(List<String> primeirosNomes, List<String> sobrenomes, List<String> ocupacoes) {
    public CatalogoNPC {
        primeirosNomes = validar(primeirosNomes, true, "primeiros nomes");
        sobrenomes = validar(sobrenomes == null ? List.of() : sobrenomes, false, "sobrenomes");
        ocupacoes = validar(ocupacoes, true, "ocupações");
    }

    private static List<String> validar(List<String> entradas, boolean obrigatorio, String campo) {
        if (entradas == null || (obrigatorio && entradas.isEmpty()) || entradas.size() > 1000) {
            throw new IllegalArgumentException("Confira " + campo + ": informe " + (obrigatorio ? "de 1 a " : "até ") + "1000 opções.");
        }
        return entradas.stream().map(valor -> {
            String texto = Validacao.textoObrigatorio(valor, campo);
            if (texto.codePoints().anyMatch(cp -> cp >= 0xD800 && cp <= 0xDFFF)) {
                throw new IllegalArgumentException("Texto inválido em " + campo + ".");
            }
            if (texto.codePointCount(0, texto.length()) > 150) {
                throw new IllegalArgumentException("Cada opção de " + campo + " deve ter até 150 caracteres.");
            }
            return texto;
        }).toList();
    }
}
