# Informações do escudo e painel

O HTML enviado representa três áreas: lista de escudos à esquerda, biblioteca de informações à direita e blocos no centro. Na API, uma informação é um **Infograma**, sua biblioteca é o **NavInfo** e um bloco visual é um **Container** do **Painel**. O bloco referencia o infograma; ele não guarda uma cópia do texto ou da tabela.

## Consultar as classes pela API

Use os UUIDs reais devolvidos ao cadastrar mestre, escudo e informações. Abra a [Swagger UI](http://localhost:8080/q/swagger-ui/) e procure o grupo **Informações e painel**.

| Método | Rota | Uso |
| --- | --- | --- |
| GET | `/escudos/{escudoId}/conteudo` | Escudo com biblioteca e painel completos |
| GET | `/escudos/{escudoId}/navinfo` | Biblioteca com listagem paginada |
| GET | `/escudos/{escudoId}/infogramas` | Listar e filtrar informações |
| POST | `/escudos/{escudoId}/infogramas` | Criar informação na biblioteca |
| GET | `/escudos/{escudoId}/infogramas/{id}` | Consultar informação completa |
| PUT | `/escudos/{escudoId}/infogramas/{id}` | Substituir o conteúdo da informação |
| DELETE | `/escudos/{escudoId}/infogramas/{id}` | Excluir informação e seus blocos |
| GET | `/escudos/{escudoId}/infogramas/{id}/resultado` | Sortear tabela rolável ou gerar nome |
| POST | `/escudos/{escudoId}/infogramas/{id}/npc` | Usar os nomes cadastrados e ocupações do pedido para gerar NPC no Go |
| GET | `/escudos/{escudoId}/painel` | Consultar painel, layout e conteúdo dos blocos |
| POST | `/escudos/{escudoId}/painel/containers` | Colocar informação no painel |
| GET | `/escudos/{escudoId}/painel/containers/{id}` | Consultar bloco |
| PUT | `/escudos/{escudoId}/painel/containers/{id}` | Mover e redimensionar bloco |
| DELETE | `/escudos/{escudoId}/painel/containers/{id}` | Remover bloco preservando a informação |

As listagens de infogramas e NavInfo aceitam `titulo` (trecho literal, sem diferenciar maiúsculas), `tipo`, `pagina` (a partir de 0) e `tamanho` (padrão 20, máximo 100). A seleção da página acontece no SQL, e a ordem da biblioteca segue a criação. A consulta `/conteudo` devolve o conjunto completo para montar a tela.

`Documento`, `Tabela`, `TabelaRolavel` e `BancoNomes` são os tipos de infograma. `Linha`, `Coluna`, `ValorCampo` e `ValorChance` são consultados nos campos `linhas`, `colunas`, `linhas[].campos` e `chances` da tabela. `Validacao` é uma classe auxiliar, sem registro próprio nem rota.

## Criar informações

Em `POST /escudos/{escudoId}/infogramas`, envie somente os campos do tipo escolhido.

Documento (anotação, regra ou outro conteúdo de texto):

```json
{"tipo":"DOCUMENTO","titulo":"Resumo da sessão","texto":"O grupo chegou à taverna."}
```

Tabela de consulta:

```json
{"tipo":"TABELA","titulo":"Itens","colunas":["Item","Preço"],"linhas":[["Corda","2 PO"],["Tocha","1 PC"]]}
```

Tabela rolável, com faixas inclusivas. `linha` é o índice da linha, começando em zero:

```json
{"tipo":"TABELA_ROLAVEL","titulo":"Encontros","colunas":["Criatura"],"linhas":[["Goblin"],["Lobo"]],"chances":[{"linha":0,"minimo":1,"maximo":3},{"linha":1,"minimo":4,"maximo":6}]}
```

Banco de nomes:

```json
{"tipo":"BANCO_NOMES","titulo":"Nomes de NPCs","nomes":["Aria","Tor"],"sobrenomes":["Silva","Pedra"]}
```

O título aceita até 150 caracteres; texto, 30000. Tabelas aceitam até 10 colunas e 100 linhas, com uma célula por coluna. Bancos de nomes aceitam até 1000 nomes e 1000 sobrenomes, com 150 caracteres por item, preservando ordem e repetições. Ao sortear, uma tabela rolável exige faixas completas, sem lacunas nem sobreposição. Configuração incompleta retorna `409` no sorteio; entrada inválida retorna `400`.

PUT recebe o conteúdo completo no mesmo formato do POST. O UUID do infograma e os UUIDs dos blocos são preservados. Ao substituir uma tabela, suas linhas, colunas e células são substituídas e recebem novos identificadores; envie também todas as chances. O tipo do infograma não pode ser trocado (`409`).

## Colocar no centro

Copie o UUID retornado ao criar o infograma e envie para `POST /escudos/{escudoId}/painel/containers`:

```json
{"infogramaId":"UUID_REAL_DA_INFORMACAO","x":20,"y":40,"largura":310,"altura":220}
```

O contêiner consulta o NavInfo para obter a informação. A API rejeita uma informação de outro escudo (`404`) e uma segunda exibição da mesma informação neste painel (`409`). A resposta contém o conteúdo e os dados de layout. POST retorna `201` com `Location`.

Para mover e redimensionar, use PUT na rota do contêiner:

```json
{"x":80,"y":120,"largura":450,"altura":260}
```

Coordenadas precisam ser finitas e não negativas; dimensões, finitas e positivas. Os números devem ser enviados como números JSON, sem aspas.

Editar o infograma atualiza o conteúdo apresentado pelo contêiner na próxima consulta. Excluir o contêiner retorna `204` e preserva a informação no NavInfo. Excluir a informação remove também os blocos correspondentes.

## Persistência e escopo

Os conteúdos e o layout são gravados no PostgreSQL usando as tabelas da V2, sem alterar migrações já aplicadas. Um novo escudo recebe NavInfo e painel vazios. Escudos antigos sem esses registros são preparados ao gravar seu primeiro conteúdo. Os UUIDs de informações, painel e contêineres são reconstituídos do banco.

O repositório de conteúdos trabalha com o agregado do escudo: bloqueia o escudo durante uma alteração e sincroniza biblioteca e blocos na mesma transação. Isso evita edições parciais e perda de alterações concorrentes na API. A implementação atual regrava os conteúdos desse escudo em cada alteração; para bibliotecas grandes, um próximo aprimoramento é gravar somente os registros modificados.

O HTML foi usado como referência de comportamento e continua sendo um protótipo que salva no `localStorage`. Esta alteração entrega as rotas para uma futura conexão do front-end. O modelo atual tem um painel por escudo. Múltiplos lados, favoritos, arquivamento, duplicação, fichas e iniciativa do protótipo ainda exigem funcionalidades próprias.

## Testes

`GerenciarConteudosTest` usa os repositórios em memória. Com a aplicação atualizada em execução, teste HTTP, PostgreSQL e OpenAPI:

```powershell
$env:SHIELDMAN_TEST_API = 'true'
mvn '-Dtest=ConteudoPostgresHttpTest,ApiPostgresTest,OpenApiHttpTest' test
```

Os testes criam e removem somente os seus próprios cadastros. Conferem CRUD, isolamento entre escudos, edição compartilhada, remoção dos blocos, layout, tabelas, chances, nomes, paginação, validação e documentação.
