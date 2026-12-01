# ADR 0001 Geração de NPCs em serviço Go

Data: 30/11/2026.

Estado: implementada.

## Contexto

O ShieldMan organiza escudos de mestres de RPG, sua biblioteca de informações e os blocos do painel. Durante uma sessão, o mestre pode precisar de um NPC com nome e ocupação. A API Java mantém os cadastros e os conteúdos no PostgreSQL; a geração recebe um catálogo e devolve uma combinação, sem cadastrar uma ficha.

A entrega acadêmica inclui um serviço Go e sua integração com a API por gRPC. A responsabilidade escolhida é gerar NPCs a partir de primeiros nomes, sobrenomes opcionais e ocupações. O sorteio atual é pequeno: a escolha de um processo separado permite demonstrar e testar essa integração, mas não decorre de uma necessidade comprovada de desempenho ou de processamento pesado.

## Decisão

Executar a geração de NPCs em `service/gerador-nomes`, como um processo Go com a operação gRPC `GeradorNPC/Gerar`. Cada pedido recebe o catálogo completo e cria seus próprios objetos em memória. O domínio Go contém `BancoNomes`, `PrimeiroNome`, `Sobrenome`, `Ocupacao`, `NPC`, `GeradorNPC` e a interface `Sorteador`.

O serviço escolhe uma opção de cada lista obrigatória e um sobrenome quando houver opções. A geração preserva as listas recebidas e não armazena os resultados. Pedidos independentes não compartilham um catálogo mutável.

Manter a persistência na API Java. O Go não acessa as tabelas de mestres, escudos ou conteúdos. Quando a geração usa um banco de nomes salvo no escudo, a API lê os nomes e sobrenomes, encerra a consulta ao repositório e envia esses dados com as ocupações informadas no pedido.

Usar o contrato compartilhado `protos/shieldman/nomes/v1/gerador_npc.proto`, com pacote versionado `shieldman.nomes.v1`. As mensagens e o código gRPC são gerados para as duas linguagens. A geração Go usa `protoc` e seus plugins no Dockerfile; o build Java usa a extensão Quarkus gRPC.

Na API, declarar a interface `domain.service.GeradorNPC` com tipos do domínio. O caso de uso `application.GerarNPC` recebe essa interface, e `infra.grpc.GeradorNPCGrpcAdapter` implementa a comunicação. O domínio e os casos de uso Java continuam sem dependências de gRPC.

No Go, separar o domínio, o caso de uso e o adaptador gRPC. O adaptador converte mensagens e erros; o caso de uso verifica o `context.Context` durante a preparação do catálogo. O servidor registra health check e reflection e trata o encerramento do processo.

Aplicar um prazo configurável no cliente Java, com padrão de três segundos. A API responde `400` para entrada recusada, `503` para indisponibilidade, `504` para prazo esgotado e `502` para falha ou resposta inconsistente. A geração falha de forma explícita, enquanto os cadastros e o health check da API continuam disponíveis.

O sorteio simples de nome já existente em `BancoNomes.gerarNome()` permanece no domínio Java e na rota de resultado do infograma. As rotas de geração de NPC com ocupação usam o novo fluxo Java → Go.

## Alternativas consideradas

- Manter toda a geração em Java: reduziria a infraestrutura e eliminaria a chamada de rede. Para o tamanho atual do algoritmo, é uma alternativa tecnicamente suficiente. A geração teria o mesmo ciclo de publicação da API e não demonstraria a integração entre os serviços prevista nesta entrega.
- Criar um serviço Go de CRUD compartilhando o PostgreSQL da API: manteria os serviços acoplados às mesmas tabelas e às mesmas migrações. O catálogo completo por chamada preserva a separação dos dados persistidos.
- Usar HTTP/JSON entre Java e Go: seria simples de experimentar com ferramentas HTTP. O contrato Protobuf com código gerado nas duas pontas atende à integração gRPC adotada no projeto.
- Duplicar a geração como alternativa automática em Java: acrescentaria duas implementações do mesmo fluxo e poderia esconder a indisponibilidade do serviço. O fluxo de NPC informa a falha ao cliente.

## Consequências

A responsabilidade de geração pode ser testada e publicada separadamente. O domínio Go usa a biblioteca padrão e aceita um sorteador substituível, permitindo testes determinísticos. A API pode testar seus casos de uso com uma implementação falsa de `GeradorNPC`, sem banco ou rede.

O catálogo é transferido em cada chamada. Isso evita uma consulta do Go ao banco da API, mas acrescenta serialização, tráfego e latência. O processo separado também exige configuração de endereço, porta, health checks, prazo e tratamento de falhas. Para uma geração tão pequena, esse custo pode superar o trabalho do sorteio; a separação é uma escolha do escopo acadêmico e da organização do projeto.

Alterações nas mensagens exigem preservar os números e tipos dos campos existentes e regenerar o código afetado. Os testes verificam o domínio, os casos de uso, o adaptador gRPC e a chamada da API. O CI verifica o contrato e as suítes dos dois serviços.

Localmente, Docker Compose inicia API, Go e PostgreSQL. Na implantação atual, a API está no Render e usa PostgreSQL no Neon; o Go continua sendo demonstrado localmente. Por isso, a geração de NPCs na URL pública retorna indisponibilidade, com os cadastros permanecendo funcionais. A [ADR da implantação](0002-implantacao-neon-render.md) registra essa decisão.

## Arquivos relacionados

- [Contrato gRPC](../../protos/shieldman/nomes/v1/gerador_npc.proto)
- [Domínio e execução do serviço Go](../../service/gerador-nomes/README.md)
- [Caso de uso Go](../../service/gerador-nomes/internal/application/gerar_npc.go)
- [Porta Java de geração](../../src/main/java/com/equipe/shieldman/domain/service/GeradorNPC.java)
- [Adaptador gRPC Java](../../src/main/java/com/equipe/shieldman/infra/grpc/GeradorNPCGrpcAdapter.java)
- [Integração pela API](../integracao-go.md)
- [Evidência de execução conjunta](../evidencias/compose.md)
