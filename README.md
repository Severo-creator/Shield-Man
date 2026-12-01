# VIDEO
S0: https://youtu.be/pYMCCR2AIIo

S1: https://youtu.be/T63QQwjR2Ro

S2: https://youtu.be/YrwFLBi1j18

# ShieldMan

O ShieldMan é uma API para ajudar mestres de RPG a organizar os escudos de suas campanhas. Cada escudo reúne uma biblioteca de informações no NavInfo e um painel de blocos com posição e tamanho próprios. Os conteúdos incluem documentos, tabelas de consulta, tabelas de sorteio e bancos de nomes.

A API principal usa Java 21 com Quarkus e PostgreSQL. Um microserviço Go gera NPCs a partir de listas de primeiros nomes, sobrenomes e ocupações, chamado pela API por gRPC. A demonstração das operações fica disponível pela Swagger UI; a conexão do protótipo visual ao backend é uma etapa posterior.

## Arquitetura dos serviços

O diagrama representa a execução local, com os três serviços no Docker Compose:

```mermaid
flowchart LR
    C["Swagger / cliente HTTP"] -->|"HTTP / JSON"| A["API Java (Quarkus)"]
    A -->|"SQL / JDBC"| B["PostgreSQL"]
    A -->|"gRPC / Protobuf"| G["Gerador de NPCs (Go)"]
```

Na publicação atual, a API está no Render e o PostgreSQL está no Neon. O serviço Go é demonstrado localmente. As decisões estão registradas na [ADR 0001, geração de NPCs em Go](docs/decisoes/0001-geracao-npcs-go.md) e na [ADR 0002, implantação](docs/decisoes/0002-implantacao-neon-render.md). O [registro de uso de IA](docs/uso-de-ia.md) descreve as atividades assistidas e os pontos de revisão do grupo.

## Modelo do projeto

O modelo representa as três áreas das telas descritas nos PDFs.

| Área da tela | Classe e responsabilidade |
| --- | --- |
| Barra esquerda: lista de escudos | `Mestre` possui os escudos e permite criar, consultar e remover cada um. |
| Escudo selecionado | `Escudo` guarda nome, identificação do mestre, painel e NavInfo. |
| Centro: painel | `Painel` organiza os contêineres do escudo. |
| Bloco dentro do painel | `Container` possui conteúdo, posição X/Y, largura e altura. |
| Informação do bloco | `Infograma` é a classe abstrata para os tipos de conteúdo. |
| Anotações e regras | `Documento` herda de `Infograma` e permite editar texto. |
| Tabelas de consulta | `Tabela` organiza linhas, colunas e células (`ValorCampo`). |
| Tabelas de sorteio | `TabelaRolavel` herda de `Tabela` e associa uma faixa (`ValorChance`) a cada linha. |
| Nomes aleatórios | `BancoNomes` combina nomes e sobrenomes cadastrados. |
| Barra direita: NavInfo | `NavInfo` mantém, lista e busca os infogramas disponíveis no escudo. |

## Relações e escolhas iniciais

```text
Mestre -> vários Escudos
Escudo -> um Painel + um NavInfo
Painel -> vários Containers
Container -> um Infograma
Documento é um Infograma
NavInfo -> vários Infogramas
Painel cria Container informando o NavInfo e o identificador do Infograma
Container consulta o NavInfo para obter seu Infograma
Tabela é um Infograma; TabelaRolavel é uma Tabela
BancoNomes é um Infograma
```

O contêiner guarda a organização visual; o infograma guarda a informação. Primeiro o conteúdo é adicionado ao NavInfo do escudo. Depois, o painel passa seu NavInfo e o UUID escolhido ao construtor do contêiner. O próprio contêiner consulta esse NavInfo e rejeita identificadores não cadastrados nele. O painel só inclui o novo contêiner depois que a criação é bem-sucedida. Infogramas ainda não exibidos também podem ficar no NavInfo. Remover um contêiner retira apenas sua exibição do painel e preserva o infograma no NavInfo, permitindo exibi-lo novamente. Edições no infograma aparecem nos dois lugares porque ambos usam o mesmo objeto.

Os escudos são criados pelo mestre e os contêineres pelo painel. As listas retornadas não podem ser alteradas diretamente; use os métodos de inclusão e remoção. Os identificadores são UUIDs. Posições usam coordenadas não negativas, e tamanhos devem ser positivos e finitos.

