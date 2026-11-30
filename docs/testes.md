# Testes da Sprint 2

As quatro atividades estão configuradas. Execute os comandos abaixo na raiz do projeto:

```powershell
Set-Location 'C:\WorkSpace\Java\Shield-Man\Shield-Man'
```

O mise fornece Java e Maven ao executar as tarefas, mesmo quando `mvn` não está no PATH do PowerShell.

| Atividade | Comando | Requer Docker? |
| --- | --- | --- |
| Domínio, casos de uso e repositórios em memória | `mise run test-unit` | Não |
| Integração PostgreSQL com Quarkus Dev Services | `mise run test-integration` | Sim |
| Arquitetura com ArchUnit | `mise run test-architecture` | Não |
| Suíte Java completa | `mise run test` | Sim |

## 1. Unitários sem banco

```powershell
mise run test-unit
```

Essa tarefa seleciona os testes de `domain`, `application` e `infra/memory`. Eles instanciam os objetos diretamente, sem `@QuarkusTest`, PostgreSQL ou serviço Go.

Exemplos existentes:

- `ModeloShieldManTest`: mestre cria escudos, contêiner consulta NavInfo e remover bloco preserva informação.
- `InfogramasTest`: tabelas, células compartilhadas, faixas de sorteio e nomes.
- `CatalogoNPCTest`: validação e proteção das listas usadas na geração de NPCs.
- `GerenciarCadastrosTest` e `GerenciarConteudosTest`: casos de uso com os repositórios em memória.
- `GerarNPCTest`: substitui a porta `GeradorNPC` por uma função falsa, sem fazer chamada gRPC.
- `RepositoriosEmMemoriaTest`: alterações em objetos recuperados só modificam o repositório quando são salvas.

Para acrescentar um teste, monte os dados, execute uma operação e confira o resultado com uma asserção. Por exemplo:

```java
@Test
void mestreCriaEscudoComSeuIdentificador() {
    Mestre mestre = new Mestre("Guilherme");
    Escudo escudo = mestre.criarEscudo("Campanha");

    assertEquals(mestre.getId(), escudo.getMestreId());
    assertEquals("Campanha", escudo.getNome());
}
```

Nos casos de uso, compartilhe o mesmo `BancoEmMemoria` entre os repositórios de mestre, escudo e conteúdo. Para integrações externas, injete uma implementação falsa da interface do domínio.

## 2. Integração com PostgreSQL

Abra o Docker Desktop e execute:

```powershell
mise run test-integration
```

`PersistenciaQuarkusTest` usa `@QuarkusTest` e o perfil `PostgresDevServicesProfile`. O Quarkus inicia a API de teste e cria um contêiner PostgreSQL 17 com banco `shieldman_test`. Flyway aplica V1 e V2 antes das chamadas HTTP. Rest Assured acessa a porta aleatória da API de teste.

Não é necessário iniciar a API, o PostgreSQL do Compose ou o serviço Go manualmente. O banco de teste usa uma porta aleatória, não monta o volume `shieldman-db` e não é reutilizado entre execuções. O teste confere o nome do banco antes de alterar dados.

Os seis testes verificam:

1. PostgreSQL temporário e migrações aplicadas.
2. CRUD de mestre e escudo, leitura após a escrita, `Location`, `200`, `201`, `204` e `404`.
3. Relacionamento: mestre existente obrigatório, filtro por dono e conflito `409` ao excluir mestre com escudos.
4. Paginação, páginas distintas, última página vazia, filtro por nome, caracteres literais e tamanho máximo.
5. Persistência do documento e do contêiner; remover o bloco preserva o conteúdo.
6. Health checks e consulta de cadastros funcionando após uma chamada ao Go indisponível retornar `503`.

O perfil aponta o cliente gRPC, inclusive sua porta de teste, para `127.0.0.1:1`, sem servidor Go. Isso permite verificar a indisponibilidade sem depender de serviços externos.

Os testes fazem chamadas HTTP reais. Cada escrita acontece na transação do repositório; uma chamada GET seguinte consulta os dados persistidos. Os cadastros de cada teste são removidos no final, e o Dev Services encerra o contêiner temporário ao terminar a execução.

A URL de desenvolvimento está restrita aos perfis `%dev` e `%prod`. No perfil de teste, Dev Services fornece a conexão. `quarkus.hibernate-orm.schema-management.strategy=none` continua preservado: quem cria o esquema é o Flyway.

## 3. Arquitetura e falha proposital

```powershell
mise run test-architecture
```

`ArquiteturaTest` usa ArchUnit para analisar as dependências efetivas no bytecode de produção:

