# Validação para versionamento de 30/11/2026

Execução de `mvn.cmd test` na raiz do workspace, com JDK 25.0.4, Maven
3.9.16 e PostgreSQL local existente iniciado para a validação. Credenciais
DPAPI carregadas somente no ambiente do processo, sem impressão ou inclusão
nos arquivos versionados. URL exclusiva: `dante_squash_test` em localhost:5432.

Resultado: **BUILD SUCCESS**, 302 itens descobertos, 130 executados e aprovados,
172 ignorados pelo filtro BDD, zero falhas e zero erros. Os 130 correspondem
a 73 testes JUnit e 57 casos BDD. Os casos fora do filtro não foram validados.
Totais conferidos nos 16 relatórios Surefire `TEST-*.xml` desta pasta.
O log da execução está em [maven.log](maven.log).

Esta execução valida o código agrupado nos commits de banco, fluxo financeiro
e testes da rodada de 30/11. Não foi executado `clean`, preservando os materiais
locais de gravação. Não houve geração de novo ZIP, relatório ou vídeo; os
materiais de 26/11 e suas limitações permanecem históricos.

O pull anterior aos commits confirmou `main` atualizada, sem conflitos.
O agrupamento e as referências às issues estão na
[seção 4 do plano](../../PLANO_ISSUES_COMMITS.md#4-rodada-de-versionamento-de-30112026).
