# Dante Sauna & Squash

**Correções da auditoria independente (02/12):** produtos internos protegidos,
criação e edição distintas e dinheiro em BigDecimal/numeric.
[Parecer, revisão do usuário e implementação](docs/auditorias/2026-12-02_REFATORACOES_AUDITORIA.md).
Validação atual: [145 aprovações, incluindo 60 BDD](docs/validacao/2026-12-02-refatoracao/README.md).
Bases anteriores precisam executar `scripts/atualizar-banco.ps1` para aplicar
também a migração 002; faça uma cópia de segurança antes de atualizar dados reais.

**Entrega 2 - fechamento do núcleo (02/12/2026):** Clientes, Produtos, Consumos
e Pagamentos, com recebimento e estorno. [Materiais finais](docs/entrega2/README.md)
e [conferência dos documentos e commits](docs/auditorias/2026-12-02_FECHAMENTO_NUCLEO.md).
O ZIP atualizado está em `output/entrega2/TrabalhoFinal-Entrega2.zip`;
o registro externo do teste desse pacote fica em
`output/entrega2/validacao-pacote-2026-12-02/`. A revisão dos integrantes e
a execução em outro computador físico permanecem necessárias.

Reconstrução parcial do sistema legado em JavaFX/FXML, com serviços e
repositórios JDBC/PostgreSQL. Requer JDK 21 ou superior, Maven 3.9 e PostgreSQL.
O Maven local em `.tools/apache-maven-3.9.16` pode substituir `mvn` nos comandos.

## Compilar e executar

Configure `JAVA_HOME` e adicione Java e Maven ao PATH. Na raiz:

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
computador, configure novamente. O PostgreSQL precisa estar em execução.

Sem configuração/conexão, tabelas/colunas obrigatórias ou registros internos
básicos, a tela inicial abre com aviso e os cadastros ficam bloqueados.
O esquema compartilhado está em `database/schema.sql`. Para criar a base da
aplicação, configure PGUSER/PGPASSWORD e execute:

```powershell
./scripts/preparar-banco-aplicacao.ps1 -PostgresBin 'C:/caminho/PostgreSQL/bin'
```

O comando cria `dante_squash` e recusa uma base existente. Os testes usam outra
base, descrita abaixo. Não use a base da aplicação para executar testes.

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

Na mesma sessão PowerShell, com `JAVA_HOME` e as três variáveis de testes:

```powershell
./scripts/testar.ps1
./scripts/testar.ps1 -SomenteBdd
```

Equivalentes com Maven: `mvn clean test` e `mvn -Dtest=RunCucumberTest test`.
Sem PostgreSQL, somente os testes técnicos independentes podem ser executados:

```powershell
mvn '-Dtest=*ServiceTest,DatabaseConnectionTest,InicializacaoTest,TelaLoaderTest,ArquiteturaTest' '-DexcludedGroups=postgresql' test
```

Surefire grava os resultados em `target/surefire-reports`. O BDD gera HTML,
JSON e XML em `target/bdd`. O runner seleciona explicitamente `@automatizado`:
60 casos de clientes, produtos, preservação de consumos, recebimento, estorno e regressões da auditoria. Os outros 172 casos
do catálogo permanecem sem automação e não são considerados aprovados.
Todos os cenários selecionados usam PostgreSQL real. Há testes de arquitetura
com ArchUnit, cinco testes técnicos de JavaFX com substituto JDBC e um teste
do fluxo de cadastro/consumo/recebimento/estorno pela interface com PostgreSQL real, marcado
`@Tag("postgresql")`. A cobertura é explícita e ainda não abrange todo o legado.

Para gravar a revisão desse fluxo no Windows, com FFmpeg instalado:

```powershell
./scripts/gravar-revisao.ps1 -Ffmpeg 'C:/caminho/ffmpeg.exe'
```

O [README da gravação](docs/validacao/2026-11-26-revisao-interface/README.md)
contém o MP4 preservado, justificativa, resultados e limites. A gravação é
opcional e não interfere na execução normal dos testes.

Para parar a instância portátil após o uso:

```powershell
./scripts/banco-local-testes.ps1 -Acao parar -PostgresBin $pgBinTeste
```

## Situação e documentação

Clientes, Produtos, Consumos e Pagamentos têm telas implementadas. Reservas,
Sauna, Mensalidades e Relatórios ainda apresentam avisos de pendência no menu.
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
D-06 em `docs/DECISOES_ENTREGA_2.md` e os materiais em `docs/entrega2/README.md`.
Métodos estáticos próprios de produção foram removidos e há verificação de
arquitetura; o lançamento JavaFX real sem `main` foi conferido.

Consulte o [índice da documentação](docs/README.md), as
[histórias BDD](docs/bdd/HISTORIAS_USUARIO_E_CENARIOS.md) e as
[correções justificadas](docs/CORRECOES_JUSTIFICATIVAS_ENTREGA_1.md).

[Documento técnico anterior](https://docs.google.com/document/d/1LpmYfscG7ebRPOJxTBYUTtTbXkhevp_1Ox1ck3pRreM/edit?usp=sharing).
