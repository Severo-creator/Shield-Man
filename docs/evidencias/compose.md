# Verificação do ambiente Docker Compose

Data: 30/11/2026.

Foi criado um projeto Compose separado, `shieldman-compose-check`, com volume PostgreSQL novo e portas próprias para não alterar o ambiente de desenvolvimento. As imagens foram construídas a partir dos Dockerfiles do repositório.

```text
docker compose --env-file target/compose-check/test.env -p shieldman-compose-check up -d --build --wait

api     healthy
db      healthy
nomes   healthy
```

As portas de teste foram 18080 para HTTP, 55433 para PostgreSQL e 55051 para Go. A API continuou usando os endereços internos `db:5432` e `nomes:50051`.

| Verificação | Resultado observado |
| --- | --- |
| Inicialização com banco vazio | Flyway aplicou V1 e V2; dois registros de migração bem-sucedida. |
| `GET /q/health/ready` | `UP`. |
| `GET /q/swagger-ui/` | `200`. |
| `POST /npcs/gerar` com Aria, Pedra e Ferreira | `200`, com nome completo `Aria Pedra`. |
| Cadastro de mestre e escudo relacionado | Criados e consultados por HTTP. |
| Reinício apenas da API | O mesmo escudo foi recuperado com `200`. |
| Go parado após a inicialização | Geração retornou `503` na verificação, prontidão continuou `UP` e consulta do escudo retornou `200`. |
| Go reativado | Os três serviços voltaram ao estado saudável. |

O ambiente isolado de teste foi removido após a verificação. O volume de desenvolvimento e o banco Neon não foram utilizados.
