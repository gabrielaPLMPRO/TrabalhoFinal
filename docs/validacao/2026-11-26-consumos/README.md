# Consumos: falha reproduzida e correção

Data: 26/11/2026. Relacionados: CJ-05, CJ-08 e decisões D-01/D-02 em
[decisões da Entrega 2](../../DECISOES_ENTREGA_2.md).

## Por que esta etapa foi feita

A história §1.2.4 impede edição manual de consumos e exclusão de registros
pagos. A reconstrução permitia ambos e o teste de repositório reforçava esse
desvio. A correção preserva o histórico e prepara a quitação por uma operação
financeira específica, em vez de edição genérica.

## Evidência antes e depois

- `antes/`: execução Cucumber com 22 casos selecionados; 10 falhas reproduzidas
  (nove tentativas de edição e uma exclusão de pago). Os 198 demais casos do
  catálogo ficaram fora do filtro. JSON, XML e log preservados.
- `depois/`: suíte com 50 JUnit e 22 casos BDD; **72 executados e aprovados**,
  zero falhas/erros, 198 casos BDD fora do filtro. Esses artefatos correspondem
  à correção de consumos; não incluem as ampliações posteriores.

Mudanças: repositório rejeita edição manual e só exclui consumo não pago no
próprio DELETE; interface bloqueia os detalhes ao consultar um registro;
Limpar permite novo consumo. O valor é unitário, como demonstra o legado,
e o total parcial é calculado na tela. O teste antigo foi corrigido sem
remover a verificação de persistência e integridade referencial.

## Ampliações posteriores

Foram acrescentadas verificações de arquitetura (ArchUnit), prontidão das
tabelas/colunas/dados internos e regras de produtos em BDD. A execução
`produtos-bdd.log` local registrou **103 aprovações** (58 JUnit + 45 BDD),
zero falhas/erros e 175 casos do catálogo fora do filtro. O teste posterior
do fluxo completo pela interface tem seu próprio registro e gravação.

Lançamento real: a janela `Dante Sauna & Squash 2.0` abriu com o banco local
`dante_squash`, sem método `main` próprio; a janela de conferência foi fechada
após a verificação. Chamadas a métodos estáticos de bibliotecas permanecem;
a restrição é verificada nos métodos declarados pelo código de produção,
excluindo métodos sintéticos gerados por javac para lambdas.
