# Recebimento transacional dos casos já definidos

Execução concluída em 26/11/2026 às 21h22: `mvn clean test`, PostgreSQL 17.12
real no banco exclusivo de testes. **111 executados e aprovados, zero
falhas/erros**. Surefire: 283 descobertos, 172 ignorados. São 63 JUnit e
48 casos BDD, sem contar ignorados como aprovações.

## Mudança e justificativa

O legado esclarece a quitação integral/parcial, o desconto como lançamento
negativo pago e o saldo remanescente como novo consumo não pago. Esses casos
independem da política para excedentes e estorno. Foram implementados em
`RecebimentoService.receberDentroDaDivida` e `RecebimentoRepository` como
operação explicitamente limitada ao valor da dívida.

Pagamento, atualização da situação dos consumos em aberto, desconto e saldo
são escritos na mesma transação. A operação preserva valores e quantidades
dos consumos originais. Usa BigDecimal para o cálculo e arredondamento final
a centavos. Locks seguem a ordem dos cadastros e bloqueiam o cliente/dívida
antes do cálculo. A decisão está registrada em D-05 de `DECISOES_ENTREGA_2.md`.

## Comprovações

- Três casos Gherkin da US-04: quitação integral, recebimento parcial sem
  desconto e ausência de confirmação/dados parciais quando o commit falha.
- JUnit com desconto e saldo parcial: pagamento 40 + desconto 10 para dívida
  100 resulta em saldo 50, com desconto negativo pago e originais preservados.
- JUnit com desconto integral: pagamento 90 + desconto 10 quita a dívida 100
  sem gerar consumo de saldo zero.
- JUnit de rollback depois de todos os comandos: pagamento, quitação,
  desconto e saldo são revertidos quando a conexão falha somente no commit.
  O proxy encaminha o restante das chamadas à conexão PostgreSQL real.
- JUnit de concorrência: dois recebimentos simultâneos de 40 e 60 preservam
  sequências distintas, total recebido 100 e ausência de saldo não pago.
- Suíte técnica, BDD, arquitetura e interface anteriores continuaram aprovadas.

Os XML `TEST-*.xml`, `maven.log`, `cucumber.json` e `cucumber.xml` pertencem a
essa execução e permitem conferir os totais.

## Limites

Não há política presumida para crédito/excedente ou estorno. A operação
limitada recusa casos fora de sua faixa como não suportados; isso não define
a regra final solicitada ao usuário. A interface de pagamentos antiga ainda
não foi integrada a essa operação e continua representando o cadastro parcial
anterior. Portanto US-04, o fluxo financeiro pela interface e o vídeo dessa
parte continuam incompletos. As gravações anteriores preservam os resultados
de suas próprias execuções (104 e 45), não os totais desta etapa.
