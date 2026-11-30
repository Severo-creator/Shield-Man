package com.equipe.shieldman.integration;

import io.quarkus.test.junit.QuarkusTestProfile;
import java.util.Map;

/** Configuração exclusiva do teste; não usa a URL/credenciais de desenvolvimento. */
public class PostgresDevServicesProfile implements QuarkusTestProfile {
    @Override
    public Map<String, String> getConfigOverrides() {
        return Map.ofEntries(
                Map.entry("quarkus.datasource.db-kind", "postgresql"),
                Map.entry("quarkus.datasource.devservices.enabled", "true"),
                Map.entry("quarkus.datasource.devservices.image-name", "postgres:17"),
                Map.entry("quarkus.datasource.devservices.db-name", "shieldman_test"),
                Map.entry("quarkus.datasource.devservices.username", "shieldman_test"),
                Map.entry("quarkus.datasource.devservices.password", "senha_apenas_teste"),
                Map.entry("quarkus.datasource.username", "shieldman_test"),
                Map.entry("quarkus.datasource.password", "senha_apenas_teste"),
                Map.entry("quarkus.datasource.devservices.reuse", "false"),
                Map.entry("quarkus.compose.devservices.enabled", "false"),
                Map.entry("quarkus.flyway.migrate-at-start", "true"),
                Map.entry("quarkus.hibernate-orm.schema-management.strategy", "none"),
                Map.entry("quarkus.http.test-port", "0"),
                Map.entry("quarkus.grpc.clients.nomes.port", "1"),
                Map.entry("quarkus.grpc.clients.nomes.test-port", "1"),
                Map.entry("quarkus.grpc.clients.nomes.host", "127.0.0.1"),
                Map.entry("quarkus.grpc.server.test-port", "0"));
    }
}