- O domínio pode depender somente de Java e do próprio domínio.
- Os casos de uso podem depender somente de Java, domínio e aplicação.
- JDBC (`java.sql` e `javax.sql`) e cliente HTTP (`java.net.http`) são proibidos nas duas camadas.

Isso rejeita dependências de Quarkus, Jakarta, Hibernate, PostgreSQL, gRPC, Protobuf, rotas, classes geradas e adaptadores dentro do domínio ou dos casos de uso.

A conferência negativa já foi feita: uma classe temporária do domínio recebeu campos dos tipos `jakarta.persistence.EntityManager`, `java.sql.Connection` e `io.grpc.Channel`. O ArchUnit falhou indicando as três dependências. A classe e seu arquivo compilado foram removidos antes da suíte final. O registro dessa execução fica em `target/arquitetura-falha-esperada.log`, ignorado pelo Git.

Para repetir manualmente, acrescente temporariamente este campo dentro de `BancoNomes`:

```java
private jakarta.persistence.EntityManager dependenciaProibida;
```

Execute `mise run test-architecture`: o resultado esperado é `BUILD FAILURE` com `Architecture Violation`. Remova o campo e execute novamente: deve voltar a `BUILD SUCCESS`. Um import não utilizado, sozinho, não deixa necessariamente uma dependência no bytecode; por isso o exemplo usa um campo.

## 4. Suíte completa pelo mise

Com Docker Desktop aberto:

```powershell
mise run test
```

Essa tarefa executa `mvn test`, incluindo unitários, validação, adaptador gRPC em memória, mapeamentos, arquitetura e integração com Dev Services. A tarefa desabilita explicitamente as suítes manuais que apontam para uma API já aberta ou para um banco indicado por variáveis de ambiente.

O resultado esperado é `BUILD SUCCESS`, sem falhas ou erros. Alguns testes aparecem como `Skipped`: são verificações externas opcionais, habilitadas por `SHIELDMAN_TEST_API`, `SHIELDMAN_TEST_GRPC` ou `SHIELDMAN_TEST_MIGRATIONS`. A integração nova com `@QuarkusTest` não é opcional e roda normalmente.

Os relatórios de cada classe ficam em `target/surefire-reports`, com arquivos `.txt` e `.xml`. A primeira execução pode baixar dependências e a imagem auxiliar do Testcontainers. Nas seguintes, os downloads já ficam em cache.

Se preferir executar com Maven configurado no terminal:

```powershell
mvn test
mvn '-Dtest=PersistenciaQuarkusTest' test
mvn '-Dtest=ArquiteturaTest' test
```

Para o fluxo completo Java → Go, mantivemos uma suíte externa separada; veja [a integração gRPC](integracao-go.md).

## 5. Execução automática no GitHub (T9)

O [workflow CI](../.github/workflows/ci.yml) roda em push e Pull Request. Além de validar o contrato com `buf lint` e executar `go test ./...`, ele prepara PostgreSQL, compila e inicia a API Java e o servidor Go. O script `scripts/ci-test-java.sh` aguarda uma chamada Java → Go bem-sucedida antes de executar `mvn test`.

Nesse ambiente, `SHIELDMAN_TEST_API`, `SHIELDMAN_TEST_GRPC` e `SHIELDMAN_TEST_MIGRATIONS` ficam em `true`. Assim, os 18 testes externos também são executados. O banco `shieldman_ci` atende a API e os testes de migrações; `PersistenciaQuarkusTest` continua criando seu próprio banco `shieldman_test` via Dev Services. Nenhum dos dois usa os dados de desenvolvimento.

A tarefa local `mise run test` mantém o comportamento anterior, sem exigir uma API ou serviço Go aberto. Consulte [a documentação do CI](ci.md) para acompanhar os checks no GitHub.

## Verificação realizada

- `mise run test-unit`: 31 testes aprovados, sem iniciar banco.
- Integração `PersistenciaQuarkusTest`: 6 testes aprovados com PostgreSQL temporário, migrações e saúde da API sem Go.
- ArchUnit: violação proposital detectada para JPA, JDBC e gRPC; sonda removida.
- A tarefa `mise run test` seleciona 58 testes e mantém 18 verificações externas opcionais desabilitadas.
- Fluxo completo do CI conferido em Linux após a T10: 71 testes Java aprovados, sem falhas, erros ou testes ignorados, com PostgreSQL, API e servidor Go iniciados para a execução.
- Depois dessa execução, foram acrescentados e aprovados separadamente os 5 testes de `ConexaoNeonTest`, com dados fictícios e sem acessar o Neon. A suíte atual reúne 76 testes.
