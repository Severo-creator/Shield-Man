package com.equipe.shieldman.infra.persistence;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ConexaoNeonTest {
    @Test
    void separaCredenciaisEDefineJdbcComTls() {
        var conexao = ConexaoNeon.interpretar("  postgresql://dono:senha_de_teste@ep-exemplo.aws.neon.tech/neondb?sslmode=require&channel_binding=require  ");
        assertEquals("jdbc:postgresql://ep-exemplo.aws.neon.tech:5432/neondb?sslmode=require&channelBinding=require", conexao.url());
        assertEquals("dono", conexao.usuario());
        assertEquals("senha_de_teste", conexao.senha());
        assertFalse(conexao.url().contains("senha_de_teste"));
        assertFalse(conexao.toString().contains("senha_de_teste"));
    }

    @Test
    void preservaMaisEDecodificaCredenciaisEscapadas() {
        var conexao = ConexaoNeon.interpretar("postgres://dono%40grupo:s%3Ae%40n+ha%2B@ep-exemplo.aws.neon.tech:5433/neondb");
        assertEquals("dono@grupo", conexao.usuario());
        assertEquals("s:e@n+ha+", conexao.senha());
        assertTrue(conexao.url().contains(":5433/"));
    }

    @Test
    void rejeitaSenhaMascaradaComOrientacao() {
        for (String mascara : new String[]{"********", "\u2022\u2022\u2022", "\u25cf\u25cf\u25cf"}) {
            var erro = assertThrows(IllegalArgumentException.class, () -> ConexaoNeon.interpretar(
                    "postgresql://dono:" + mascara + "@ep-exemplo.aws.neon.tech/neondb"));
            assertTrue(erro.getMessage().contains("Show password"));
        }
    }

    @Test
    void rejeitaPoolerParaMigracao() {
        var erro = assertThrows(IllegalArgumentException.class, () -> ConexaoNeon.interpretar(
                "postgresql://dono:senha_de_teste@ep-exemplo-pooler.aws.neon.tech/neondb"));
        assertTrue(erro.getMessage().contains("Connection pooling"));
    }

    @Test
    void errosDeFormatoNaoExibemConexaoNemSenha() {
        for (String texto : new String[]{"jdbc:postgresql://dono:segredo_de_teste@host/banco",
                "postgresql://dono:segredo_de_teste@host/banco com espaco",
                "postgresql://dono:segredo_de_teste@host/", "postgresql://host/banco",
                "postgresql://dono:segredo_de_teste@host:99999/banco"}) {
            var erro = assertThrows(IllegalArgumentException.class, () -> ConexaoNeon.interpretar(texto));
            assertFalse(erro.getMessage().contains("segredo_de_teste"));
            assertNull(erro.getCause());
        }
        assertThrows(IllegalArgumentException.class, () -> ConexaoNeon.interpretar(null));
    }
}
