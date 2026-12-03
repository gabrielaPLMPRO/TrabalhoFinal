# Evidências atuais da expansão US01–US11

Execuções reais em 02/12/2026, com PostgreSQL e Maven:

| Execução | Descobertos | Aprovados | Ignorados | Falhas/erros |
|---|---:|---:|---:|---:|
| `mvn -B clean test` | 331 | 205 | 126 | 0 |
| `mvn -B -Dtest=RunCucumberTest test` | 232 | 106 | 126 | 0 |
| Gravação dos novos módulos pelo teste gráfico | 1 | 1 | 0 | 0 |

Os 106 BDD já integram os 205: **99 JUnit + 106 BDD**. A gravação gráfica
adicional reexecuta um caso já pertencente à suíte, sem aumentar o total de
casos distintos. O núcleo foi preservado; os 46 casos de evolução antes
ignorados agora estão automatizados.

- `suite-completa/`: 21 XML, resultados Cucumber e log da suíte.
- `bdd/`: XML e resultados da execução separada.
- `suite-completa.log`, `bdd.log`, `resultados.json`: processos gravados pelo
  painel local, com saída e totais reais.
- `interface/expansao/`: oito capturas e gravação de Valores, Reservas,
  Mensalidades, Sauna, Relatórios e Administração.
- `interface.log`: execução da gravação gráfica.
- `migracao.json`: backup anterior à migração da base da aplicação, hash e
  confirmação do commit da migração 003; senha e arquivo de dados não incluídos.
- `historico-bdd-datas.log` e `historico-interface-css.log`: execuções
  intermediárias com falhas, preservadas para explicar as correções; não são
  os resultados finais.

Os cenários BDD criam esquemas temporários isolados dentro de
`dante_squash_test`. Recuperação usa bases novas com prefixo
`dante_restore_bdd_`, removidas após o teste. Dados da aplicação não são
usados como fixtures. Nas cópias de segurança há conferência efetiva dos
dados e relacionamentos restaurados, além da preservação da origem.

Os 126 casos ignorados não são aprovações. A distribuição e as limitações
estão no [fechamento funcional](../../auditorias/2026-12-02_EXPANSAO_FUNCIONAL.md).
