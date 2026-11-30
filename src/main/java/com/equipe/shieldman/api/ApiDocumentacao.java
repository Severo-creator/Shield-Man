package com.equipe.shieldman.api;

import org.eclipse.microprofile.openapi.annotations.OpenAPIDefinition;
import org.eclipse.microprofile.openapi.annotations.info.Info;
import jakarta.ws.rs.core.Application;

@OpenAPIDefinition(info = @Info(title = "ShieldMan API", version = "1.0.0",
        description = "Cadastros de mestres e escudos. Listagens com filtros e paginação; "
                + "erros em application/problem+json. Biblioteca de informações (NavInfo), documentos, tabelas, "
                + "bancos de nomes e blocos do painel com conteúdo, posição e tamanho persistidos."))
public class ApiDocumentacao extends Application {
}
