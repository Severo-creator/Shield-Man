package com.equipe.shieldman.infra.persistence;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

/** Separa a conexão copiada do Neon sem incluir credenciais na URL JDBC ou em erros. */
public record ConexaoNeon(String url, String usuario, String senha) {
    public static ConexaoNeon interpretar(String texto) {
        URI conexao;
        try {
            conexao = URI.create(texto == null ? "" : texto.strip());
        } catch (IllegalArgumentException erro) {
            throw invalida();
        }
        if (!("postgresql".equals(conexao.getScheme()) || "postgres".equals(conexao.getScheme()))
                || conexao.getHost() == null || conexao.getRawUserInfo() == null
                || conexao.getRawPath() == null || conexao.getRawPath().length() < 2
                || conexao.getFragment() != null) {
            throw invalida();
        }
        String[] credenciais = conexao.getRawUserInfo().split(":", 2);
        if (credenciais.length != 2) { throw invalida(); }
        String usuario = decodificar(credenciais[0]);
        String senha = decodificar(credenciais[1]);
        if (usuario.isBlank() || senha.isBlank()) { throw invalida(); }
        if (senha.matches("[*\u2022\u25cf]+")) {
            throw new IllegalArgumentException("A conexão contém uma senha mascarada. No Neon, clique em Show password e copie novamente a conexão completa.");
        }
        if (conexao.getHost().contains("-pooler.")) {
            throw new IllegalArgumentException("Desative Connection pooling no Neon e copie a conexão direta novamente.");
        }
        int porta = conexao.getPort() == -1 ? 5432 : conexao.getPort();
        if (porta < 1 || porta > 65535) { throw invalida(); }
        return new ConexaoNeon("jdbc:postgresql://" + conexao.getHost() + ":" + porta
                + conexao.getRawPath() + "?sslmode=require&channelBinding=require", usuario, senha);
    }

    private static String decodificar(String valor) {
        try {
            // '+' é literal em credenciais de URI; somente escapes %XX são decodificados.
            return URLDecoder.decode(valor.replace("+", "%2B"), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException erro) {
            throw invalida();
        }
    }

    private static IllegalArgumentException invalida() {
        return new IllegalArgumentException("Copie somente a conexão completa do Neon, no formato postgresql://usuario:senha@host/banco.");
    }

    @Override
    public String toString() {
        return "ConexaoNeon[url=" + url + ", usuario=" + usuario + ", senha=***]";
    }
}
