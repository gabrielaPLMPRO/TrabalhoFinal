# Materiais da entrega

Os dois arquivos finais ficam na raiz do projeto:

- [Relatorio tecnico](../relatorio-tecnico.pdf): regenerado em 03/12/2026, com os oito topicos exigidos, autoria de Guilherme, uso de Codex/NotebookLM, inicializacao automatica do PostgreSQL e defeitos conhecidos.
- [Projeto completo em ZIP](../TrabalhoFinal.zip): fontes, testes automatizados, cenarios e automacao BDD, esquema/migracoes, documentacao, relatorio e README com instalacao, compilacao, execucao e testes.

## Estado e limites

A [revisao independente](auditorias/2026-12-03_REVISAO_INDEPENDENTE_EXPANSAO.md)
permanece **REPROVADA**. Os defeitos EF-01 a EF-03 foram adiados conforme
[D-10](DECISOES_ENTREGA_2.md), sem correcao presumida. A [inicializacao D-11](validacao/2026-12-03-inicializacao/README.md)
foi validada com 23 testes selecionados e oito checks de instalacao/reabertura.
Os [205 resultados historicos](validacao/2026-12-02-expansao/README.md) nao
representam deteccao ou resolucao dos tres defeitos; 126 casos foram ignorados.

Todos os documentos Markdown antes em docs/entrega2 foram reunidos em docs:
[autoria](AUTORIA_E_USO_CODEX.md), [matriz](MATRIZ_DE_ENTREGA.md) e
[historico do video](HISTORICO_PRODUCAO_VIDEO.md), alem deste indice.

## Preparar e conferir a entrega

```powershell
python scripts/gerar-relatorio.py
python scripts/empacotar-entrega.py
python scripts/auditar-entrega.py --pacote TrabalhoFinal.zip
```

O gerador de PDF requer ReportLab e PyMuPDF, instalados nesta maquina em
`.tools/relatorio`; sao ferramentas de documentacao, sem participacao na
compilacao Java. O empacotador usa somente a biblioteca padrao do Python.

O ZIP tem manifesto SHA-256 interno e verificacao de CRC. Metadados, hash
externo, HTML e imagens de revisao ficam em `.tools`, fora do Git. O pacote
nao inclui credenciais, banco/dados locais, caches ou ferramentas locais.
JDK/Maven e dependencias precisam de instalacao conforme o README. No Windows,
iniciar.cmd pode preparar PostgreSQL portatil na primeira abertura; o download
inicial precisa de internet. A configuracao DPAPI deve ser criada novamente
em outro computador; dados reais e backups nao acompanham o ZIP.

## Video separado

O video de demonstracao e um item separado exigido pelo enunciado. O arquivo
renomeado por Guilherme foi preservado em `.tools/arquivo-pessoal/demonstracao-guilherme.mp4`,
fora do repositorio e do ZIP. Nao se presume que esse arquivo pessoal demonstre
o escopo ampliado atual. Os materiais de producao foram removidos a pedido.
As pastas docs/entrega2 e output foram removidas; o historico Git foi preservado.
