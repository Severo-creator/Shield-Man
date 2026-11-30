# Esquema do banco

A V1 cria os cadastros de mestre e escudo. A V2 acrescenta o esquema dos conteúdos sem alterar a V1 nem remover cadastros existentes. Fichas e iniciativa não estão incluídas.

| Classe ou coleção Java | Tabela |
| --- | --- |
| Mestre | `mestre` (V1) |
| Escudo | `escudo` (V1) |
| NavInfo | `navinfo`, identificado pelo UUID do escudo |
| Painel | `painel`, com no máximo um painel por escudo |
| Infograma | `infograma`, com título, tipo, escudo e ordem |
| Container | `container`, com conteúdo, painel, posição, dimensões e ordem |
| Documento | `documento`, com texto |
| Tabela | `tabela` |
| TabelaRolavel | `tabela_rolavel`, que complementa `tabela` |
| Linha e Coluna | `linha` e `coluna`, com ordem dentro da tabela |
| ValorCampo | `valor_campo`, identificado pela combinação de linha e coluna |
| ValorChance | `valor_chance`, com faixa inclusiva e referência à linha |
| BancoNomes | `banco_nomes` |
| Listas de nomes e sobrenomes | `nome_banco` e `sobrenome_banco`, preservando ordem e repetições |

`Validacao`, repositórios, casos de uso, rotas e mapeadores não são dados do domínio e não recebem tabelas.

## Relacionamentos e restrições

- Os infogramas pertencem ao NavInfo de um escudo, mesmo que ainda não sejam exibidos.
- Um contêiner só pode referenciar um painel e um infograma do mesmo escudo. O mesmo infograma não se repete no painel.
- Remover um contêiner preserva o infograma. Remover um infograma remove sua exibição e seus dados específicos; remover um escudo remove seus conteúdos e painel por cascata. A exclusão do mestre ainda exige remover seus escudos, conforme a V1.
- Os tipos de conteúdo são `DOCUMENTO`, `TABELA`, `TABELA_ROLAVEL` e `BANCO_NOMES`. Os relacionamentos dos subtipos verificam esses tipos.
- Uma célula pertence a uma linha e uma coluna da mesma tabela; o par não pode se repetir.
- Uma chance só pode usar uma linha da própria tabela rolável, com limites positivos e mínimo menor ou igual ao máximo.
- Posições são não negativas; tamanhos são positivos. Valores infinitos e NaN são rejeitados.
- Há índices e restrições de unicidade para as consultas por escudo, painel, tabela e ordem.

Algumas regras envolvem conjuntos de registros e continuam sob responsabilidade do domínio e dos futuros repositórios: preencher todas as células, criar os registros de subtipo junto ao infograma e configurar todas as faixas sem lacunas nem sobreposições antes de sortear. As escritas desses conjuntos devem ser transacionais.

A V2 cria NavInfo e painel vazios para escudos existentes. Para esse preenchimento inicial, o painel recebe o mesmo UUID do escudo em sua própria tabela. O repositório de escudos cria esses registros para novos cadastros; o repositório de conteúdos também prepara escudos antigos sem painel/NavInfo ao gravar conteúdo. A migração não adiciona gatilhos de criação automática.

## Aplicação e testes

Ao iniciar a aplicação, o Flyway aplica V1 e V2 em um banco novo, ou apenas V2 quando V1 já está aplicada. Migrações aplicadas não devem ser editadas; alterações posteriores usam V3, V4 etc.

```powershell
docker compose up -d
docker compose logs -f api
```

Os testes de migração são habilitados explicitamente e usam um schema temporário exclusivo por teste, removido ao terminar. Não alteram o schema `public` nem os cadastros da aplicação. Configure `DB_URL`, `DB_USER` e `DB_PASSWORD` no terminal com a conexão do banco local e execute:

```powershell
docker compose up -d db
$env:SHIELDMAN_TEST_MIGRATIONS = 'true'
mise exec -- mvn '-Dtest=MigracoesPostgresTest' test
Remove-Item Env:SHIELDMAN_TEST_MIGRATIONS -ErrorAction SilentlyContinue
```

O teste acima utiliza as variáveis de conexão do terminal. Essa suíte externa continua opcional. A integração automática com `@QuarkusTest` está em `PersistenciaQuarkusTest`: execute `mise run test-integration` para criar um PostgreSQL temporário via Dev Services e aplicar as migrações, ou `mise run test` para a suíte completa. Veja [o roteiro de testes](testes.md).

## Entidades JPA dos conteúdos

As 16 tabelas do esquema têm entidades em `src/main/java/com/equipe/shieldman/infra/persistence`: `MestreJpa`, `EscudoJpa`, `NavInfoJpa`, `PainelJpa`, `InfogramaJpa`, `ContainerJpa`, `DocumentoJpa`, `TabelaJpa`, `TabelaRolavelJpa`, `LinhaJpa`, `ColunaJpa`, `ValorCampoJpa`, `ValorChanceJpa`, `BancoNomesJpa`, `NomeBancoJpa` e `SobrenomeBancoJpa`.

`ValorCampoId` representa a chave composta de linha e coluna. `OrdemBancoId` identifica uma posição na lista de nomes ou sobrenomes, permitindo repetir um nome em posições distintas. Ambas implementam `equals` e `hashCode`. `TipoInfogramaJpa` guarda os quatro valores de tipo definidos na V2.

Os mapeamentos de conteúdo escrevem as chaves estrangeiras pelos campos UUID. As associações são usadas para navegação e não escrevem as mesmas colunas novamente. Por exemplo, ao persistir um `ContainerJpa`, preencha `painelId`, `escudoId` e `infogramaId`; atribuir apenas `container.infograma` não grava o vínculo. As FKs compostas continuam garantindo que os registros pertençam ao mesmo escudo ou tabela.

Os subtipos são registros complementares: um documento exige `InfogramaJpa` com tipo `DOCUMENTO` e `DocumentoJpa` com o mesmo UUID; uma tabela rolável exige registros em `infograma`, `tabela` e `tabela_rolavel`, com tipo `TABELA_ROLAVEL`. Esses conjuntos devem ser gravados em uma transação. A herança permanece no domínio; as classes JPA refletem as tabelas existentes.

Não foi necessária uma V3: todas as tabelas e restrições desses mapeamentos já fazem parte da V2. V1 e V2 permanecem inalteradas, preservando os checksums do Flyway em bancos existentes.

`MapeamentosJpaTest` verifica os relacionamentos sem banco. `MigracoesPostgresTest` também valida as entidades contra o esquema criado pelo Flyway e grava e consulta os quatro tipos de infograma, painel, contêiner, linhas, colunas, células, chances, nomes e sobrenomes. Confere ainda que remover um contêiner preserva seu conteúdo e que remover o escudo limpa os conteúdos em cascata. Execute-o com as variáveis `SHIELDMAN_TEST_MIGRATIONS=true`, `DB_URL`, `DB_USER` e `DB_PASSWORD` no terminal e `mise exec -- mvn '-Dtest=MigracoesPostgresTest' test`.

## Próxima etapa

`ConteudoMapper` reconstitui e grava os infogramas e blocos do escudo, preservando os UUIDs. `ConteudoPostgresRepository` implementa a porta `ConteudoRepository` com transações e bloqueio por escudo nas alterações; há também implementação em memória para testes. As rotas estão descritas em [informações do escudo e painel](conteudos.md). `GET /escudos/{escudoId}/conteudo` consulta o conjunto completo; a rota de cadastro continua resumida.