Este início considera um painel por escudo e um infograma por contêiner, sem repetir o mesmo infograma no painel. `ListContainer`, `InfoContainer`, fichas e iniciativa ficam para etapas posteriores. O texto está diretamente em `Documento`; ainda não há necessidade de uma classe `Texto` separada.

## Tabelas e sorteios

Crie as colunas com `adicionarColuna(titulo)` e as linhas com `adicionarLinha(List<String>)`, fornecendo um valor para cada coluna. Cada célula é um único objeto compartilhado por sua linha e coluna. Use `editarCampo(linhaId, colunaId, texto)` para atualizar o valor; acrescentar uma coluna a uma tabela com linhas cria células vazias para elas. As ordens de linhas e colunas começam em zero e seguem a inserção. A geração de texto usa ` | ` entre as células e uma linha de texto por linha da tabela.

Na `TabelaRolavel`, use `definirChance(linhaId, minimo, maximo)` para cadastrar ou alterar uma faixa inclusiva. Exemplo: Goblins de 1 a 3 e Lobos de 4 a 6. Uma rolagem sorteia uniformemente um inteiro de 1 até o maior limite; faixas maiores têm maior probabilidade. Antes de rolar, todas as linhas precisam ter uma faixa e as faixas precisam cobrir esse intervalo sem lacunas nem sobreposições. `resolverResultado(numero)` permite consultar um resultado conhecido; `rolarResultado()` sorteia e retorna o texto atual da linha correspondente.

O `BancoNomes` exige pelo menos um nome e aceita sobrenomes opcionais. Use `adicionarNome`, `adicionarSobrenome` e `gerarNome`. A geração ocorre localmente, sem integração com outro serviço. As operações aleatórias também aceitam um `RandomGenerator` para permitir testes reproduzíveis.

## Exemplo de uso

```java
Mestre mestre = new Mestre("Guilherme");
Escudo escudo = mestre.criarEscudo("Minha campanha");
Documento notas = new Documento("Resumo", "O grupo chegou à taverna.");
escudo.getNavInfo().adicionarInfograma(notas);
Container bloco = escudo.getPainel().adicionarContainer(notas.getId(), 20, 40);

bloco.moverPara(80, 120);
notas.editarTexto("O grupo encontrou uma pista na taverna.");

// Esquerda: mestre.getEscudos()
// Centro: escudo.getPainel().getContainers()
// Direita: escudo.getNavInfo().listarInfogramas()
```

O exemplo completo está em `src/main/java/com/equipe/shieldman/ExemploShieldMan.java`.

A API valida os pedidos com Bean Validation e padroniza os erros como problem details. Veja [as regras de entrada, os exemplos de erro e os testes](docs/validacao.md).

## Documentação interativa da API (T8)

