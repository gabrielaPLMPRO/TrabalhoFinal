# Validação atual e revisão documental do pacote

O código do núcleo foi compilado e testado em 02/12/2026, na extração
`.tools/validacao-refatorada-2026-12-02/TrabalhoFinal`, com `mvn -B clean test`.
Conclusão às 18h57min30s -03: 317 descobertos, 145 aprovados (85 JUnit e
60 BDD), 172 ignorados, zero falhas/erros. Log e 19 XML estão preservados
nesta pasta; seus user.dir identificam a extração original de execução.

Depois, o relatório foi revisado conforme o sistema atual e passou a atribuir
explicitamente a Guilherme Barea todas as práticas de condução do Codex
documentadas, conforme sua confirmação. A seção 2.1 descreve as práticas e a
seção 8 cita as fontes em docs. A seção 2 também registra o NotebookLM e o acervo de artigos de engenharia de prompts utilizado por Guilherme. PDF de onze páginas renderizado e conferido.

O ZIP atual foi extraído em
`.tools/validacao-relatorio-notebooklm-2026-12-02/TrabalhoFinal`.
Os 541 membros, CRC, manifesto e SHA-256 foram conferidos contra o workspace
e essa nova extração. Código, testes, SQL e scripts de execução (197 arquivos)
foram comparados à extração já testada e permanecem idênticos. As mudanças
são documentais; não se afirma uma nova execução de Maven nesta extração.
resultado.json distingue o hash original ensaiado do hash atual e registra
as verificações da revisão documental.

O núcleo tem quatro módulos; os 172 casos ignorados não são aprovações.
O parecer independente original e a revisão do usuário estão preservados.
Revisão integral pelos integrantes e teste em outro computador físico
continuam sem comprovação. Esta documentação externa não modifica o ZIP.
