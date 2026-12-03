# Inicializacao automatica do PostgreSQL — 03/12/2026

Pedido de Guilherme: o banco deve funcionar ao abrir o programa, inclusive
com PostgreSQL instalado no projeto, se necessario. Decisao D-11.

## Causa e correcao

O inicializador carregava a credencial DPAPI, mas nao iniciava o processo do
PostgreSQL. O cluster existente estava parado. A abertura por `iniciar.cmd`
agora executa `scripts/iniciar-banco-aplicacao.ps1` antes de JavaFX, aguarda
disponibilidade e verifica autenticacao, estrutura e registros internos.

Nesta maquina, a configuracao local recebeu `PostgresBin` e `PostgresData`
apontando para os binarios e o cluster existentes, com `CriarBanco=false`.
A configuracao anterior foi preservada em arquivo local protegido. Nao houve
migracao, restauracao ou recriacao da base da aplicacao. A verificacao final
`iniciar.ps1 -VerificarBanco` retornou sucesso; o PostgreSQL permanece ativo.

Em computador sem configuracao, o inicializador prepara uma instancia propria
na porta 55432 e em `.tools/pg-app-data`, com senha aleatoria protegida por DPAPI.
Os binarios oficiais EDB PostgreSQL 17.12-2 sao instalados localmente, sem
servico Windows, e conferidos com o SHA-256 publicado pelo fornecedor:
`520c8c6f19abb3b31fa83ec5e486e2f769eedd7593d94e60a7cda8a5bfb4df91`.
[Checksum oficial](https://get.enterprisedb.com/postgresql/postgresql-17.12-2-windows-x64-binaries.zip.sha256).
O arquivo temporario de senha do initdb nasce com ACL exclusiva do usuario e
e removido ao final. Os arquivos locais ficam fora do Git e do pacote.

O inicio utiliza [pg_ctl com espera](https://www.postgresql.org/docs/17/app-pg-ctl.html)
em processo oculto e sem pipeline herdado pelo servidor, para a abertura nao
ficar bloqueada pelos processos persistentes do PostgreSQL no Windows.

## Evidencias desta alteracao

| Verificacao | Resultado |
|---|---|
| Maven: InicializacaoTest, DatabaseConnectionTest, DatabaseCheckTest, TelaLoaderTest | 23 aprovados, zero falhas/erros/ignorados; BUILD SUCCESS |
| Instalacao/reabertura em cluster descartavel | Oito verificacoes aprovadas, descritas em resultado-bootstrap.json |
| Banco existente, verificacao somente de leitura pelo inicializador | PostgreSQL pronto; banco da aplicacao verificado |

Os oito checks exercitam instalacao do ZIP e SHA-256, primeira preparacao,
reutilizacao sem reinicio, falta de registro interno, reinicio automatico com
persistencia, senha incorreta, ambiente parcial e porta ocupada. O teste usa
diretorio UUID e porta livre, com dados sinteticos somente nesse cluster
descartavel; nao usa a base real da aplicacao como fixture. Ao final para
somente o cluster criado pelo teste, preservando logs/dados locais para inspecao.

Os testes Java de banco usam `dante_squash_test` na porta 5432 e esquemas
isolados. Os 23 casos sao uma selecao da suite existente, nao se somam aos
205 resultados historicos. Nao houve reexecucao integral de JUnit/BDD.

- `maven.log`: saida da execucao selecionada, incluindo avisos da JVM/JavaFX.
- `bootstrap.log` e `resultado-bootstrap.json`: prova da instalacao e reabertura.
- `banco-existente.log`: verificacao final sem interface e sem escrita de dados.

Para reproduzir o fluxo com binarios existentes:

```powershell
./scripts/verificar-inicio-banco.ps1 -PostgresBin 'C:/caminho/PostgreSQL/bin'
```

Para incluir extracao e verificacao do arquivo oficial ja baixado:

```powershell
./scripts/verificar-inicio-banco.ps1 -PostgresBin 'C:/caminho/PostgreSQL/bin' -ArquivoPostgres 'C:/caminho/postgresql-17.12.zip'
```

## Limites

A extracao do ZIP oficial existente foi exercitada; o download completo de
aproximadamente 370 MB nao foi repetido nesta validacao. O checksum remoto
foi consultado e conferiu com o arquivo local. Internet e necessaria apenas
se os binarios/arquivo ainda nao estiverem presentes. JDK e Maven continuam
necessarios. Credenciais DPAPI nao sao portaveis entre usuarios/computadores.

Configuracoes externas nao sao substituidas por um banco vazio; o servidor
externo deve estar ativo. Para iniciar uma instancia local ja configurada,
informar seus caminhos de binarios/dados no arquivo DPAPI. Abertura direta
por Maven/IDE nao executa o preparador Windows. Uma janela ja aberta com
conexao bloqueada precisa ser fechada e reaberta por `iniciar.cmd`.

Os defeitos EF-01 a EF-03 permanecem adiados e o parecer independente continua
reprovado. Esta verificacao nao altera esse resultado. ZIP, PDF e video
existentes antecedem a correcao de inicializacao e nao foram regenerados.
