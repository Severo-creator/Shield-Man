# Implantar a API com PostgreSQL no Neon e container no Render

O banco fica no Neon, e a API Java roda no Render usando o `Dockerfile` da raiz. O serviço Go continua disponível no ambiente local para demonstrar a integração gRPC. O cadastro de mestres, escudos e conteúdos e os health checks da API funcionam sem o Go; a geração externa devolve `503` quando ele não está disponível.

São necessárias contas do grupo no Neon, Render e GitHub. Os arquivos preparados no repositório não criam recursos nessas contas. Escolha o plano mostrado pela plataforma antes de confirmar a criação; o Blueprint propõe o plano `free` para a API.

## 1. Criar o banco no Neon

1. Acesse [Neon](https://console.neon.tech) e crie um projeto para o ShieldMan.
2. Escolha uma região próxima à região em que publicará a API. PostgreSQL 17 corresponde ao ambiente local do projeto.
3. Abra **Connect**, escolha a branch, o banco e o usuário que serão usados na entrega.
4. Desative **Connection pooling** para obter uma conexão direta. Neste roteiro, tanto a tarefa de migração quanto a API usam essa conexão; a API limita seu pool a cinco conexões.
5. Guarde host, nome do banco, usuário e senha no gerenciador de segredos da plataforma.

O Java precisa de uma URL JDBC, com usuário e senha separados:

```text
DB_URL=jdbc:postgresql://HOST_DO_NEON:5432/NOME_DO_BANCO?sslmode=require&channelBinding=require
DB_USER=USUARIO_DO_NEON
DB_PASSWORD=SENHA_DO_NEON
```

Substitua os identificadores pelos dados reais. Não inclua `usuario:senha@` em `DB_URL`. `channelBinding` é o nome da propriedade no JDBC; o exemplo PostgreSQL da plataforma pode usar `channel_binding`. Mantenha os parâmetros TLS indicados acima. Consulte as instruções oficiais de [conexão ao Neon](https://neon.com/docs/connect/connect-from-any-app) e de [Java com JDBC](https://neon.com/docs/guides/java).

Não coloque a conexão real no README, no Blueprint nem em arquivos versionados. No Render, os três valores serão inseridos na configuração secreta do serviço. A tarefa local usa apenas variáveis do terminal.

## 2. Aplicar as migrações por tarefa

Para copiar a conexão inteira do Neon, sem separar os dados manualmente, abra **Connect**, desative **Connection pooling**, clique em **Show password** e copie a conexão completa. No PowerShell:

```powershell
$conexaoNeon = Read-Host 'Cole a conexao completa do Neon' -AsSecureString
$env:NEON_DATABASE_URL = [System.Net.NetworkCredential]::new('', $conexaoNeon).Password
try {
    mise run migrar-neon
} finally {
    Remove-Item Env:NEON_DATABASE_URL -ErrorAction SilentlyContinue
    Remove-Variable conexaoNeon -ErrorAction SilentlyContinue
}
```

A tarefa separa usuário, senha, host e banco da mesma conexão, configura o formato JDBC e TLS e rejeita senhas mascaradas como `********`. Os valores antigos de `DB_URL`, `DB_USER` e `DB_PASSWORD` não são usados nesse modo. O comando não valida a senha no Neon antes de conectar: se a senha real estiver desatualizada, redefina-a na branch/role corretas e copie novamente a conexão. A entrada fica oculta e não deve ser enviada ao chat.

Para informar os três valores separadamente, use a tarefa original `migrar`:

Abra o Docker Desktop e, no PowerShell, execute na raiz do projeto:

```powershell
Set-Location 'C:\WorkSpace\Java\Shield-Man\Shield-Man'
$env:DB_URL = Read-Host 'URL JDBC do Neon, sem usuario e senha'
$env:DB_USER = Read-Host 'Usuario do Neon'
$senhaNeon = Read-Host 'Senha do Neon' -AsSecureString
$env:DB_PASSWORD = [System.Net.NetworkCredential]::new('', $senhaNeon).Password
try {
    mise run migrar
} finally {
    Remove-Item Env:DB_URL, Env:DB_USER, Env:DB_PASSWORD -ErrorAction SilentlyContinue
    Remove-Variable senhaNeon -ErrorAction SilentlyContinue
}
```

`mise run migrar` constrói a imagem `shieldman-api:local` e executa seu comando `migrar`. A classe `infra/persistence/MigrarBanco` aplica as migrações existentes com a mesma biblioteca Flyway da aplicação, sem iniciar HTTP ou gRPC. Em um banco vazio, o resultado esperado é duas migrações aplicadas; repetindo a tarefa no mesmo banco, o resultado deve ser zero novas migrações.

O Docker recebe os nomes das variáveis, e não a senha escrita no comando. O bloco `finally` remove a conexão do terminal para que a próxima execução local da API não aponte para o Neon por engano. O mise não carrega automaticamente os valores do `.env` usado pelo Compose.

Sem mise, com essas variáveis definidas no terminal, os comandos equivalentes são:

```powershell
docker build -t shieldman-api:local .
docker run --rm --env DB_URL --env DB_USER --env DB_PASSWORD shieldman-api:local migrar
```

Guarde uma captura do resultado da tarefa, sem credenciais. Não execute os SQL manualmente no editor do Neon. As migrações aplicadas continuam versionadas em `flyway_schema_history`, e a geração do esquema pelo Hibernate continua desabilitada.

## 3. Enviar o projeto ao GitHub

Inclua em um commit os arquivos necessários da aplicação e desta etapa: `Dockerfile`, `.dockerignore`, `.gitattributes`, `render.yaml`, `scripts/container-entrypoint.sh`, `MigrarBanco.java`, alterações de dependências/configuração e documentação. Os demais fontes Java e o contrato `protos` também precisam estar no repositório para o build funcionar.

Envie o commit e confirme que a suíte CI passa. Os arquivos da pasta `target` e os valores reais de conexão ficam fora do commit.

## 4. Criar o serviço no Render

1. Acesse [Render](https://dashboard.render.com) e conecte o GitHub do grupo.
2. Use **New → Blueprint**, selecione o repositório Shield-Man e a branch `main`.
3. Selecione o arquivo `render.yaml` da raiz. Confira a proposta de serviço antes de criar.
4. Quando o Render solicitar `DB_URL`, `DB_USER` e `DB_PASSWORD`, insira os mesmos dados do Neon usados na migração.
5. Confirme a criação e acompanhe o build e os logs do deploy.

Se preferir criar como **New → Web Service**, use estes valores:

| Configuração | Valor |
| --- | --- |
| Language ou runtime | Docker |
| Branch | main |
| Dockerfile Path | `./Dockerfile` |
| Docker Build Context | Raiz do projeto |
| Health Check Path | `/q/health/ready` |
| Docker Command | Padrão do Dockerfile |
| Auto Deploy | Off, para executar a migração antes de cada atualização |
| DB_URL, DB_USER, DB_PASSWORD | Valores secretos do Neon |
| QUARKUS_FLYWAY_MIGRATE_AT_START | `false` |
| NOMES_GRPC_TIMEOUT_MS | `3000` |

A API usa `PORT` fornecida pelo Render e escuta em `0.0.0.0`. Não informe `localhost:5433` como banco no ambiente publicado. O `render.yaml` solicita as credenciais com `sync: false`; não contém seus valores. O `.dockerignore` limita os arquivos enviados para construir a imagem e exclui `.env`, `.git` e os resultados locais.

As migrações de produção são executadas pela tarefa antes do deploy. O Render oferece pre-deploy commands em serviços pagos; o roteiro não depende desse recurso. Para atualizar: aplique as migrações pelo `mise run migrar`, aguarde o CI e use **Manual Deploy → Deploy latest commit**. Consulte [Docker no Render](https://render.com/docs/docker), [deploys](https://render.com/docs/deploys) e [Blueprints](https://render.com/docs/blueprint-spec).

## 5. Verificar a implantação

Copie a URL real mostrada pelo Render. Substitua o valor abaixo por ela:

```powershell
$urlApi = Read-Host 'URL publica da API, sem barra no final'
Invoke-RestMethod "$urlApi/q/health/ready"
Invoke-RestMethod "$urlApi/mestres"
```

O health check deve responder `UP`. Ele verifica a conexão com o PostgreSQL. `/q/health/live` verifica se o processo está ativo. O Go não participa da prontidão da API.

Abra a Swagger UI em `URL_DA_API/q/swagger-ui/`. Crie um mestre e um escudo, copie seus UUIDs e consulte-os. Faça um redeploy e consulte os mesmos UUIDs: os dados devem continuar no Neon.

Para demonstrar a independência do Go, com o serviço Go não publicado:

```powershell
try {
    Invoke-RestMethod -Method Post -Uri "$urlApi/npcs/gerar" `
        -ContentType 'application/json' `
        -Body '{"primeirosNomes":["Aria"],"ocupacoes":["Ferreira"]}'
} catch {
    if ($_.Exception.Response) { [int]$_.Exception.Response.StatusCode }
    else { throw }
}
Invoke-RestMethod "$urlApi/mestres"
Invoke-RestMethod "$urlApi/q/health/ready"
```

A geração deve retornar `503`; o cadastro e a prontidão devem continuar respondendo normalmente. O cliente gRPC aplica prazo máximo de três segundos e não substitui a geração por um sorteio Java. A demonstração completa da geração permanece no ambiente local, com o serviço Go em execução.

## 6. Registrar a entrega

Atualize a seção T10 do README com as URLs reais da API e da Swagger UI. Se não houver URL funcionando, registre a tentativa de implantação com logs e prints reais em `docs/evidencias` e aponte para eles no README. O `render.yaml` sozinho descreve a configuração e não comprova que ela foi executada.

A ADR está em `docs/decisoes/0002-implantacao-neon-render.md`. Atualize seu estado depois da implantação e registre qualquer decisão diferente. Confira que capturas e logs não exibem conexão completa, usuário/senha embutidos ou valores secretos.

## Problemas comuns

- **No suitable driver / URL inválida:** use `jdbc:postgresql://host:5432/banco`, com usuário e senha separados.
- **Authentication failed:** confira a branch, o banco, o usuário e a senha no Connect do Neon e atualize os mesmos valores no Render.
- **Connection refused para localhost:** `DB_URL` não foi configurada com o host real do Neon.
- **Relation does not exist:** aplique `mise run migrar` no mesmo banco configurado no Render.
- **Health check falha:** confira os logs, os valores de conexão, TLS e o caminho `/q/health/ready`.
- **Geração responde 503 no Render:** comportamento esperado quando o Go não foi publicado; confirme os cadastros e o health check para demonstrar que a API continua disponível.

## Verificação local dos arquivos preparados

A imagem Docker foi construída e executada com usuário `10001`, limite de 512 MiB e `PORT=10000`, usando um PostgreSQL temporário separado do ambiente de desenvolvimento. A tarefa aplicou duas migrações em banco vazio e zero na repetição. O health check respondeu `UP`, a Swagger UI retornou `200`, a geração sem Go retornou `503`, e o cadastro continuou funcionando e foi recuperado após reiniciar a API. O fluxo completo da suíte passou com 71 testes, sem falhas, erros ou testes ignorados.

Essas verificações usam containers locais. Posteriormente, o grupo aplicou as migrações no Neon e publicou a API no Render. A [verificação da URL pública](evidencias/render.md) confirmou os health checks, a documentação e o funcionamento dos cadastros sem Go; a [evidência do Neon](evidencias/migracao-neon.md) registra as migrações aplicadas e sua repetição.
