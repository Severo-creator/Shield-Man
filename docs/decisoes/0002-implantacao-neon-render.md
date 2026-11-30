# ADR 0002 Implantação da API no Render com PostgreSQL no Neon

Data: 30/11/2026.

Estado: implementada. Migrações aplicadas no Neon e repetição sem novas migrações confirmadas pelo grupo; API publicada no Render e verificada por HTTP em 30/11/2026.

## Contexto

A API Quarkus precisa ser demonstrada em uma plataforma de containers com PostgreSQL gerenciado, migrações reproduzíveis, segredos fora do repositório e verificação de saúde. A geração de NPCs usa um processo Go, mas o cadastro de mestres, escudos e conteúdos precisa funcionar quando esse processo não estiver acessível.

## Decisão

Preparar a API como imagem Docker com Java 21 em dois estágios: Maven compila e uma imagem JRE executa o aplicativo com usuário sem privilégios de administrador. O Render constrói a imagem a partir do repositório; `render.yaml` descreve o serviço e solicita as credenciais no painel.

Usar PostgreSQL no Neon com conexão JDBC direta e TLS, usuário e senha em variáveis de ambiente. O pool da API empacotada aceita até cinco conexões. A plataforma fornece a porta HTTP por `PORT`.

Aplicar as migrações pela tarefa `mise run migrar`, antes de cada implantação. A tarefa executa Flyway na mesma imagem da API, sem iniciar o servidor. No Render, `QUARKUS_FLYWAY_MIGRATE_AT_START=false` mantém a aplicação do esquema separada da inicialização. Os deploys automáticos ficam desligados para permitir a migração antes da atualização. Hibernate continua sem gerar ou alterar o esquema.

Usar `/q/health/ready` como health check da plataforma: verifica a API e sua conexão com o PostgreSQL. O serviço Go não integra essa verificação. A geração externa continua tendo prazo máximo e erros HTTP próprios.

Manter o Go no ambiente local nesta implantação inicial. As operações que dependem dele retornam `503` se o serviço estiver indisponível, enquanto as demais continuam respondendo. A integração gRPC completa é demonstrada localmente.

## Alternativas consideradas

- Executar API, Go e PostgreSQL em uma única máquina: oferece controle sobre a rede, mas exige operação do servidor e do banco pelo grupo.
- Usar PostgreSQL local no serviço Render: tornaria a persistência dependente do armazenamento do container e não atenderia à escolha de banco gerenciado no Neon.
- Migrar no editor SQL: perde a execução reproduzível por tarefa e pode deixar o histórico Flyway inconsistente.
- Usar pre-deploy command do Render: adequado para serviços pagos; a tarefa local evita depender desse recurso.
- Publicar o Go junto da API: exigiria uma configuração de rede compatível com gRPC; pode ser adotado depois, mantendo o contrato existente.

## Consequências

O banco possui ciclo de vida independente dos containers da API. O build não precisa das credenciais do Neon, e a aplicação não espera uma conexão com Go para ficar pronta. A implantação exige aplicar a tarefa no banco correto e copiar os mesmos valores de conexão para o Render.

Sem o Go no ambiente publicado, a geração de NPCs fica indisponível nessa URL. Como ainda não há autenticação, a URL de demonstração aceita alterações nos cadastros e deve usar dados de demonstração. Planos e limites das plataformas precisam ser conferidos na criação do serviço.

As evidências externas estão em `docs/evidencias/migracao-neon.md` e `docs/evidencias/render.md`, e as URLs reais estão no README. A URL pública verificada é `https://shieldman-api.onrender.com`.

## Referências

- [Neon e Quarkus JDBC](https://neon.com/docs/guides/quarkus-jdbc)
- [Java e conexão JDBC no Neon](https://neon.com/docs/guides/java)
- [Docker no Render](https://render.com/docs/docker)
- [Health checks no Render](https://render.com/docs/health-checks)
- [Etapas de deploy e pre-deploy](https://render.com/docs/deploys)
