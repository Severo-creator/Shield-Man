package com.equipe.shieldman.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

/** Requer API Java e serviço Go em execução, com a configuração real do cliente. */
@EnabledIfEnvironmentVariable(named = "SHIELDMAN_TEST_GRPC", matches = "true")
class NPCGrpcHttpTest {
    private final HttpClient client = HttpClient.newHttpClient();
    private final ObjectMapper json = new ObjectMapper();
    private final String base = System.getenv().getOrDefault("SHIELDMAN_API_URL", "http://localhost:8080");

    private JsonNode pedir(String metodo, String path, Object body, int esperado) throws Exception {
        var req = HttpRequest.newBuilder(URI.create(base + path)).timeout(Duration.ofSeconds(15));
        var payload = body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body));
        if (body != null) { req.header("Content-Type", "application/json"); }
        var resposta = client.send(req.method(metodo, payload).build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(esperado, resposta.statusCode(), resposta.body());
        if (esperado >= 400) { assertTrue(resposta.headers().firstValue("Content-Type").orElse("").contains("application/problem+json")); }
        return resposta.body().isBlank() ? json.nullNode() : json.readTree(resposta.body());
    }

    @Test void javaEnviaCatalogoAoGoERetornaNPC() throws Exception {
        var r = pedir("POST", "/npcs/gerar", Map.of("primeirosNomes", List.of(" Aria "), "sobrenomes", List.of(" Pedra "), "ocupacoes", List.of(" Ferreira ")), 200);
        assertEquals("Aria Pedra", r.path("nomeCompleto").asText());
        assertEquals("Ferreira", r.path("ocupacao").asText());
        r = pedir("POST", "/npcs/gerar", Map.of("primeirosNomes", List.of("Aria"), "ocupacoes", List.of("Ferreira")), 200);
        assertTrue(r.path("sobrenome").isNull());
        assertEquals("Aria", r.path("nomeCompleto").asText());
    }

    @Test void entradasInvalidasRetornam400() throws Exception {
        for (var body : List.of(Map.of(), Map.of("primeirosNomes", List.of(), "ocupacoes", List.of("A")),
                Map.of("primeirosNomes", List.of("A"), "ocupacoes", List.of()),
                Map.of("primeirosNomes", List.of("A"), "ocupacoes", List.of(" ")),
                Map.of("primeirosNomes", List.of("A".repeat(151)), "ocupacoes", List.of("B")))) {
            pedir("POST", "/npcs/gerar", body, 400);
        }
    }

    @Test void usaBancoDeNomesPersistidoERespeitaEscudoETipo() throws Exception {
        String mestre = null, escudo = null, outro = null;
        try {
            mestre = pedir("POST", "/mestres", Map.of("nome", "teste-grpc-" + UUID.randomUUID()), 201).get("id").asText();
            escudo = pedir("POST", "/escudos", Map.of("nome", "Campanha gRPC", "mestreId", mestre), 201).get("id").asText();
            outro = pedir("POST", "/escudos", Map.of("nome", "Outra", "mestreId", mestre), 201).get("id").asText();
            String raiz = "/escudos/" + escudo + "/infogramas";
            String info = pedir("POST", raiz, Map.of("tipo", "BANCO_NOMES", "titulo", "Nomes", "nomes", List.of("Aria"), "sobrenomes", List.of("Pedra")), 201).get("id").asText();
            var resposta = pedir("POST", raiz + "/" + info + "/npc", Map.of("ocupacoes", List.of("Ferreira")), 200);
            assertEquals("Aria Pedra", resposta.get("nomeCompleto").asText());
            assertEquals("Ferreira", resposta.get("ocupacao").asText());
            pedir("POST", "/escudos/" + outro + "/infogramas/" + info + "/npc", Map.of("ocupacoes", List.of("Ferreira")), 404);
            String doc = pedir("POST", raiz, Map.of("tipo", "DOCUMENTO", "titulo", "Notas", "texto", "A"), 201).get("id").asText();
            pedir("POST", raiz + "/" + doc + "/npc", Map.of("ocupacoes", List.of("Ferreira")), 409);
            assertEquals(1, pedir("GET", raiz + "/" + info, null, 200).path("nomes").size());
        } finally {
            if (outro != null) { pedir("DELETE", "/escudos/" + outro, null, 204); }
            if (escudo != null) { pedir("DELETE", "/escudos/" + escudo, null, 204); }
            if (mestre != null) { pedir("DELETE", "/mestres/" + mestre, null, 204); }
        }
    }
}
