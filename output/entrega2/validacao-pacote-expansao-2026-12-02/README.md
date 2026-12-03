# Validação do pacote completo — 02/12/2026

Compilação e testes reais na pasta extraída do ZIP: **205 aprovados**, sendo
99 JUnit e 106 BDD; 126 ignorados, zero falhas/erros. Foram produzidos 21 XML.
Maven terminou em 2026-12-02T21:25:08-03:00. Resultados e logs estão nesta pasta.

Após essa execução, somente o README mudou: contagem atual de BDD e comando
dos testes sem PostgreSQL. Comparação byte a byte comprova que todos os outros
676 arquivos do ZIP final são idênticos à extração executada, incluindo código,
testes, SQL, scripts, dependências declaradas e artefatos. Não se alega nova
execução de testes causada por essa correção documental.

SHA-256 final: `0b906cf8b5966dbe4da5ee35c196f9559db60095eff2d462416701e85fd3dccf`.
O resultado JSON identifica também o hash do pacote executado. A auditoria
confere CRC, manifesto, hashes e igualdade do ZIP final com o workspace e
uma nova extração completa. Credenciais, caches e matrizes de mídia histórica
ficam fora do ZIP; o vídeo final está incluído.

Este ensaio utiliza a mesma máquina, com PostgreSQL e ferramentas nativas
externas. Não equivale a teste em outro computador físico nem à aprovação dos
126 casos ignorados. Não há novo parecer independente de revisão.
