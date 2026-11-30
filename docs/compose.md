# Iniciar API Java, Go e PostgreSQL com Docker Compose

O Compose da raiz inicia os três serviços sem instalar Java, Maven ou Go no computador. Abra o Docker Desktop e execute na raiz do repositório:

```powershell
docker compose up -d --build --wait
docker compose ps
```

`--build` constrói as imagens a partir dos Dockerfiles. `--wait` aguarda os serviços ficarem saudáveis. A primeira execução pode baixar dependências e imagens; as seguintes usam o cache.

| Serviço | Endereço no computador | Endereço usado dentro do Compose |
| --- | --- | --- |
| API Java | `http://localhost:8080` | `api:8080` |
| Gerador Go | `127.0.0.1:50051` | `nomes:50051` |
| PostgreSQL | `127.0.0.1:5433` | `db:5432` |

Abra [Swagger UI](http://localhost:8080/q/swagger-ui/) ou [health check](http://localhost:8080/q/health/ready). Em `POST /npcs/gerar`, envie um catálogo para verificar a comunicação Java → Go.

## Configuração local e variáveis do Neon

A API do Compose usa `jdbc:postgresql://db:5432/shieldman`, `NOMES_GRPC_HOST=nomes` e porta interna gRPC `50051`. As portas publicadas no computador não alteram os endereços internos.

`DB_USER` e `DB_PASSWORD` configuram o banco local e a API. Podem ser definidos no `.env` da raiz, ignorado pelo Git. Sem substituições, os padrões de desenvolvimento são usuário `shieldman` e senha `senha_local_de_desenvolvimento`.

Se acabou de aplicar migrações no Neon nessa janela do PowerShell, remova os valores daquela conexão antes de subir o ambiente local:

```powershell
Remove-Item Env:DB_URL, Env:DB_USER, Env:DB_PASSWORD, Env:NEON_DATABASE_URL -ErrorAction SilentlyContinue
docker compose up -d --build --wait
```

O Compose volta a ler as credenciais locais do `.env` ou os padrões. Um banco já inicializado mantém os usuários e senhas com os quais seu volume foi criado; alterar as variáveis do container não troca a senha armazenada no PostgreSQL. Se surgir uma falha de autenticação, confira as credenciais originais do volume.

## Portas ocupadas

Encerre a execução da API no terminal ou na IDE antes de usar 8080 com o Compose. Para manter essa instância e abrir a API Docker em outra porta:

```powershell
$env:API_PORT = '18080'
docker compose up -d --build --wait
```

Nesse caso, a Swagger UI fica em `http://localhost:18080/q/swagger-ui/`. `DB_PORT` altera a porta externa do PostgreSQL e `NOMES_GRPC_PORT` altera a do Go.

## Dados e saúde dos serviços

O PostgreSQL usa o volume nomeado `shieldman-db`, com o prefixo do projeto Compose. As migrações Flyway são aplicadas na inicialização da API; o ORM continua com geração de esquema desativada.

A API aguarda os health checks de `db` e `nomes` antes de iniciar. Seu próprio health check usa `/q/health/ready`, verificando a conexão com o PostgreSQL. Se o Go parar depois da inicialização, os cadastros e a prontidão da API continuam disponíveis. A geração retorna `503` por indisponibilidade ou `504` caso o prazo seja esgotado.

Para acompanhar os logs, reiniciar a API e encerrar o ambiente preservando os dados:

```powershell
docker compose logs -f api
docker compose restart api
docker compose down
```

Ctrl+C encerra a exibição dos logs. O comando `down` acima preserva o volume do banco.

## Testes e desenvolvimento

`mise run up` executa o mesmo comando de construção e inicialização. A suíte Java continua disponível com `mise run test`; seus testes de integração criam outro PostgreSQL temporário via Dev Services. O serviço `api` usa uma imagem JRE de execução; os testes Maven são executados no computador pelo mise ou no CI.

Para executar Java em modo de desenvolvimento, use `docker compose stop api` e depois `mise exec -- mvn quarkus:dev`. Mantenha `db` e `nomes` em execução. Consulte [os testes](testes.md) e [a integração Go](integracao-go.md).
