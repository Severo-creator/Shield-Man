# CI da Sprint 2 (T9)

O workflow [`.github/workflows/ci.yml`](../.github/workflows/ci.yml) contém somente os três checks obrigatórios da atividade. Ele executa em cada `push` e `pull_request`, inclusive na branch principal.

| Job | Verificação |
| --- | --- |
| Contrato - buf lint | Valida os arquivos `.proto` usando o `buf.yaml` da raiz. |
| Go - testes | Executa `go test ./...` em `service/gerador-nomes`. |
| Java - suite com PostgreSQL | Executa todos os testes Java, incluindo banco, migrações, HTTP e integração gRPC. |

## Como o job Java funciona

O GitHub inicia um PostgreSQL 17 temporário com banco `shieldman_ci` e aguarda seu health check. O job prepara Java 21 e Go, compila o servidor Go e chama `scripts/ci-test-java.sh`.

O script:

1. Empacota a API com `mvn -B -ntp package -DskipTests`. Essa etapa apenas prepara a aplicação que os testes HTTP vão acessar.
2. Inicia o servidor Go e a API Java em segundo plano.
3. Aguarda uma geração de NPC bem-sucedida pela API, verificando o caminho Java → Go.
4. Executa `mvn -B -ntp test`, com as três variáveis `SHIELDMAN_TEST_*` em `true`.
5. Encerra os processos ao terminar; em caso de falha, mostra os últimos logs dos serviços e preserva o resultado de erro.

`PersistenciaQuarkusTest` usa Docker e Dev Services para criar outro PostgreSQL temporário, com banco `shieldman_test`. Os demais testes HTTP usam a API preparada pelo script, e os testes de migração criam schemas exclusivos no `shieldman_ci`. Os serviços do GitHub são descartados ao encerrar o job. Não há acesso ao volume ou às credenciais de desenvolvimento.

Não é necessário cadastrar secrets para esses checks. As credenciais declaradas no workflow são exclusivas do banco temporário de CI. O workflow possui apenas permissão de leitura do repositório, não publica imagens e não envia comentários no Pull Request. A publicação no GHCR era opcional e ficou de fora.

## Validação do contrato

O `buf.yaml` aplica `STANDARD` aos arquivos de `protos`. Três regras de nome têm exceção somente para `gerador_npc.proto`: `SERVICE_SUFFIX`, `RPC_REQUEST_STANDARD_NAME` e `RPC_RESPONSE_STANDARD_NAME`. Isso preserva os nomes já usados pelos dois serviços, sem alterar o contrato nesta atividade. Os outros arquivos continuam sujeitos a todas as regras padrão.

## Conferir no GitHub

Depois de enviar as alterações do projeto:

1. Abra a aba **Actions** do repositório e selecione o workflow **CI**.
2. Abra a execução correspondente ao commit enviado.
3. Confira os três jobs verdes. Se um falhar, abra a etapa com erro para consultar seu log.

Os mesmos checks aparecem no Pull Request. A atividade só estará confirmada na branch principal quando uma execução do GitHub nessa branch terminar com os três jobs aprovados. A validação local não substitui essa execução remota.

## Repetir as verificações localmente

Execute os comandos na raiz do projeto com Docker Desktop aberto.

Contrato, sem instalar Buf no Windows:

```powershell
docker run --rm --mount "type=bind,source=${PWD},target=/workspace,readonly" -w /workspace bufbuild/buf:1.75.0 lint
```

Testes Go, sem instalar Go no Windows:

```powershell
docker compose run --rm --build testes-nomes go test ./...
```

Testes Java automáticos com Dev Services:

```powershell
mise run test
```

A tarefa local executa 58 testes e ignora os 18 que precisam dos serviços externos. No CI, esses serviços são preparados e os 76 testes são executados. Para habilitar as suítes externas manualmente, consulte [testes](testes.md), [migrações](esquema-banco.md) e [integração Go](integracao-go.md).

## Verificações realizadas

- `buf lint`: aprovado.
- `go test ./...`: aprovado.
- Fluxo Java do script em Linux com PostgreSQL após a T10: 71 testes aprovados; zero falhas, erros ou testes ignorados.
- Os 5 testes de leitura da conexão Neon, acrescentados depois, foram aprovados separadamente sem banco; a suíte atual totaliza 76 testes.
- Sintaxe do workflow validada com actionlint e sintaxe do script conferida com `bash -n`.

A execução [46532067459](https://github.com/Severo-creator/Shield-Man/actions/runs/46532067459), disparada por `push` na branch `main`, foi concluída com `success`. O commit verificado é `d99f4adda8073071325e2c7d5883a5c682a52dc1`. O workflow também está configurado para `pull_request`; a execução confirmada neste registro corresponde ao push.
