package com.equipe.shieldman.infra.persistence;

import org.flywaydb.core.Flyway;

/** Executa as migrações como uma tarefa, sem iniciar a API nem o cliente gRPC. */
public final class MigrarBanco {
    private MigrarBanco() { }

    public static void main(String[] args) {
        boolean neon = args.length > 0 && "neon".equals(args[0]);
        ConexaoNeon conexao = neon ? ConexaoNeon.interpretar(obrigatoria("NEON_DATABASE_URL")) : null;
        String url = neon ? conexao.url() : obrigatoria("DB_URL");
        String usuario = neon ? conexao.usuario() : obrigatoria("DB_USER");
        String senha = neon ? conexao.senha() : obrigatoria("DB_PASSWORD");
        if (!url.startsWith("jdbc:postgresql://")) {
            throw new IllegalArgumentException("DB_URL deve usar o formato jdbc:postgresql://host:porta/banco.");
        }
        var flyway = Flyway.configure().dataSource(url, usuario, senha)
                .locations("classpath:db/migration").cleanDisabled(true).load();
        var resultado = flyway.migrate();
        var atual = flyway.info().current();
        System.out.printf("Migrações aplicadas: %d. Esquema na versão: %s.%n",
                resultado.migrationsExecuted, atual == null ? "nenhuma" : atual.getVersion());
    }

    private static String obrigatoria(String nome) {
        String valor = System.getenv(nome);
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("Defina " + nome + " no ambiente antes de executar a migração.");
        }
        return valor;
    }
}
