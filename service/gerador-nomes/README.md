# Gerador de nomes e NPCs — serviço gRPC Go

O microsserviço Go expõe o domínio pela operação gRPC `shieldman.nomes.v1.GeradorNPC/Gerar`. O domínio continua usando somente a biblioteca padrão; as dependências de gRPC ficam nos adaptadores e nos executáveis. Em Go, os modelos são `structs` com métodos.

A [ADR 0001](../../docs/decisoes/0001-geracao-npcs-go.md) registra a responsabilidade, os motivos da separação, as alternativas consideradas e os custos de manter o processo separado da API.

## Iniciar e fazer uma chamada

Com Docker Desktop aberto, execute no PowerShell:

```powershell
Set-Location 'C:\WorkSpace\Java\Shield-Man\Shield-Man'
docker compose up -d --build nomes
docker compose run --rm testar-nomes
```

O segundo comando inicia o servidor. O terceiro executa um cliente gRPC que lê `examples/gerar_npc.json`, envia o pedido pela rede e imprime a resposta. Por exemplo:

```json
{
  "primeiroNome": "Aria",
  "sobrenome": "Pedra",
  "ocupacao": "Ferreira",
  "nomeCompleto": "Aria Pedra"
}
```

Altere as listas no arquivo `examples/gerar_npc.json` e repita `docker compose run --rm testar-nomes`. Não é necessário reconstruir a imagem para mudar esse arquivo de exemplo.

Outros pedidos já preparados:

```powershell
docker compose run --rm testar-nomes -endereco nomes:50051 -arquivo /examples/sem_sobrenome.json
docker compose run --rm testar-nomes -endereco nomes:50051 -arquivo /examples/invalido.json
```

O primeiro devolve um NPC sem o campo `sobrenome`. O segundo termina com erro gRPC `InvalidArgument`, pois não contém primeiros nomes.

Para verificar o serviço e acompanhar seus registros:

```powershell
docker compose ps nomes
docker compose logs -f nomes
```

Ctrl+C encerra a exibição dos logs. Para parar somente o gerador, execute `docker compose stop nomes`.

## Endereço e outros clientes

- No computador: `127.0.0.1:50051`, sem TLS, para desenvolvimento local.
- Na rede do Compose: `nomes:50051`.
- Serviço: `shieldman.nomes.v1.GeradorNPC`; método: `Gerar`.
- `NOMES_GRPC_PORT` altera a porta publicada no computador. Dentro do contêiner, a porta continua sendo 50051.
- O health check usa o protocolo padrão `grpc.health.v1`, e reflection permite descobrir o serviço em ferramentas como Postman e grpcurl.

No Postman, crie uma requisição **gRPC**, informe `127.0.0.1:50051`, use a descoberta por reflection e selecione `GeradorNPC/Gerar`. Envie o JSON do exemplo. A Swagger UI da API Java documenta HTTP; o serviço gRPC é acessado por seu cliente próprio.

Se já tiver grpcurl instalado, pode listar e chamar o serviço:

```powershell
grpcurl -plaintext 127.0.0.1:50051 list
Get-Content -Raw service/gerador-nomes/examples/gerar_npc.json | grpcurl -plaintext -d '@' 127.0.0.1:50051 shieldman.nomes.v1.GeradorNPC/Gerar
```

O limite de mensagem recebida é 4 MiB. O cliente de exemplo usa prazo de 5 segundos. Pedidos inválidos retornam `INVALID_ARGUMENT`; falhas internas inesperadas retornam `INTERNAL` sem detalhes privados. Os catálogos são independentes por chamada e o serviço não precisa de PostgreSQL.

## Modelos

| Tipo | Responsabilidade |
| --- | --- |
| `BancoNomes` | Catálogo com nome, primeiros nomes, sobrenomes e ocupações |
| `PrimeiroNome` | Valor validado de um primeiro nome |
| `Sobrenome` | Valor validado de um sobrenome |
| `Ocupacao` | Valor validado de uma ocupação de NPC |
| `NPC` | Resultado com primeiro nome, sobrenome opcional e ocupação |
| `GeradorNPC` | Sorteia uma entrada de cada lista e constrói o resultado |
| `Sorteador` | Interface para substituir a aleatoriedade nos testes |

```text
service/gerador-nomes/
  go.mod
  go.sum
  Dockerfile
  cmd/servidor/main.go
  cmd/cliente/main.go
  cmd/exemplo/main.go
  gen/nomes/v1/       Mensagens e interfaces geradas do .proto
  examples/          Pedidos JSON para testar
  internal/application/gerar_npc.go
  internal/adapter/grpc/servidor.go
  internal/domain/
    banco_nomes.go
    primeiro_nome.go
    sobrenome.go
    ocupacao.go
    npc.go
    gerador_npc.go
    validacao.go
    domain_test.go
```

