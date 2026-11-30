# Contrato gRPC de geração de nomes e NPCs

O contrato compartilhado está em `shieldman/nomes/v1/gerador_npc.proto`. Java e Go devem gerar seus tipos e código de comunicação a partir desse mesmo arquivo, evitando cópias editadas separadamente.

## Operação

- Serviço: `shieldman.nomes.v1.GeradorNPC`.
- Método: `Gerar`, uma chamada que recebe um pedido e devolve uma resposta.
- Nome completo do método gRPC: `/shieldman.nomes.v1.GeradorNPC/Gerar`.
- Pacote Java das mensagens: `com.equipe.shieldman.grpc.nomes.v1`.
- Import Go das mensagens: `shieldman/gerador-nomes/gen/nomes/v1`, com nome de pacote `nomesv1`.

O pedido contém as listas de primeiros nomes, sobrenomes e ocupações. O serviço Go poderá construir um `BancoNomes` em memória com essas opções e chamar o `GeradorNPC` do domínio. O contrato não exige banco de dados próprio nem um identificador de catálogo.

## Exemplo de mensagens

Representação JSON do pedido, usando os nomes de campos do ProtoJSON:

```json
{
  "primeirosNomes": ["Aria", "Tor"],
  "sobrenomes": ["Pedra", "Ventobravo"],
  "ocupacoes": ["Ferreira", "Taverneiro"]
}
```

Uma resposta possível:

```json
{
  "primeiroNome": "Aria",
  "sobrenome": "Pedra",
  "ocupacao": "Ferreira",
  "nomeCompleto": "Aria Pedra"
}
```

Se `sobrenomes` estiver vazio ou ausente, a resposta omite `sobrenome` e `nomeCompleto` contém apenas o primeiro nome. O campo de resposta usa `optional` para os clientes identificarem essa ausência. Os exemplos JSON ilustram os dados; o transporte gRPC padrão usa mensagens Protobuf binárias.

## Regras e erros

Primeiros nomes e ocupações precisam ter pelo menos uma opção. Os textos não podem ser vazios, são normalizados removendo espaços externos e aceitam até 150 caracteres Unicode. A lista de sobrenomes pode estar vazia, mas cada sobrenome informado deve ser válido. As listas preservam ordem e repetições.

Essas regras serão verificadas no adaptador/serviço usando o domínio: as declarações `repeated string` e os comentários do `.proto` não impõem quantidade mínima nem limite de texto automaticamente.

| Situação | Status gRPC esperado |
| --- | --- |
| NPC gerado | `OK` |
| Lista obrigatória vazia ou texto inválido | `INVALID_ARGUMENT` |
| Falha interna inesperada | `INTERNAL`, sem expor dados privados |

Os erros usam os status do gRPC; a resposta de sucesso não contém campos de erro. Timeout e indisponibilidade deverão ser tratados pelo cliente Java quando a integração for implementada.

## Validar o arquivo

O CI executa `buf lint` na raiz, usando o `buf.yaml`. Para repetir com Docker Desktop aberto no PowerShell:

```powershell
docker run --rm --mount "type=bind,source=${PWD},target=/workspace,readonly" -w /workspace bufbuild/buf:1.75.0 lint
```

São aplicadas as regras `STANDARD`, com três exceções de nomenclatura limitadas ao contrato existente: `SERVICE_SUFFIX`, `RPC_REQUEST_STANDARD_NAME` e `RPC_RESPONSE_STANDARD_NAME`. Elas preservam `GeradorNPC`, `GerarNPCPedido` e `GerarNPCResposta`, já usados por Java e Go. Os demais arquivos seguem todas as regras padrão. Veja [o workflow de CI](../docs/ci.md).

Com o compilador `protoc` instalado, execute na raiz do projeto:

```powershell
New-Item -ItemType Directory -Force './target/proto-validacao' | Out-Null
protoc --proto_path=protos --include_source_info --descriptor_set_out=target/proto-validacao/gerador_npc.pb shieldman/nomes/v1/gerador_npc.proto
```

O arquivo `.pb` gerado é um descritor do contrato para validação e ferramentas; não inicia o servidor. `target` é ignorado pelo Git. A geração do código gRPC em Go e Java precisará dos plugins correspondentes.

## Evolução e próxima etapa

Os números dos campos identificam os dados na comunicação. Preserve os números e tipos dos campos existentes. Ao remover um campo, reserve seu número e nome com `reserved`; novos campos devem usar números novos. Alterações incompatíveis devem ser planejadas em uma nova versão do pacote.

O contrato é implementado pelo servidor Go e consumido pela API Java. As mensagens e interfaces Go ficam em `service/gerador-nomes/gen/nomes/v1`; execute `docker compose run --rm --build gerar-proto-go` na raiz para regenerá-las. O build Docker do serviço também gera o código usando o contrato compartilhado. No Java, o plugin Quarkus gera as mensagens e o cliente a partir desta pasta em `target/generated-sources/grpc`. Veja [como chamar o servidor](../service/gerador-nomes/README.md) e [a integração pela API Java](../docs/integracao-go.md).
