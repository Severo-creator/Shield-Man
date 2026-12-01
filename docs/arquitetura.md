# Separação de camadas (T6)

Os pacotes Java partem de `src/main/java/com/equipe/shieldman`:

```text
domain/
  model/          Objetos e regras: Mestre, Escudo, Painel, Infograma etc.
  repository/     Interfaces: MestreRepository, EscudoRepository e ConteudoRepository.
  service/        Porta de geração de NPCs, sem dependência de gRPC.
application/      Casos de uso, validação de entrada e exceções da aplicação.
api/              Adaptadores HTTP: rotas, pedidos, respostas e erros HTTP.
infra/
  persistence/    Adaptadores PostgreSQL: JPA, Panache e conversões.
  memory/         Adaptadores em memória usados nos testes sem banco.
  config/         Montagem dos casos de uso pelo CDI do Quarkus.
  grpc/           Adaptador do cliente gRPC que chama o serviço Go.
```

## Direção das dependências

O domínio contém os objetos e os contratos que as outras camadas utilizam. Seus imports são exclusivamente da biblioteca padrão Java ou de outros arquivos dentro de `domain`. Não há import de Quarkus, Jakarta, Hibernate, Panache, JDBC, HTTP, `application`, `api` ou `infra` nesse pacote.

Os casos de uso em `application` dependem do domínio. Por exemplo, `GerenciarEscudos` recebe `domain.repository.EscudoRepository` e `domain.repository.MestreRepository`, sem conhecer as implementações PostgreSQL. Essa camada também continua sem imports de framework ou infraestrutura.

As rotas em `api` recebem pedidos HTTP e chamam os casos de uso. Elas convertem os resultados para JSON e as exceções para respostas HTTP. Não importam entidades JPA nem repositórios PostgreSQL.

Os adaptadores em `infra/persistence` implementam as interfaces do domínio usando Panache e entidades JPA. `PersistenciaMapper` concentra as conversões. `infra/memory` implementa as mesmas interfaces com mapas para os testes. `infra/config` é responsável pela montagem dos casos de uso com os beans CDI.

Para conteúdos, `GerenciarConteudos` recebe a porta `ConteudoRepository`, e `ConteudoMapper` concentra a conversão do grafo de informações e blocos. `ConteudoResource` usa DTOs de `ConteudoHttp`, sem serializar diretamente entidades JPA. As alterações no agregado são transacionais e serializadas por escudo pelo adaptador PostgreSQL; o domínio continua sem imports de framework.

```text
api → application → domain
infra/persistence → domain (e tipos da aplicação usados para validação/erros)
infra/memory → domain (e tipos da aplicação usados para validação/erros)
infra/config → application e interfaces do domínio
```

Uma alteração no banco ou no transporte HTTP não exige adicionar dependências dessas tecnologias ao domínio.

Na geração de NPCs, `domain.service.GeradorNPC` é a porta de saída e `infra/grpc/GeradorNPCGrpcAdapter` chama o Go. `application.GerarNPC` depende dessa porta e do repositório de conteúdos, sem importar gRPC. `NPCResource` e a rota do banco de nomes convertem os pedidos HTTP. As classes geradas do contrato ficam no build, fora do domínio.

A [ADR 0001](decisoes/0001-geracao-npcs-go.md) registra a decisão de separar a geração em Go e seus custos. A [ADR 0002](decisoes/0002-implantacao-neon-render.md) registra a implantação. O diagrama dos serviços está no [README](../README.md#arquitetura-dos-serviços).

## O que mudou

As classes antes em `com.equipe.shieldman.model` foram movidas para `com.equipe.shieldman.domain.model`. As interfaces antes em `com.equipe.shieldman.repository` foram movidas para `com.equipe.shieldman.domain.repository`. Os imports de produção e de testes foram atualizados, e os testes do modelo acompanham o novo pacote.

As URLs da API, os corpos JSON e as migrações continuam os mesmos: esta alteração reorganiza o código Java.

## Conferência

Para inspecionar os imports do domínio, use a busca do IntelliJ limitada à pasta `domain`, procurando por `import`. Todos devem apontar para `java.*` ou `com.equipe.shieldman.domain.*`.

Com ripgrep, a conferência pode ser feita na raiz do projeto:

```powershell
rg '^import ' src/main/java/com/equipe/shieldman/domain
```

Execute `mise run test-unit` para os testes sem banco e `mise run test-integration` para a API com PostgreSQL temporário. A suíte completa é `mise run test`, com Docker Desktop aberto.

`ArquiteturaTest` usa ArchUnit para verificar automaticamente as dependências do domínio e dos casos de uso. Execute `mise run test-architecture`. Uma violação proposital com JPA, JDBC e gRPC foi inserida, detectada e removida. Veja [as regras e como repetir essa conferência](testes.md).
