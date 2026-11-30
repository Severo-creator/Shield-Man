# Migrações aplicadas no Neon

Data do registro: 30/11/2026.

Origem: saída do PowerShell fornecida pelo responsável pelo projeto após executar a tarefa contra o banco Neon. O registro abaixo contém o comando e o resultado final, sem valores de conexão ou senha.

```text
mise run migrar
[image-api] $ docker build -t shieldman-api:local .
[+] Building 0.8s (18/18) FINISHED
[migrar] $ docker run --rm --env DB_URL --env DB_USER --env DB_PASSWORD shieldman-api:local migrar
Picked up JAVA_TOOL_OPTIONS: -XX:MaxRAMPercentage=60.0
Migrações aplicadas: 2. Esquema na versão: 2.
Finished in 26.49s
```

Esse resultado confirma a conexão com o banco e a aplicação das migrações V1 e V2.

## Repetição sem novas migrações

A segunda saída fornecida pelo responsável confirma a execução da mesma tarefa sobre o esquema já atualizado:

```text
mise run migrar
[migrar] $ docker run --rm --env DB_URL --env DB_USER --env DB_PASSWORD shieldman-api:local migrar
Picked up JAVA_TOOL_OPTIONS: -XX:MaxRAMPercentage=60.0
Migrações aplicadas: 0. Esquema na versão: 2.
Finished in 12.96s
```

Nenhuma migração foi reaplicada, e o esquema permaneceu na versão 2. A publicação posterior da API está registrada na [evidência do Render](render.md). Os hashes dos commits usados nessas execuções não foram informados.
