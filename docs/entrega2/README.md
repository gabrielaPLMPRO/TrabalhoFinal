# Entrega 2 — implementação dos módulos US01–US11

> **Revisão registrada em 03/12/2026:** o
> [parecer independente da expansão](../auditorias/2026-12-03_REVISAO_INDEPENDENTE_EXPANSAO.md)
> permanece **REPROVADO — necessita reajuste**. Guilherme decidiu manter os três
> defeitos como [evoluções futuras, D-10 / EF-01 a EF-03](../DECISOES_ENTREGA_2.md):
> proteção de consumos pagos em conta legada mista da sauna, quitação com fração
> de centavo e consistência de mensalidades/multas após mudar participantes.
> Não foram corrigidos nesta etapa. PDF, vídeo e ZIP abaixo antecedem esse parecer
> e esta decisão; não foram regenerados para incorporar os registros.

Guilherme Barea autorizou a conclusão das funcionalidades restantes (D-09).
Foram concluídos Clientes, Produtos, Consumos, Pagamentos/Estorno, Valores,
Sauna, Reservas, Mensalidades/Multas, Relatórios e Administração.

## Materiais atuais

- [ZIP do projeto](../../output/entrega2/TrabalhoFinal-Entrega2.zip): fontes,
  testes, Gherkin, automação, migrações, documentação e instruções para outra máquina.
- [Relatório PDF](../../output/pdf/relatorio-tecnico-revisao.pdf) e
  [HTML](../../output/pdf/relatorio-tecnico-revisao.html): dez páginas, oito
  tópicos exigidos, autoria de Guilherme na condução de Codex e uso de NotebookLM.
- [Vídeo](../../output/entrega2/demonstracao-entrega2.mp4): capturas reais do
  núcleo e dos módulos complementares, testes, BDD e explicação das melhorias.
  [Roteiro e procedência](video/README.md).
- [Evidências finais](../validacao/2026-12-02-expansao/README.md): 205 aprovações,
  sendo 99 JUnit e 106 BDD, 126 ignorados e zero falhas/erros. Não somar os
  BDD reexecutados separadamente.
- [Decisões](../DECISOES_ENTREGA_2.md), [fechamento funcional](../auditorias/2026-12-02_EXPANSAO_FUNCIONAL.md)
  e [matriz de exigências](MATRIZ_DE_ENTREGA.md).

O arquivo `demonstracao-guilherme.mp4`, renomeado localmente por Guilherme,
é preservado sem alterações; ele não é apresentado como demonstração do
novo escopo. O arquivo canônico acima corresponde à revisão atual.

## Executar em outro computador

Instalar JDK 21+, Maven 3.9+ e PostgreSQL 17 com pg_dump/pg_restore. Seguir o
[README principal](../../README.md) para preparar a base e as variáveis.
Bases anteriores precisam das migrações 001–003, após cópia de segurança.
`.tools`, credenciais, caches e target não são incluídos no ZIP.

Para validar backup/restauração nos testes, definir DANTE_POSTGRES_BIN e usar
usuário de testes com permissão de criar bases descartáveis. A configuração
local DPAPI deve ser criada novamente em cada computador.

## Limites e integridade

O catálogo tem 232 casos BDD; 106 são selecionados. Os 126 adicionais/históricos
não são aprovações. O teste gráfico e as regressões não substituem compreensão
e revisão dos integrantes. A execução em outra máquina física não é alegada.
O parecer independente original e a revisão de Guilherme continuam preservados.

O manifesto do ZIP e seu SHA-256 permitem conferir os arquivos; a prova de
extração/testes do pacote fica fora do próprio ZIP, evitando circularidade.
Os arquivos de mídia de apoio/históricos podem ser consultados no repositório;
o pacote da aplicação prioriza fontes, evidências textuais, capturas, relatório
e o vídeo final, conforme o inventário do empacotador.