O banco de nomes é uma coleção do domínio, não uma conexão com PostgreSQL. Os catálogos ficam em memória durante cada pedido e não têm identificação persistente. `internal/application` monta o catálogo e chama o domínio; `internal/adapter/grpc` converte pedidos, respostas e erros.

## Regras

- O nome do banco e os textos cadastrados devem ser UTF-8 válidos e não vazios; espaços externos são removidos. O limite é 150 caracteres Unicode por texto.
- Um banco pode começar vazio e receber opções aos poucos. Para gerar um NPC, é obrigatório ter pelo menos um primeiro nome e uma ocupação.
- O sobrenome é opcional. Quando a lista está vazia, `NomeCompleto()` retorna somente o primeiro nome, sem espaço extra.
- A geração escolhe independentemente uma entrada de cada lista disponível e não consome as opções cadastradas.
- A ordem e as repetições são preservadas. Repetir uma entrada aumenta sua frequência no sorteio.
- As listas retornadas são cópias. Alterá-las não modifica o banco. Os valores de nome e ocupação não permitem alterar diretamente seu texto interno.
- Os erros podem ser identificados com `errors.Is`, para o futuro adaptador gRPC convertê-los em respostas adequadas.

O banco deve ser montado antes da geração. Se um futuro repositório compartilhar um catálogo entre requisições, ele deve coordenar suas alterações; os modelos não incluem bloqueios de infraestrutura.

## Exemplo

Os construtores e métodos de inclusão retornam erros, que devem ser tratados. Um trecho de uso, dentro deste módulo:

```go
banco, err := domain.NovoBancoNomes("NPCs da taverna")
if err != nil {
    return err
}
if err := banco.AdicionarPrimeiroNome("Aria"); err != nil {
    return err
}
if err := banco.AdicionarSobrenome("Ventobravo"); err != nil {
    return err
}
if err := banco.AdicionarOcupacao("Taverneira"); err != nil {
    return err
}

npc, err := domain.NovoGeradorNPC().Gerar(banco)
if err != nil {
    return err
}
fmt.Println(npc.NomeCompleto()) // Aria Ventobravo
fmt.Println(npc.Ocupacao())     // Taverneira
```

O exemplo completo, com imports e mais opções cadastradas, está em `cmd/exemplo/main.go`.

## Testar

Com Go 1.26 ou posterior instalado, a partir da raiz do projeto:

```powershell
Set-Location service/gerador-nomes
go test ./...
go run ./cmd/exemplo
```

Com Docker Desktop aberto, sem instalar Go no Windows, execute a partir da raiz do projeto:

```powershell
$pastaGo = (Resolve-Path './service/gerador-nomes').Path
docker run --rm --mount "type=bind,source=$pastaGo,target=/app" -w /app golang:1 go test ./...
docker run --rm --mount "type=bind,source=$pastaGo,target=/app" -w /app golang:1 go run ./cmd/exemplo
```

Para executar os testes pelo ambiente Docker do projeto, incluindo detecção de condições de corrida:

```powershell
docker compose run --rm --build testes-nomes
```

Os testes cobrem validação, acentos, proteção das listas, nomes repetidos, ausência de dados obrigatórios, sobrenome opcional, geração controlada, mensagens serializadas por gRPC, códigos de erro, cancelamento, health, reflection e requisições concorrentes independentes. O módulo não depende de PostgreSQL ou Maven. `go.mod` e `go.sum` fixam as dependências de transporte.

## Código gerado e build

O contrato compartilhado está em `protos/shieldman/nomes/v1/gerador_npc.proto`. As mensagens e interfaces Go geradas ficam em `gen/nomes/v1` e não devem ser editadas manualmente. Para regenerá-las, execute na raiz:

```powershell
docker compose run --rm --build gerar-proto-go
```

O Dockerfile usa Go 1.27.4 e versões fixadas dos plugins (`protoc-gen-go` v1.36.12 e `protoc-gen-go-grpc` v1.6.2). O build regenera o código a partir do contrato e produz uma imagem final com os executáveis do servidor e do cliente, executados sem usuário root. Ao alterar o contrato ou o código, reconstrua com `docker compose up -d --build nomes`.

Para execução nativa, abra dois terminais dentro de `service/gerador-nomes`: no primeiro, `go run ./cmd/servidor`; no segundo, `go run ./cmd/cliente -arquivo examples/gerar_npc.json`. `GRPC_ADDR` configura o endereço de escuta do servidor (padrão `:50051`).

## Próxima etapa

O contrato, a geração de código, o servidor Go e o cliente Java estão implementados. A API chama o Go em `POST /npcs/gerar` e também pode usar um banco de nomes de um escudo. Veja [o pedido e a resposta do contrato](../../protos/README.md) e [como testar a integração pela API Java](../../docs/integracao-go.md).
