package com.equipe.shieldman.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

/** Chamadas reais: cada requisição reabre o grafo persistido, sem compartilhar objetos. */
@EnabledIfEnvironmentVariable(named = "SHIELDMAN_TEST_API", matches = "true")
class ConteudoPostgresHttpTest {
    final HttpClient client = HttpClient.newHttpClient();
    final ObjectMapper json = new ObjectMapper();
    final String base = System.getenv().getOrDefault("SHIELDMAN_API_URL", "http://localhost:8080");
    String mestre, escudo, outro, raiz;

    HttpResponse<String> enviar(String metodo, String path, Object body) throws Exception {
        var req = HttpRequest.newBuilder(URI.create(base + path)).timeout(Duration.ofSeconds(30));
        var dados = body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(
                body instanceof String texto ? texto : json.writeValueAsString(body));
        if (body != null) { req.header("Content-Type", "application/json"); }
        return client.send(req.method(metodo, dados).build(), HttpResponse.BodyHandlers.ofString());
    }
    JsonNode pedir(String metodo, String path, Object body, int status) throws Exception {
        var r = enviar(metodo, path, body);
        assertEquals(status, r.statusCode(), r.body());
        if (status >= 400) { assertTrue(r.headers().firstValue("Content-Type").orElse("").contains("application/problem+json"), r.body()); }
        return r.body().isBlank() ? json.nullNode() : json.readTree(r.body());
    }
    @BeforeEach void preparar() throws Exception {
        mestre = pedir("POST", "/mestres", Map.of("nome", "teste-conteudos-" + UUID.randomUUID()), 201).get("id").asText();
        escudo = pedir("POST", "/escudos", Map.of("nome", "Campanha", "mestreId", mestre), 201).get("id").asText();
        outro = pedir("POST", "/escudos", Map.of("nome", "Outra", "mestreId", mestre), 201).get("id").asText();
        raiz = "/escudos/" + escudo;
    }
    @AfterEach void limpar() throws Exception {
        if (escudo != null) { enviar("DELETE", "/escudos/" + escudo, null); }
        if (outro != null) { enviar("DELETE", "/escudos/" + outro, null); }
        if (mestre != null) { enviar("DELETE", "/mestres/" + mestre, null); }
    }
    Map<String, Object> documento(String titulo, String texto) { return Map.of("tipo", "DOCUMENTO", "titulo", titulo, "texto", texto); }
    Map<String, Object> bloco(String info) { return Map.of("infogramaId", info, "x", 20, "y", 40, "largura", 300, "altura", 200); }

