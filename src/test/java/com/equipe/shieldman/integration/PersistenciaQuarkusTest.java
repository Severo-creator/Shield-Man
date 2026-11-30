package com.equipe.shieldman.integration;

import io.agroal.api.AgroalDataSource;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import io.restassured.response.Response;
import jakarta.inject.Inject;
import org.junit.jupiter.api.*;
import java.util.*;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;

/** API e PostgreSQL reais, iniciados automaticamente pelo Quarkus/Dev Services. */
@QuarkusTest
@TestProfile(PostgresDevServicesProfile.class)
class PersistenciaQuarkusTest {
    @Inject AgroalDataSource dataSource;
    private final List<String> mestres = new ArrayList<>();
    private final List<String> escudos = new ArrayList<>();
    private final String prefixo = "integracao-" + UUID.randomUUID();

    @BeforeEach
    void conferirIsolamentoAntesDeAlterarDados() throws Exception {
        try (var conn = dataSource.getConnection(); var stmt = conn.createStatement();
             var rs = stmt.executeQuery("SELECT current_database()")) {
            assertTrue(rs.next());
            assertEquals("shieldman_test", rs.getString(1), "Os testes devem usar o banco temporário do Dev Services.");
        }
    }

    private Response criar(String rota, Map<String, Object> corpo) {
        Response resposta = given().contentType("application/json").body(corpo).when().post(rota)
                .then().statusCode(201).header("Location", containsString(rota + "/")).extract().response();
        if (rota.equals("/mestres")) { mestres.add(resposta.path("id")); }
        if (rota.equals("/escudos")) { escudos.add(resposta.path("id")); }
        return resposta;
    }
    private String mestre(String nome) { return criar("/mestres", Map.of("nome", nome)).path("id"); }
    private String escudo(String mestre, String nome) { return criar("/escudos", Map.of("mestreId", mestre, "nome", nome)).path("id"); }

    @AfterEach
    void limparRegistrosCriados() {
        for (String id : escudos) { assertTrue(Set.of(204, 404).contains(given().delete("/escudos/" + id).statusCode())); }
        for (String id : mestres) { assertTrue(Set.of(204, 404).contains(given().delete("/mestres/" + id).statusCode())); }
    }

    @Test
    void apiPermaneceSaudavelEConsultaCadastrosMesmoSemGo() {
        given().get("/q/health/live").then().statusCode(200).body("status", equalTo("UP"));
        given().get("/q/health/ready").then().statusCode(200).body("status", equalTo("UP"));
        given().contentType("application/json")
                .body(Map.of("primeirosNomes", List.of("Aria"), "ocupacoes", List.of("Ferreira")))
                .post("/npcs/gerar").then().statusCode(503).contentType("application/problem+json");
        given().get("/mestres").then().statusCode(200);
        given().get("/q/health/ready").then().statusCode(200).body("status", equalTo("UP"));
    }

    @Test
    void devServicesUsaBancoTemporarioEMigracoesFlyway() throws Exception {
        try (var conn = dataSource.getConnection(); var stmt = conn.createStatement()) {
            assertTrue(conn.getMetaData().getDatabaseProductName().contains("PostgreSQL"));
            try (var rs = stmt.executeQuery("SELECT current_database(), current_user")) {
                assertTrue(rs.next()); assertEquals("shieldman_test", rs.getString(1)); assertEquals("shieldman_test", rs.getString(2));
            }
            try (var rs = stmt.executeQuery("SELECT count(*) FROM flyway_schema_history WHERE success AND version IS NOT NULL")) {
                assertTrue(rs.next()); assertEquals(2, rs.getInt(1));
            }
        }
    }

