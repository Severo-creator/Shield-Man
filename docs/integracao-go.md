# API Java chamando o gerador Go

A API Java usa um cliente gRPC gerado do mesmo contrato que o servidor Go. O fluxo é:

```text
Swagger / cliente HTTP → NPCResource → GerarNPC → GeradorNPCGrpcAdapter
                                                   ↓ gRPC
                                            Serviço Go GeradorNPC
```

## Iniciar

Com Docker Desktop aberto, na raiz do projeto:

```powershell
docker compose up -d --build --wait
```

O Go atende em `127.0.0.1:50051`, o PostgreSQL em `127.0.0.1:5433` e a API em `http://localhost:8080`. Os três serviços são iniciados pelo Compose. Veja [a configuração, as portas e o cuidado com as variáveis usadas no Neon](compose.md).

Para desenvolver a API fora do container, pare primeiro `api` com `docker compose stop api`, mantenha `db` e `nomes` iniciados e execute `mise exec -- mvn quarkus:dev`. Se preferir o Maven instalado neste computador:

```powershell
$env:JAVA_HOME = 'C:\Users\User\AppData\Local\mise\installs\java\21.0.2'
& 'C:\Users\User\AppData\Local\mise\installs\maven\3.9.16\apache-maven-3.9.16\bin\mvn.cmd' quarkus:dev
```

O Maven baixa a extensão gRPC e gera os tipos Java na primeira compilação. O diretório de origem é `protos`, configurado no plugin Quarkus do `pom.xml`; não há uma cópia do contrato editada dentro do Java. Os arquivos gerados ficam em `target/generated-sources/grpc`.

## Gerar diretamente pelo HTTP

Na [Swagger UI](http://localhost:8080/q/swagger-ui/), procure **Geração de NPCs** e execute `POST /npcs/gerar`:

```json
{
  "primeirosNomes": ["Aria", "Tor"],
  "sobrenomes": ["Pedra"],
  "ocupacoes": ["Ferreira", "Taverneiro"]
}
```

Resposta possível, com HTTP `200`:

```json
{
  "primeiroNome": "Aria",
  "sobrenome": "Pedra",
  "ocupacao": "Ferreira",
  "nomeCompleto": "Aria Pedra"
}
```

Para testar sem Swagger:

```powershell
Invoke-RestMethod -Method Post -Uri 'http://localhost:8080/npcs/gerar' -ContentType 'application/json' -Body '{"primeirosNomes":["Aria"],"sobrenomes":["Pedra"],"ocupacoes":["Ferreira"]}'
```

`sobrenomes` pode ser omitido ou vazio; nesse caso, `sobrenome` é `null` no JSON HTTP e o nome completo contém apenas o primeiro nome. Primeiros nomes e ocupações são obrigatórios. Cada lista aceita até 1000 opções; os textos são normalizados removendo espaços externos e aceitam até 150 caracteres Unicode. A ordem e as repetições são preservadas.

Essa operação gera um resultado sem criar um cadastro de NPC ou uma ficha no banco. Por isso, retorna `200`, sem `Location`.

## Usar um banco de nomes do escudo

Para reaproveitar primeiros nomes e sobrenomes já cadastrados em um infograma `BANCO_NOMES`, execute:

```http
POST /escudos/{escudoId}/infogramas/{id}/npc
```

Envie somente as ocupações:

```json
{"ocupacoes":["Ferreira","Taverneiro"]}
```

A API lê os nomes do infograma, encerra a consulta ao repositório e envia o catálogo ao Go. As ocupações valem para aquela geração e não são gravadas no infograma. Recursos ausentes ou de outro escudo retornam `404`; um infograma de outro tipo retorna `409`.

A rota anterior `GET /escudos/{escudoId}/infogramas/{id}/resultado` mantém sua operação de sorteio de tabela ou nome simples em Java. A geração de NPC com ocupação usa as novas rotas POST e o serviço Go.

## Configuração e erros

| Variável | Padrão ao executar Java no computador | Uso |
| --- | --- | --- |
| `NOMES_GRPC_HOST` | `127.0.0.1` | Endereço do serviço Go |
| `NOMES_GRPC_PORT` | `50051` | Porta gRPC |
| `NOMES_GRPC_TIMEOUT_MS` | `3000` | Prazo de cada chamada, em milissegundos |

Se a API for executada dentro da rede do Compose, use `NOMES_GRPC_HOST=nomes` e `NOMES_GRPC_PORT=50051`; a porta interna continua 50051 mesmo quando a porta publicada no computador muda. O cliente usa conexão sem TLS no ambiente local.

As falhas retornam `application/problem+json`:

| Situação | HTTP |
| --- | --- |
| Catálogo inválido | `400` |
| Falha interna ou resposta inconsistente do Go | `502` |
| Go indisponível | `503` |
| Prazo de resposta excedido | `504` |

O adaptador aplica um prazo por chamada e não substitui falhas do Go por um sorteio local. Uma resposta que contém opções fora do catálogo ou nome completo inconsistente é rejeitada como falha do serviço.

## Camadas e testes

`CatalogoNPC`, `NPCGerado` e a interface `domain.service.GeradorNPC` não dependem de framework. `application.GerarNPC` conhece a interface; `infra.grpc.GeradorNPCGrpcAdapter` implementa a chamada e converte erros. As rotas recebem DTOs e chamam o caso de uso. O CDI conecta as implementações.

`mise run test` executa os testes sem depender do Go em execução, incluindo a serialização por um servidor gRPC de teste, timeout, códigos de erro e validação da resposta. Docker é necessário para a integração PostgreSQL com Dev Services. O teste de saúde verifica também que os cadastros e `/q/health/ready` continuam disponíveis após uma chamada ao Go ausente retornar `503`.

Com Java, Go e PostgreSQL em execução, habilite a integração real:

```powershell
$env:SHIELDMAN_TEST_GRPC = 'true'
mvn '-Dtest=NPCGrpcHttpTest' test
```

Os testes de integração verificam as duas rotas HTTP, sobrenome opcional, validação e isolamento por escudo, removendo apenas os próprios registros temporários.
