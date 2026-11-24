/**
 * Adaptadores PostgreSQL e entidades JPA, separados das classes de domínio.
 *
 * <p>Nas entidades de conteúdo, os campos de identificação (escudoId, tabelaId,
 * infogramaId etc.) são os responsáveis pela escrita das chaves estrangeiras.
 * As associações correspondentes são navegáveis, mas usam insertable=false e
 * updatable=false para não escrever a mesma coluna duas vezes. Para cadastrar
 * ou alterar um vínculo, preencha os identificadores, não apenas a associação.
 * Em uma nova consulta/contexto, o Hibernate resolve a associação pelos IDs.
 *
 * <p>Os subtipos usam entidades separadas para as tabelas da V2. DocumentoJpa,
 * TabelaJpa e BancoNomesJpa complementam InfogramaJpa; TabelaRolavelJpa também
 * complementa TabelaJpa. O tipo deve coincidir nas linhas relacionadas.
 * A herança das classes de domínio permanece independente desse mapeamento.
 *
 * <p>Não há cascade REMOVE do contêiner para o conteúdo. As exclusões em cascata
 * declaradas nas migrações são executadas pelo PostgreSQL. Flyway é o responsável
 * pelo esquema; o ORM não cria nem altera tabelas.
 */
package com.equipe.shieldman.infra.persistence;