    @Test
    void crudPersisteMestreEEscudoComLocationEStatusCorretos() {
        String mestre = mestre(prefixo);
        String escudo = escudo(mestre, "Campanha");
        given().get("/mestres/" + mestre).then().statusCode(200).body("id", equalTo(mestre)).body("nome", equalTo(prefixo));
        given().get("/escudos/" + escudo).then().statusCode(200).body("mestreId", equalTo(mestre));
        given().contentType("application/json").body(Map.of("nome", "Mestre atualizado")).put("/mestres/" + mestre)
                .then().statusCode(200).body("nome", equalTo("Mestre atualizado"));
        given().contentType("application/json").body(Map.of("nome", "Campanha atualizada")).put("/escudos/" + escudo)
                .then().statusCode(200).body("nome", equalTo("Campanha atualizada"));
        // Uma consulta HTTP independente deve ler a escrita anterior no PostgreSQL.
        given().get("/escudos/" + escudo).then().statusCode(200).body("nome", equalTo("Campanha atualizada"));
        given().delete("/escudos/" + escudo).then().statusCode(204).body(emptyString());
        given().get("/escudos/" + escudo).then().statusCode(404);
        given().delete("/mestres/" + mestre).then().statusCode(204).body(emptyString());
        given().get("/mestres/" + mestre).then().statusCode(404);
    }

    @Test
    void relacionamentoExigeDonoExistenteEProtegeExclusaoDoMestre() {
        String mestre = mestre(prefixo);
        String escudo = escudo(mestre, "Campanha");
        given().queryParam("mestreId", mestre).get("/escudos").then().statusCode(200).body("id", hasItem(escudo));
        given().contentType("application/json").body(Map.of("nome", "Sem mestre", "mestreId", UUID.randomUUID().toString()))
                .post("/escudos").then().statusCode(404).contentType("application/problem+json");
        given().delete("/mestres/" + mestre).then().statusCode(409).contentType("application/problem+json");
        given().get("/escudos/" + escudo).then().statusCode(200);
    }

    @Test
    void paginacaoEFiltrosRetornamPaginasDistintasSemMisturarDonos() {
        String mestre = mestre(prefixo + "-dono");
        String outro = mestre(prefixo + "-outro");
        String a = escudo(mestre, prefixo + "-A");
        String b = escudo(mestre, prefixo + "-B");
        escudo(outro, prefixo + "-C");
        for (int pagina = 0; pagina < 3; pagina++) {
            var resposta = given().queryParam("mestreId", mestre).queryParam("nome", prefixo.toUpperCase(Locale.ROOT))
                    .queryParam("tamanho", 1).queryParam("pagina", pagina).get("/escudos").then().statusCode(200);
            if (pagina == 2) { resposta.body("size()", is(0)); }
            else { resposta.body("size()", is(1)).body("[0].id", equalTo(pagina == 0 ? a : b)); }
        }
        given().queryParam("nome", prefixo).queryParam("tamanho", 1).queryParam("pagina", 1)
                .get("/mestres").then().statusCode(200).body("size()", is(1));
        escudo(mestre, prefixo + "-100%_");
        given().queryParam("mestreId", mestre).queryParam("nome", "100%_").get("/escudos")
                .then().statusCode(200).body("size()", is(1));
        given().queryParam("tamanho", 101).get("/escudos").then().statusCode(400).contentType("application/problem+json");
    }

    @Test
    void bibliotecaEPainelSaoPersistidosComRelacionamento() {
        String mestre = mestre(prefixo);
        String escudo = escudo(mestre, "Campanha");
        String raiz = "/escudos/" + escudo;
        String info = criar(raiz + "/infogramas", Map.of("tipo", "DOCUMENTO", "titulo", "Notas", "texto", "Texto persistido")).path("id");
        String container = criar(raiz + "/painel/containers", Map.of("infogramaId", info, "x", 20, "y", 40, "largura", 300, "altura", 200)).path("id");
        given().get(raiz + "/conteudo").then().statusCode(200)
                .body("navInfo.infogramas[0].id", equalTo(info)).body("painel.containers[0].infograma.texto", equalTo("Texto persistido"));
        given().delete(raiz + "/painel/containers/" + container).then().statusCode(204);
        given().get(raiz + "/infogramas/" + info).then().statusCode(200);
    }
}
