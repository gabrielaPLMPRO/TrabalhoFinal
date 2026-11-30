# Retomada: PostgreSQL e primeiros cenários BDD

Data: 26/11/2026. Referências: issues planejadas #3, #10 e #11;
correções CJ-02, CJ-03, CJ-04, CJ-09 e CJ-12.

## Alterações

- SQL de oito tabelas derivado de `src/dao/bd/DaoEsquema.java`, com as chaves
  compostas, FKs e produtos internos. O cliente interno zero usa opcionais
  ausentes, em vez da data inválida `0` do inicializador legado.
- Scripts PowerShell para instância portátil, preparação não destrutiva e testes.
- Cucumber 7.20.1 integrado à plataforma JUnit 1.11.4, com BOM para manter
  versões JUnit coerentes e sem novos métodos estáticos próprios.
- Automação de 11 casos da US-01: cadastro, seis exemplos de RN-01, quatro
  vínculos de RN-02. Serviços/repositórios e PostgreSQL reais; fixtures de
  vínculos por SQL e limpeza limitada aos registros criados por cada cenário.
- README com configuração, execução e limitações.

O runner seleciona `@automatizado`. O catálogo possui 220 casos: somente 11
estão automatizados nesta etapa. Os 209 restantes não são aprovados nem
contabilizados como testes executados. O parser do Cucumber carrega os arquivos
da pasta; isso não significa executar os cenários fora do filtro.

## Ambiente e execução

Windows, JDK 25.0.4 (compilação `release 21`), Maven 3.9.16.
PostgreSQL portátil obtido dos [binários oficiais EDB](https://www.enterprisedb.com/download-postgresql-binaries),
na pasta local ignorada `.tools`. Sem serviço Windows instalado.
O runner usa a [integração oficial Cucumber/JUnit Platform](https://github.com/cucumber/cucumber-jvm/blob/v7.20.1/cucumber-junit-platform-engine/README.md).

Compilação inicial dos testes: `mvn -DskipTests test-compile`, aprovada.
Primeira verificação independente de banco:

```powershell
mvn '-Dtest=*ServiceTest,DatabaseConnectionTest,InicializacaoTest,TelaLoaderTest' test
```

Resultado: **43 executados, 43 aprovados, zero falhas/erros/ignorados**.
Esses testes não comprovam persistência: o teste de interface carrega JavaFX
e FXML com um substituto JDBC.

## Resultado final com PostgreSQL real

`scripts/testar.ps1` executou `mvn clean test` em 26/11/2026 às 20h14
(America/Sao_Paulo), usando PostgreSQL 17.12 no localhost e banco exclusivo
`dante_squash_test`. Resultado: **BUILD SUCCESS**.

| Grupo | Executados | Aprovados | Falhas/erros |
|---|---:|---:|---:|
| JUnit independente de PostgreSQL | 43 | 43 | 0 |
| JUnit de repositórios com PostgreSQL real | 7 | 7 | 0 |
| Casos BDD automatizados com PostgreSQL real | 11 | 11 | 0 |
| Total efetivamente executado | 61 | 61 | 0 |

Surefire apresenta `Tests run: 270, Failures: 0, Errors: 0, Skipped: 209`:
50 testes JUnit + 220 casos BDD descobertos, dos quais 209 ficaram excluídos
pelo filtro de tags. Não apresentar 270 ou 220 como quantidade de aprovados.

Evidências preservadas nesta pasta: `maven-clean-test.log`, `TEST-*.xml`,
`cucumber.json` e `cucumber.xml`. O HTML interativo é regenerado em
`target/bdd/cucumber.html`; não se versionam binários, credenciais ou dados do
servidor. As credenciais locais geradas nesta sessão foram guardadas com DPAPI
em `.tools/pg-test-credential.local.xml`, acessível pelo mesmo usuário Windows,
fora do versionamento. Não são credenciais do banco da aplicação.

Problemas técnicos encontrados: comandos PostgreSQL com caminhos absolutos
falharam neste ambiente Windows; o script passou a trabalhar na raiz do
projeto com caminhos relativos para dados/log. Um aviso de inicialização
JavaFX em stderr interrompeu a primeira execução pelo PowerShell; o wrapper
foi corrigido para respeitar o código de saída nativo. A suíte completa foi
reexecutada após essa correção. Os avisos JavaFX/Surefire permanecem no log.

Verificação final dos scripts: parada e partida aprovadas, preparação recusou
o banco já existente e consulta após a suíte retornou 1 cliente interno,
5 produtos internos e zero consumos, pagamentos, participações na sauna ou
reservas. A instância foi parada ao final; o cluster e suas credenciais locais
permanecem em `.tools` para reutilização.

## Limites preservados

Uma aprovação dos testes existentes de consumo não valida a regra de bloqueio
de edição/exclusão de pago: há uma caracterização divergente, já documentada,
que será corrigida em etapa própria. Não foi implementada quitação financeira,
nem comprovada conformidade arquitetural completa ou toda a interface.
A restrição aos métodos estáticos existentes continua pendente.
Nenhum commit, push ou alteração remota de issues foi realizado nesta retomada.