    @Test void fluxoDoHtmlPreservaBibliotecaEdicoesLayoutEIsolamento() throws Exception {
        var vazio = pedir("GET", raiz + "/conteudo", null, 200);
        String painel = vazio.path("painel").path("id").asText();
        assertEquals(0, vazio.path("navInfo").path("infogramas").size());
        var criacao = enviar("POST", raiz + "/infogramas", documento("Notas", "Original"));
        assertEquals(201, criacao.statusCode(), criacao.body());
        String info = json.readTree(criacao.body()).get("id").asText();
        assertTrue(criacao.headers().firstValue("Location").orElseThrow().endsWith("/infogramas/" + info));
        var r = enviar("POST", raiz + "/painel/containers", bloco(info));
        assertEquals(201, r.statusCode(), r.body());
        String container = json.readTree(r.body()).get("id").asText();
        assertTrue(r.headers().firstValue("Location").orElseThrow().endsWith("/containers/" + container));
        pedir("POST", raiz + "/painel/containers", bloco(info), 409);
        pedir("GET", "/escudos/" + outro + "/infogramas/" + info, null, 404);
        pedir("POST", "/escudos/" + outro + "/painel/containers", bloco(info), 404);
        pedir("PUT", raiz + "/infogramas/" + info, documento("Notas editadas", "Alteração compartilhada"), 200);
        var atualizado = pedir("GET", raiz + "/painel/containers/" + container, null, 200);
        assertEquals("Alteração compartilhada", atualizado.path("infograma").path("texto").asText());
        assertEquals(painel, atualizado.get("painelId").asText());
        pedir("PUT", raiz + "/painel/containers/" + container, Map.of("x", 80, "y", 120, "largura", 450, "altura", 260), 200);
        var conteudo = pedir("GET", raiz + "/conteudo", null, 200);
        assertEquals(80, conteudo.path("painel").path("containers").get(0).path("x").asInt());
        assertEquals(1, pedir("GET", raiz + "/navinfo", null, 200).path("infogramas").size());
        pedir("DELETE", raiz + "/painel/containers/" + container, null, 204);
        pedir("GET", raiz + "/infogramas/" + info, null, 200);
        pedir("POST", raiz + "/painel/containers", bloco(info), 201);
        pedir("DELETE", raiz + "/infogramas/" + info, null, 204);
        assertEquals(0, pedir("GET", raiz + "/painel", null, 200).path("containers").size());
        pedir("GET", raiz + "/infogramas/" + info, null, 404);
        assertEquals(0, pedir("GET", "/escudos/" + outro + "/conteudo", null, 200).path("navInfo").path("infogramas").size());
    }
    @Test void tabelasChancesENomesSaoConsultaveisEListagemPaginaNoBanco() throws Exception {
        var t = pedir("POST", raiz + "/infogramas", Map.of("tipo", "TABELA", "titulo", "Itens 100%", "colunas", List.of("Item", "Preço"),
                "linhas", List.of(List.of("Corda", "2 PO"))), 201);
        String id = t.get("id").asText();
        String linhaId = t.path("linhas").get(0).path("id").asText();
        assertEquals(linhaId, pedir("GET", raiz + "/infogramas/" + id, null, 200).path("linhas").get(0).path("id").asText());
        assertEquals("Corda", t.path("linhas").get(0).path("campos").get(0).path("campo").asText());
        pedir("PUT", raiz + "/infogramas/" + id, Map.of("tipo", "TABELA", "titulo", "Itens 100%", "colunas", List.of("Item"),
                "linhas", List.of(List.of("Tocha"), List.of("Corda"))), 200);
        assertEquals(2, pedir("GET", raiz + "/infogramas/" + id, null, 200).path("linhas").size());
        var rolavel = pedir("POST", raiz + "/infogramas", Map.of("tipo", "TABELA_ROLAVEL", "titulo", "Encontros", "colunas", List.of("Criatura"),
                "linhas", List.of(List.of("Goblin")), "chances", List.of(Map.of("linha", 0, "minimo", 1, "maximo", 6))), 201);
        assertEquals("Goblin", pedir("GET", raiz + "/infogramas/" + rolavel.get("id").asText() + "/resultado", null, 200).path("resultado").asText());
        var banco = pedir("POST", raiz + "/infogramas", Map.of("tipo", "BANCO_NOMES", "titulo", "Nomes", "nomes", List.of("Aria", "Aria"), "sobrenomes", List.of("Silva")), 201);
        var nome = pedir("GET", raiz + "/infogramas/" + banco.get("id").asText(), null, 200);
        assertEquals(2, nome.path("nomes").size());
        assertEquals("Aria Silva", pedir("GET", raiz + "/infogramas/" + banco.get("id").asText() + "/resultado", null, 200).path("resultado").asText());
        assertEquals(1, pedir("GET", raiz + "/infogramas?pagina=1&tamanho=1", null, 200).size());
        assertEquals(0, pedir("GET", raiz + "/infogramas?pagina=3&tamanho=1", null, 200).size());
        assertEquals(1, pedir("GET", raiz + "/infogramas?tipo=TABELA&titulo=%25", null, 200).size());
    }
    @Test void entradasInvalidasNaoRetornam500ENaoDeixamEdicoesParciais() throws Exception {
        for (Object body : List.of("null", "{}", "{\"tipo\":\"OUTRO\",\"titulo\":\"A\"}",
                "{\"tipo\":\"DOCUMENTO\",\"titulo\":\"A\",\"texto\":1}", "{\"tipo\":0,\"titulo\":\"A\",\"texto\":\"A\"}",
                documento(" ", "A"), Map.of("tipo", "TABELA", "titulo", "A", "colunas", List.of("A"), "linhas", List.of(List.of())),
                Map.of("tipo", "TABELA_ROLAVEL", "titulo", "A", "colunas", List.of("A"), "linhas", List.of(List.of("A")), "chances", List.of(Map.of("linha", 0, "minimo", 8, "maximo", 2))),
                Map.of("tipo", "BANCO_NOMES", "titulo", "A", "nomes", List.of()))) {
            pedir("POST", raiz + "/infogramas", body, 400);
        }
        for (String query : List.of("tipo=INVALIDO", "tipo=", "tipo=TABELA&tipo=DOCUMENTO", "pagina=-1", "tamanho=101", "tamanho=", "pagina=2147483647&tamanho=100")) {
            pedir("GET", raiz + "/infogramas?" + query, null, 400);
        }
        pedir("GET", "/escudos/INVALIDO/conteudo", null, 400);
        pedir("GET", "/escudos/" + UUID.randomUUID() + "/conteudo", null, 404);
        String id = pedir("POST", raiz + "/infogramas", documento("A", "Texto"), 201).get("id").asText();
        pedir("GET", raiz + "/infogramas/" + id + "/resultado", null, 409);
        pedir("POST", raiz + "/painel/containers", Map.of("infogramaId", id, "x", -1, "y", 0, "largura", 1, "altura", 1), 400);
        pedir("POST", raiz + "/painel/containers", Map.of("infogramaId", id, "x", 0, "y", 0, "largura", 1), 400);
        pedir("POST", raiz + "/painel/containers", Map.of("infogramaId", id, "x", "0", "y", 0, "largura", 1, "altura", 1), 400);
        assertEquals(0, pedir("GET", raiz + "/painel", null, 200).path("containers").size());
    }
}