Com Docker Desktop iniciado, execute `docker compose up -d --build --wait` (ou `mise run up`). O Compose inicia PostgreSQL, Go e a API Java. Abra a [Swagger UI](http://localhost:8080/q/swagger-ui/) para consultar e executar as 25 operações de cadastros, informações, painel e geração de NPCs pelo navegador.

A especificação está disponível em [OpenAPI YAML](http://localhost:8080/q/openapi) e [OpenAPI JSON](http://localhost:8080/q/openapi?format=json). Ela é gerada pelo `quarkus-smallrye-openapi` a partir das rotas, dos tipos Java, das validações e das anotações de documentação. Inclui UUIDs, limites da paginação, filtros, corpos de entrada, respostas e erros em `application/problem+json`.

A Swagger UI também fica disponível na aplicação empacotada. O build exporta cópias em `target/openapi/openapi.yaml` e `target/openapi/openapi.json`; esses arquivos são gerados e não precisam ser editados. Veja [como experimentar as operações e verificar a documentação](docs/openapi.md).

## Executar

Com Java 21 e Maven configurados no terminal e Docker Desktop aberto para os testes de integração:

```sh
mvn test
mvn package
java -cp target/classes com.equipe.shieldman.ExemploShieldMan
```

Use `mise run test-unit` para domínio e casos de uso sem banco, `mise run test-architecture` para ArchUnit e `mise run test-integration` para PostgreSQL temporário. `mise run test` executa a suíte completa e exige Docker Desktop aberto; o Dev Services inicia o banco de teste automaticamente. Veja [o roteiro de testes, incluindo a falha proposital de arquitetura](docs/testes.md).

## Ambiente local com Docker Compose (Sprint 2, T8)

`docker compose up -d --build --wait` constrói as imagens e inicia `api`, `nomes` e `db`, aguardando os health checks. O Flyway prepara automaticamente o PostgreSQL local. `docker compose ps` mostra os três serviços, e `docker compose logs -f api` acompanha a API. O computador precisa apenas do Docker para essa execução; Java, Maven e Go são usados dentro das imagens.

As portas padrão são 8080 para a API, 50051 para Go e 5433 para PostgreSQL. `API_PORT`, `NOMES_GRPC_PORT` e `DB_PORT` permitem alterá-las. Encerre a instância da API na IDE antes de usar a mesma porta no Compose. Depois de migrar o Neon, remova as variáveis `DB_URL`, `DB_USER` e `DB_PASSWORD` daquele terminal antes de iniciar o ambiente local. As credenciais locais podem ser definidas no `.env`, ignorado pelo Git.

Veja [o passo a passo do Compose](docs/compose.md) e [a verificação dos três serviços](docs/evidencias/compose.md).

## Integração contínua (T9)

O [workflow CI](.github/workflows/ci.yml) executa automaticamente, em cada push e Pull Request, os três checks obrigatórios: `buf lint`, `go test ./...` e a suíte Java com PostgreSQL. O job Java inicia a API e o serviço Go para incluir também os testes HTTP, gRPC e de migrações, sem ignorar essas suítes. A publicação opcional de imagens no GHCR não foi incluída.

Depois de enviar as alterações ao GitHub, abra a aba **Actions**, selecione **CI** e confira os três jobs verdes. Veja [o funcionamento, a configuração e os comandos locais](docs/ci.md).

Execução confirmada: [CI aprovado no push da branch main](https://github.com/Severo-creator/Shield-Man/actions/runs/46532067459), commit `d99f4ad`.

## Implantação com Neon e Render (T10)

O projeto inclui uma imagem Docker da API, health checks e a configuração `render.yaml`. O [roteiro da implantação](docs/implantacao.md) explica como criar o PostgreSQL no Neon, aplicar as migrações com `mise run migrar`, configurar as variáveis secretas e publicar a API no Render. A [decisão de arquitetura](docs/decisoes/0002-implantacao-neon-render.md) registra as escolhas e os limites.

As duas migrações foram aplicadas com sucesso no banco Neon, conforme o [registro da execução](docs/evidencias/migracao-neon.md). A API está publicada no Render:

- [API pública — mestres](https://shieldman-api.onrender.com/mestres)
- [Swagger UI](https://shieldman-api.onrender.com/q/swagger-ui/)
- [OpenAPI JSON](https://shieldman-api.onrender.com/q/openapi?format=json)
- [Health check](https://shieldman-api.onrender.com/q/health/ready)

A verificação pública confirmou a API e o banco saudáveis, o acesso aos cadastros e a continuidade das operações após a geração sem Go retornar `503`. Consulte [as evidências da publicação](docs/evidencias/render.md). O serviço Go continua sendo demonstrado no ambiente local.

## Próxima etapa

O exemplo de console usa objetos em memória. A aplicação inclui repositórios PostgreSQL e rotas para criar, consultar, listar, renomear e excluir mestres e escudos. Veja [as rotas e os exemplos no PowerShell](docs/api.md). Ainda não há telas ou autenticação. O vínculo entre mestre e escudo representa a propriedade no modelo, mas não substitui autorização na API.

O projeto inclui configuração Quarkus e migrações para mestre, escudo e conteúdos. A V2 prepara tabelas para NavInfo, painel, contêineres, documentos, tabelas de consulta e sorteio, nomes e sobrenomes. Consulte [o esquema e os testes das migrações](docs/esquema-banco.md). As classes de domínio continuam sem dependências de framework.

As entidades JPA estão conectadas ao domínio e aos casos de uso dos conteúdos. Use `GET /escudos/{escudoId}/conteudo` para consultar o escudo com biblioteca e painel, ou as rotas de infogramas e contêineres para editar cada parte. Veja [os exemplos de documentos, tabelas, nomes e layout](docs/conteudos.md), seguindo o fluxo do protótipo HTML enviado. O HTML continua usando armazenamento local; sua conexão ao backend é uma etapa posterior.

## Repositórios e caso de uso de consulta

As interfaces ficam em `domain/repository`, junto ao domínio. Os objetos e regras ficam em `domain/model`, e os casos de uso em `application`. As implementações PostgreSQL ficam em `infra/persistence` e são os beans CDI usados na aplicação. As implementações em mapas ficam em `infra/memory`, sem anotações CDI: os testes as instanciam diretamente. Os repositórios de mestre e escudo cuidam dos cadastros; `ConteudoRepository` cuida da biblioteca e do painel. Veja [a organização das camadas e como conferir os imports](docs/arquitetura.md).

Para testar sem banco, compartilhe um `BancoEmMemoria` entre os dois repositórios:

```java
BancoEmMemoria banco = new BancoEmMemoria();
MestreRepository mestres = new MestreEmMemoriaRepository(banco);
EscudoRepository escudos = new EscudoEmMemoriaRepository(banco);

Mestre mestre = new Mestre("Guilherme");
mestres.salvar(mestre);
Escudo escudo = mestre.criarEscudo("Minha campanha");
escudos.salvar(escudo);

ConsultarEscudo consultar = new ConsultarEscudo(escudos);
Escudo recuperado = consultar.executar(escudo.getId()).orElseThrow();
```

O exemplo completo com imports está em `src/test/java/com/equipe/shieldman/application/ConsultarEscudoTest.java`. Os repositórios retornam novos objetos para preservar os dados armazenados: renomear um objeto recuperado só altera o cadastro salvo depois de chamar `salvar` novamente. O banco em memória é exclusivo de cada teste e perde os dados ao encerrar o processo.

`ConsultarEscudo`, `GerenciarEscudos` e `GerenciarMestres` conhecem apenas as interfaces de repositório. A configuração `infra/config/CasosDeUsoConfig` monta esses casos de uso na aplicação. As rotas chamam os casos de uso e retornam os dados dos cadastros. Nenhuma rota ou caso de uso conhece as entidades JPA ou a implementação PostgreSQL.

Com a aplicação iniciada, consulte `http://localhost:8080/mestres` ou `http://localhost:8080/escudos`. Cadastre um mestre e um escudo com POST para obter UUIDs reais. Os testes unitários usam repositórios em memória. `ApiPostgresTest` verifica HTTP e PostgreSQL quando habilitado explicitamente; `scripts/testar-persistencia.ps1` verifica a recuperação dos dados após reiniciar a aplicação. Consulte [a documentação da API](docs/api.md) para executar cada verificação.


Pré-requisitos: Docker Desktop instalado e iniciado; mise é opcional.
Inicialização: docker compose up -d --build --wait ou mise run up.
Verificação: docker compose ps e docker compose logs -f api.
Encerramento: docker compose down, preservando o volume.
Configuração: usuário shieldman, banco shieldman e senha padrão de desenvolvimento; substituição opcional por variáveis ou .env.

O PostgreSQL do projeto usa a porta **5433 no computador** e 5432 dentro do Docker. A API executada pelo Maven conecta por padrão a `jdbc:postgresql://127.0.0.1:5433/shieldman`. Isso evita conflitos com outro PostgreSQL instalado no Windows ou no WSL. `DB_PORT` pode alterar a porta externa; `DB_URL` pode substituir a URL completa. Se houver uma `DB_URL` antiga no terminal ou na configuração da IDE, atualize-a para a porta correta. A troca da porta preserva o volume `shieldman-db`.

## Domínio Go para geração de NPCs

O módulo `service/gerador-nomes` expõe um servidor gRPC em `127.0.0.1:50051`, com `BancoNomes`, `PrimeiroNome`, `Sobrenome`, `Ocupacao`, `NPC` e `GeradorNPC`. Execute `docker compose up -d --build nomes` para iniciar e `docker compose run --rm testar-nomes` para realizar uma chamada real. Consulte [os modelos, regras, exemplos e comandos de teste](service/gerador-nomes/README.md). O [contrato gRPC compartilhado](protos/README.md) define a operação `Gerar` com as três listas de entrada e os dados do NPC na resposta. A API Java chama esse serviço em `POST /npcs/gerar` e `POST /escudos/{escudoId}/infogramas/{id}/npc`; veja [os exemplos e a configuração da integração](docs/integracao-go.md).

## Licença

Os termos de uso do código e dos conteúdos originais estão em [LICENSE](LICENSE). Eles permitem consulta, cópia local e execução exclusivamente para estudo, avaliação e pesquisa acadêmica. Outros usos estão sujeitos às condições e autorizações definidas nesse arquivo. Componentes de terceiros mantêm suas próprias licenças.
