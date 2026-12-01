# Registro de uso de IA no ShieldMan

Ferramenta utilizada: OpenAI Codex, com assistência por conversa e operações no repositório.

Este registro descreve o apoio prestado no desenvolvimento. O grupo deve complementá-lo com outras ferramentas utilizadas e com a revisão efetivamente realizada por seus integrantes.

## Atividades assistidas

- Modelagem e explicação das classes Java de mestres, escudos, biblioteca de infogramas, painel e contêineres.
- Implementação dos repositórios em memória e PostgreSQL, mapeamentos JPA, migrações e configuração Flyway.
- Implementação e documentação de rotas CRUD, filtros, paginação, validação e respostas em problem details.
- Configuração de OpenAPI e Swagger UI e explicação da organização das camadas.
- Desenvolvimento do domínio Go para geração de NPCs, contrato Protobuf, adaptadores gRPC e cliente Java.
- Preparação de testes unitários, de integração e de arquitetura e conferência de uma violação proposital do ArchUnit.
- Preparação do CI com Buf, testes Go e suíte Java com PostgreSQL.
- Preparação dos Dockerfiles, ambiente Compose, health checks, tarefa de migração, configuração do Render e documentação da implantação.
- Orientação sobre a configuração do Neon e leitura dos resultados fornecidos pelo responsável pelo projeto.
- Redação das ADRs, documentação e roteiros de apresentação.

## Verificações registradas

Foram executadas verificações locais com testes automatizados, PostgreSQL temporário e chamadas HTTP/gRPC. Os resultados estão descritos em [testes](testes.md), [CI](ci.md) e [evidências](evidencias/README.md).

O responsável pelo projeto executou as migrações no Neon e forneceu as saídas de aplicação inicial e repetição. A URL pública da API foi informada pelo responsável e conferida por HTTP. Os registros distinguem esses resultados das verificações locais.

## Revisão do grupo

As contribuições assistidas devem ser lidas e compreendidas pelos integrantes que as apresentam e submetem. A conversa incluiu explicações das pastas, das classes, do contrato, dos testes e da implantação; isso não substitui a revisão individual do código.

Antes da entrega, o grupo deve acrescentar os responsáveis pela revisão e eventuais correções feitas a partir dela. Este registro não atribui autoria humana nem certifica uma revisão que não foi informada.
