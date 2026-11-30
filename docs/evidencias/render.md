# API publicada no Render

Data da verificação: 30/11/2026.

URL fornecida pelo responsável e verificada com requisições HTTP: [https://shieldman-api.onrender.com](https://shieldman-api.onrender.com).

| Requisição | Resultado observado |
| --- | --- |
| `GET /q/health/ready` | `200`, com `status: UP`. |
| `GET /q/swagger-ui/` | `200`. |
| `GET /mestres` | `200`, com lista vazia no momento da verificação. |
| `GET /q/openapi?format=json` | `200`, título `ShieldMan API`, OpenAPI `3.1.0`. |
| `POST /npcs/gerar` | `503`, em `application/problem+json`, com o Go indisponível no ambiente publicado. |
| `GET /mestres`, após a falha da geração | `200`. |
| `GET /q/health/ready`, após a falha da geração | `200`, com `status: UP`. |

Corpo enviado à geração, que não cria um cadastro:

```json
{"primeirosNomes":["Aria"],"ocupacoes":["Ferreira"]}
```

A verificação pública consultou os cadastros e executou uma geração sem persistência. Não criou, alterou nem excluiu mestres ou escudos. A aplicação e o acesso aos cadastros continuaram disponíveis após a falha do serviço Go.

O banco já havia recebido as migrações por tarefa, conforme a [evidência da migração no Neon](migracao-neon.md). Uma demonstração de recuperação do mesmo cadastro depois de um redeploy pode ser acrescentada pelo grupo. Os logs internos do Render e seu identificador de deploy não foram acessados nesta verificação por HTTP.
