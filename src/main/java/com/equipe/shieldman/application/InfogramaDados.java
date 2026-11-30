package com.equipe.shieldman.application;

import com.equipe.shieldman.domain.model.*;
import java.util.List;
import java.util.UUID;

/** Comando independente de HTTP/JPA. Índices de linhas nas chances começam em zero. */
public record InfogramaDados(TipoInfograma tipo, String titulo, String texto,
        List<String> colunas, List<List<String>> linhas, List<Chance> chances,
        List<String> nomes, List<String> sobrenomes) {
    public record Chance(int linha, int minimo, int maximo) { }

    public Infograma construir(UUID id) {
        if (tipo == null) { throw new IllegalArgumentException("Informe o tipo de infograma."); }
        Entrada.nome(titulo, 150);
        switch (tipo) {
            case DOCUMENTO -> {
                rejeitar(colunas != null || linhas != null || chances != null || nomes != null || sobrenomes != null);
                if (texto == null || texto.length() > 30000) { throw new IllegalArgumentException("Texto deve ser informado e ter até 30000 caracteres."); }
                return Documento.reconstituir(id, titulo, texto);
            }
            case BANCO_NOMES -> {
                rejeitar(texto != null || colunas != null || linhas != null || chances != null);
                validarLista(nomes, 1, 1000, 150, "nomes", true);
                validarLista(sobrenomes == null ? List.of() : sobrenomes, 0, 1000, 150, "sobrenomes", true);
                return BancoNomes.reconstituir(id, titulo, nomes, sobrenomes == null ? List.of() : sobrenomes);
            }
            default -> {
                rejeitar(texto != null || nomes != null || sobrenomes != null || (tipo == TipoInfograma.TABELA && chances != null));
                validarLista(colunas, 1, 10, 1000, "colunas", true);
                if (linhas == null || linhas.size() > 100) { throw new IllegalArgumentException("Informe até 100 linhas."); }
                for (var linha : linhas) {
                    validarLista(linha, colunas.size(), colunas.size(), 3000, "células", false);
                }
                var cids = colunas.stream().map(c -> UUID.randomUUID()).toList();
                var lids = linhas.stream().map(l -> UUID.randomUUID()).toList();
                Tabela tabela = tipo == TipoInfograma.TABELA ? Tabela.reconstituir(id, titulo, cids, colunas, lids, linhas)
                        : TabelaRolavel.reconstituir(id, titulo, cids, colunas, lids, linhas);
                if (chances != null) {
                    if (chances.size() > linhas.size()) { throw new IllegalArgumentException("Há mais chances do que linhas."); }
                    var vistas = new java.util.HashSet<Integer>();
                    for (var chance : chances) {
                        if (chance == null || chance.linha() < 0 || chance.linha() >= linhas.size() || !vistas.add(chance.linha())) {
                            throw new IllegalArgumentException("Cada chance deve apontar para uma linha existente, sem repetir a linha.");
                        }
                        ((TabelaRolavel)tabela).definirChance(lids.get(chance.linha()), chance.minimo(), chance.maximo());
                    }
                }
                return tabela;
            }
        }
    }

    private static void rejeitar(boolean invalido) {
        if (invalido) { throw new IllegalArgumentException("O pedido contém campos que não pertencem ao tipo escolhido."); }
    }

    private static void validarLista(List<String> valores, int minimo, int maximo, int comprimento, String campo, boolean obrigatorio) {
        if (valores == null || valores.size() < minimo || valores.size() > maximo
                || valores.stream().anyMatch(v -> v == null || v.length() > comprimento || (obrigatorio && v.isBlank()))) {
            throw new IllegalArgumentException("Confira " + campo + ": quantidade, textos obrigatórios e tamanho máximo " + comprimento + ".");
        }
    }
}
