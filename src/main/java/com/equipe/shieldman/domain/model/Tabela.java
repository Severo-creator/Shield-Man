package com.equipe.shieldman.domain.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

/** Centraliza alterações para manter as linhas e colunas com as mesmas células. */
public class Tabela extends Infograma {
    private final List<Linha> linhas = new ArrayList<>();
    private final List<Coluna> colunas = new ArrayList<>();

    public Tabela(String titulo) { super(titulo); }
    protected Tabela(UUID id, String titulo) { super(id, titulo); }

    public static Tabela reconstituir(UUID id, String titulo, List<UUID> colunasIds,
            List<String> titulos, List<UUID> linhasIds, List<List<String>> valores) {
        return restaurar(new Tabela(id, titulo), colunasIds, titulos, linhasIds, valores);
    }

    static <T extends Tabela> T restaurar(T tabela, List<UUID> colunasIds,
            List<String> titulos, List<UUID> linhasIds, List<List<String>> valores) {
        if (colunasIds.size() != titulos.size() || linhasIds.size() != valores.size()
                || new java.util.HashSet<>(colunasIds).size() != colunasIds.size()
                || new java.util.HashSet<>(linhasIds).size() != linhasIds.size()) {
            throw new IllegalArgumentException("Identificadores e estrutura da tabela são inconsistentes.");
        }
        Tabela base = tabela;
        for (int i = 0; i < titulos.size(); i++) { base.adicionarColuna(colunasIds.get(i), titulos.get(i)); }
        for (int i = 0; i < valores.size(); i++) { base.adicionarLinha(linhasIds.get(i), valores.get(i)); }
        return tabela;
    }

    public List<Linha> getLinhas() { return List.copyOf(linhas); }
    public List<Coluna> getColunas() { return List.copyOf(colunas); }

    public Coluna adicionarColuna(String titulo) {
        return adicionarColuna(UUID.randomUUID(), titulo);
    }

    private Coluna adicionarColuna(UUID id, String titulo) {
        Coluna coluna = new Coluna(id, titulo, colunas.size());
        for (Linha linha : linhas) {
            ValorCampo campo = new ValorCampo(linha.getId(), coluna.getId(), "");
            linha.adicionarCampo(campo);
            coluna.adicionarCampo(campo);
        }
        colunas.add(coluna);
        return coluna;
    }

    public Linha adicionarLinha(List<String> valores) {
        return adicionarLinha(UUID.randomUUID(), valores);
    }

    private Linha adicionarLinha(UUID id, List<String> valores) {
        List<String> copia = List.copyOf(Objects.requireNonNull(valores));
        if (copia.size() != colunas.size()) {
            throw new IllegalArgumentException("Informe um valor para cada coluna da tabela.");
        }
        Linha linha = new Linha(id, linhas.size());
        for (int i = 0; i < colunas.size(); i++) {
            Coluna coluna = colunas.get(i);
            ValorCampo campo = new ValorCampo(linha.getId(), coluna.getId(), copia.get(i));
            linha.adicionarCampo(campo);
            coluna.adicionarCampo(campo);
        }
        linhas.add(linha);
        return linha;
    }

    public Linha buscarLinha(UUID linhaId) {
        return linhas.stream().filter(linha -> linha.getId().equals(linhaId)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Linha não pertence a esta tabela."));
    }

    public void editarCampo(UUID linhaId, UUID colunaId, String texto) {
        ValorCampo campo = buscarLinha(linhaId).getCampos().stream()
                .filter(item -> item.getColunaId().equals(colunaId)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Coluna não pertence a esta tabela."));
        campo.editar(texto);
    }

    public String gerarTabelaTexto() {
        String cabecalho = colunas.stream().map(Coluna::getTitulo).collect(Collectors.joining(" | "));
        String corpo = linhas.stream().map(Linha::gerarTexto).collect(Collectors.joining("\n"));
        return corpo.isEmpty() ? cabecalho : cabecalho + "\n" + corpo;
    }
}
