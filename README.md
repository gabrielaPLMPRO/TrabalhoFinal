# Dante Sauna & Squash

## 🎥 Vídeo do sistema

▶️ **[Clique aqui para assistir ao vídeo demonstrativo do sistema](https://youtu.be/5afXb8MJ__c)**

---

**Entrega 2 — escopo ampliado (02/12/2026, decisão D-09):** Clientes, Produtos,
Consumos, Pagamentos/Estorno, Valores, Sauna, Reservas, Mensalidades/Multas,
Relatórios e Administração (backup/restauração). Os módulos têm telas e operações reais.
Validação atual: [205 aprovações — 99 JUnit e 106 BDD](docs/validacao/2026-12-02-expansao/README.md),
zero falhas/erros e 126 casos adicionais/históricos fora do filtro.

Consulte os [materiais da entrega](docs/MATERIAIS_ENTREGA.md), a
[expansão e políticas](docs/auditorias/2026-12-02_EXPANSAO_FUNCIONAL.md) e as
[decisões de negócio](docs/DECISOES_ENTREGA_2.md). Bases anteriores precisam
das migrações 001, 002 e 003, executadas por `scripts/atualizar-banco.ps1`.
Faça backup antes de atualizar dados reais. O ZIP atual está em
`TrabalhoFinal.zip`, na raiz, junto do [relatório técnico](relatorio-tecnico.pdf).

Reconstrução do sistema legado em JavaFX/FXML, com serviços e
repositórios JDBC/PostgreSQL. Requer JDK 21 ou superior, Maven 3.9 e PostgreSQL.
O Maven local em `.tools/apache-maven-3.9.16` pode substituir `mvn` nos comandos.

## Compilar e executar

No Windows, abra `iniciar.cmd` com duplo clique. O inicializador prepara e
inicia o PostgreSQL local antes de abrir a aplicacao. Na primeira abertura
sem configuracao, instala os binarios portateis em `.tools` (download oficial
de aproximadamente 370 MB se ainda nao estiverem disponiveis), cria uma
instancia exclusiva em `.tools/pg-app-data`, na porta 55432, e prepara o esquema.
Nao requer instalar um servico Windows ou executar como administrador.
JDK 21+ e Maven 3.9+ continuam necessarios.

Os dados persistem entre aberturas; nao exclua `.tools`. A senha e gerada e
protegida pelo Windows em `.tools/banco-aplicacao.local.xml`, para o usuario e
computador atuais. Depois da primeira preparacao, o banco funciona sem download.
O servidor permanece ativo ao fechar a tela e e reutilizado na proxima abertura.

Para conferir o banco sem abrir a interface:

```powershell
./iniciar.ps1 -VerificarBanco
```

Para usar um PostgreSQL externo ou ja configurado, configure `JAVA_HOME` e
adicione Java e Maven ao PATH. Na raiz:

```powershell
mvn clean compile
$env:DANTE_DB_URL = 'jdbc:postgresql://localhost:5432/dante_squash'
$env:DANTE_DB_USER = 'seu_usuario'
$env:DANTE_DB_PASSWORD = 'sua_senha'
./iniciar.ps1
```

No Windows, o inicializador também aceita uma configuração local protegida
para permitir abrir `iniciar.cmd` com duplo clique. Para criá-la uma vez:

```powershell
New-Item -ItemType Directory -Force .tools | Out-Null
[pscustomobject]@{
    Url = 'jdbc:postgresql://localhost:5432/dante_squash'
    Credencial = Get-Credential -Message 'Credenciais do PostgreSQL da aplicação'
} | Export-Clixml .tools/banco-aplicacao.local.xml
```

Essa configuração é usada apenas quando nenhuma das três variáveis de conexão
está definida. A senha é protegida pelo Windows para o usuário e computador que
criaram o arquivo. `.tools` não é versionada nem incluída no ZIP; em outro
computador, configure novamente. Para iniciar automaticamente uma instancia
local existente, inclua `PostgresBin` (pasta dos executaveis) e `PostgresData`
(pasta que contem `PG_VERSION`) no objeto salvo acima, com `CriarBanco = $false`.
O inicializador preserva o banco configurado e nao o substitui por uma base vazia.
Instancias externas continuam sob administracao do servidor correspondente.
Uma configuracao parcial de ambiente e rejeitada; informe as tres variaveis juntas.

Na maquina de desenvolvimento, a configuracao local aponta para o cluster ja
existente em `.tools/pg-test-data`, porta 5432, que contem bases separadas de
aplicacao e testes. Ele tambem passa a ser iniciado automaticamente, sem mover
ou recriar dados. O nome historico da pasta nao altera essa separacao.

Sem configuração/conexão, tabelas/colunas obrigatórias ou registros internos
básicos, a tela inicial abre com aviso e os cadastros ficam bloqueados.
O esquema compartilhado está em `database/schema.sql`. Para criar a base da
aplicação, configure PGUSER/PGPASSWORD e execute:

```powershell
./scripts/preparar-banco-aplicacao.ps1 -PostgresBin 'C:/caminho/PostgreSQL/bin'
```

O comando cria `dante_squash` e recusa uma base existente. Os testes usam outra
base, descrita abaixo. Não use a base da aplicação para executar testes.

A verificacao de instalacao e reabertura do inicializador pode ser reproduzida
com `scripts/verificar-inicio-banco.ps1 -PostgresBin 'C:/caminho/PostgreSQL/bin'`.
Ela cria um cluster descartavel em pasta UUID e porta livre, verifica persistencia,
falhas de configuracao e conflito de porta, e para somente essa instancia ao terminar.
Nao utiliza dados da aplicacao ou da base regular de testes.

## Preparar PostgreSQL de testes no Windows

Use uma instalação local ou os [binários oficiais](https://www.enterprisedb.com/download-postgresql-binaries).
Para a opção portátil, extraia o ZIP em `.tools` e ajuste o caminho abaixo.
Os scripts não baixam nem instalam um serviço Windows. A porta 5432 deve estar
livre para a instância portátil; se já houver PostgreSQL nessa porta, use-o
diretamente e pule o comando `banco-local-testes.ps1`.

```powershell
$pgBinTeste = "$PWD/.tools/postgresql-17.12/pgsql/bin"
$env:DANTE_TEST_DB_URL = 'jdbc:postgresql://localhost:5432/dante_squash_test'
$env:DANTE_TEST_DB_USER = 'dante_test'
$env:DANTE_TEST_DB_PASSWORD = 'defina_uma_senha_local'
./scripts/banco-local-testes.ps1 -PostgresBin $pgBinTeste
$env:PGUSER = $env:DANTE_TEST_DB_USER
$env:PGPASSWORD = $env:DANTE_TEST_DB_PASSWORD
./scripts/preparar-banco-testes.ps1 -PostgresBin $pgBinTeste
```

Em um servidor existente, `PGUSER`/`PGPASSWORD` precisam permitir a criação do
banco e o usuário dos testes precisa de acesso às tabelas. A criação usa
`database/test-schema.sql`, derivado de `src/dao/bd/DaoEsquema.java`, com dez
tabelas e os registros internos básicos de cliente/produtos. Não há preços de
serviço inventados nem limpeza de bases existentes. O comando recusa um banco
já existente; não o exclua para repetir testes, pois os testes limpam seus
próprios registros.

## Executar testes e BDD

Os testes de backup/restauração também precisam dos executáveis oficiais do
PostgreSQL. Configure a pasta bin (o usuário do banco de testes precisa poder
criar bases descartáveis):

```powershell
$env:DANTE_POSTGRES_BIN = 'C:/caminho/PostgreSQL/bin'
```

Os cenários de expansão usam esquemas temporários dentro de `dante_squash_test`.
A restauração automatizada cria uma base nova com prefixo `dante_restore_bdd_`
e a remove ao final. A base de aplicação não é usada para testes.

Na mesma sessão PowerShell, com `JAVA_HOME` e as três variáveis de testes:

```powershell
./scripts/testar.ps1
./scripts/testar.ps1 -SomenteBdd
```

Equivalentes com Maven: `mvn clean test` e `mvn -Dtest=RunCucumberTest test`.
Sem PostgreSQL, somente os testes técnicos independentes podem ser executados:

```powershell
mvn '-Dtest=ClienteServiceTest,ProdutoServiceTest,ConsumoServiceTest,PagamentoServiceTest,DinheiroTest,DatabaseConnectionTest,InicializacaoTest,TelaLoaderTest,ArquiteturaTest' '-DexcludedGroups=postgresql' test
```

Surefire grava os resultados em `target/surefire-reports`. O BDD gera HTML,
JSON e XML em `target/bdd`. O runner seleciona explicitamente `@automatizado`:
106 casos do núcleo e dos módulos complementares. Os outros 126 casos
adicionais/históricos do catálogo ficam fora do filtro e não são considerados aprovados.
Todos os cenários selecionados usam PostgreSQL real. Há testes de arquitetura
com ArchUnit, cinco testes técnicos de JavaFX com substituto JDBC e dois testes
de fluxo pela interface com PostgreSQL real: núcleo e módulos complementares,
marcados `@Tag("postgresql")`. A suíte completa executou 205 testes (99 JUnit
e os mesmos 106 BDD), sem falhas ou erros. Isso não representa cobertura
integral de todos os ramos ou aprovação dos casos ignorados.

Os scripts e materiais de produção do vídeo de apresentação foram removidos
a pedido em 03/12/2026. O vídeo renomeado por Guilherme e as evidências
independentes de testes foram preservados; veja o
[registro da limpeza](docs/HISTORICO_PRODUCAO_VIDEO.md).

Para parar a instância portátil após o uso:

```powershell
./scripts/banco-local-testes.ps1 -Acao parar -PostgresBin $pgBinTeste
```

## Situação e documentação

Clientes, Produtos, Consumos, Pagamentos, Valores, Reservas, Sauna,
Mensalidades, Relatórios e Administração têm telas implementadas. Para iniciar
os serviços, configure primeiro os preços na tela Valores; depois registre
reservas/contas e use as respectivas operações. Não há mais avisos de módulo
pendente no menu.
Os consumos registrados não admitem edição manual nem exclusão quando pagos;
o valor armazenado é unitário e a tela mostra o total parcial calculado.
Recebimentos integrais/parciais, desconto e saldo são transacionais e integrados
à interface. Pagamentos confirmados são corrigidos por estorno, com motivo e
histórico preservados, começando pelos mais recentes na ordem de confirmação.
Recebimento mais desconto acima da dívida é rejeitado sem alterar dados.
Bases existentes precisam da migração de rastreabilidade; bases novas já a incluem:

```powershell
./scripts/atualizar-banco.ps1 -PostgresBin 'C:/caminho/PostgreSQL/bin' -Banco dante_squash
```

Pagamentos antigos sem trilha não recebem estorno automático. Consulte a decisão
D-06 em `docs/DECISOES_ENTREGA_2.md` e os materiais em `docs/MATERIAIS_ENTREGA.md`.
Métodos estáticos próprios de produção foram removidos e há verificação de
arquitetura; o lançamento JavaFX real sem `main` foi conferido.

Consulte o [índice da documentação](docs/README.md), as
[histórias BDD](docs/bdd/HISTORIAS_USUARIO_E_CENARIOS.md) e as
[correções justificadas](docs/CORRECOES_JUSTIFICATIVAS_ENTREGA_1.md).

[Documento técnico anterior](https://docs.google.com/document/d/1LpmYfscG7ebRPOJxTBYUTtTbXkhevp_1Ox1ck3pRreM/edit?usp=sharing).
