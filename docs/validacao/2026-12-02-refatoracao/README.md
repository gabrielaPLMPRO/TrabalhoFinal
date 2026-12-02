# Validação das correções da auditoria independente

Data: 02/12/2026. Escopo: núcleo da Entrega 2, após correções A-01/A-02/A-03.
Consulte o [parecer original](../../auditorias/2026-12-02_REVISAO_AGENTE.md),
a [revisão do usuário](../../auditorias/2026-12-02_REVISAO_USUARIO.md) e
o [registro das refatorações](../../auditorias/2026-12-02_REFATORACOES_AUDITORIA.md).

| Execução | Descobertos | Executados/aprovados | Ignorados | Falhas/erros |
|---|---:|---:|---:|---:|
| Suíte completa | 317 | 145 | 172 | 0 |
| BDD separado | 232 | 60 | 172 | 0 |

Os 60 BDD já integram os 145; não somar as duas execuções. São 85 JUnit e
60 BDD. As adições são 12 testes técnicos e três cenários BDD de auditoria.
O catálogo tem 13 features e 232 casos; os 172 fora do filtro permanecem
não executados. São 46 de evolução futura e 126 adicionais/históricos do núcleo.

## Ambiente e evidências

JDK 25.0.4 com release 21, Maven 3.9.16, JavaFX 21.0.11 e PostgreSQL local,
exclusivamente `dante_squash_test`. `scripts/gravar-testes.py` executou Maven
de verdade, primeiro `mvn -B clean test` e depois `mvn -B -Dtest=RunCucumberTest test`.
`suite-completa/`, `bdd/`, seus logs e `resultados.json` identificam cada fase.
A execução completa terminou às 18h47min37s -03; BDD às 18h48min40s -03.

`execucao-testes-bdd.mp4` captura o painel local com saída dos processos reais,
sem credenciais em argumentos, sem áudio nem publicação. A cópia preservada
pode ser recodificada para reduzir tamanho, mantendo resolução, quadros,
conteúdo e duração; a gravação original permanece em `.tools`.

## Regressões verificadas

- Cinco produtos internos protegidos e prontidão preservada.
- Dois cadastros simultâneos de mesmo código: um sucesso e um conflito,
  preservando o vencedor, tanto em clientes quanto em produtos.
- UPDATE de cadastro removido rejeitado sem recriação.
- Preço e pagamento altos preservados em decimal, com saldo de um centavo
  e estorno restaurando a dívida.
- Migração de double precision para numeric com reconciliação da prova original,
  reaplicação idempotente e estorno posterior.
- Pagamento adulterado e totais divergentes recusados sem reparo presumido;
  falha depois de ALTER reverte inclusive a mudança de tipos.
- Prontidão recusa esquema monetário não migrado.
- Entrada decimal exata e rejeição de NaN, infinito, expoentes e escala excessivos.

Os testes de migração usam esquemas UUID criados e removidos no banco de
testes. Não utilizam dados da aplicação. A migração local da aplicação foi
feita separadamente, após backup com catálogo conferido.

## Execução intermediária preservada

`antes-ajuste-mensagens/` tem a execução com dois casos de mensagem de preço
falhos (316 descobertos, 144 executados, 172 ignorados). O conversor decimal
passou a informar “monetário”; as verificações passaram a reconhecer esse
vocabulário, preservando a rejeição e a comprovação de ausência de gravação.
Essa execução não é contabilizada como aprovação.

## Interface e limites

`fluxo-interface/` preserva uma nova gravação do formulário real depois das
correções: cadastro, consumo, recebimento com desconto, cancelamentos e estorno,
com PostgreSQL. O teste do fluxo também integra a suíte completa.
Sua execução separada para captura não aumenta a cobertura distinta.

A auditoria original reprovou a versão anterior. Este registro comprova a
execução das regressões pelo implementador; não representa novo parecer
independente nem aprovação acadêmica. Revisão dos integrantes e reprodução
em outro computador físico permanecem necessárias.
