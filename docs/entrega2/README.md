# Materiais atuais da Entrega 2

Atualizado em 02/12/2026, após as correções do parecer independente.
Escopo confirmado: Clientes, Produtos, Consumos e Pagamentos, com inicialização,
recebimento e estorno. Validação: **145 aprovações, incluindo 60 BDD**, zero
falhas/erros e 172 casos fora do filtro. São 85 JUnit e 60 BDD, sem somar
a execução separada dos mesmos cenários.

- [Prompt integral do auditor](../prompts/06_SUBAGENTE_AUDITOR_INDEPENDENTE.md).
- [Parecer independente original](../auditorias/2026-12-02_REVISAO_AGENTE.md).
- [Revisão e autorização do usuário](../auditorias/2026-12-02_REVISAO_USUARIO.md).
- [Correções e regressões](../auditorias/2026-12-02_REFATORACOES_AUDITORIA.md).
- [Evidências atuais](../validacao/2026-12-02-refatoracao/README.md).
- [Matriz de exigências](MATRIZ_DE_ENTREGA.md).

## Relatório

[PDF atualizado](../../output/pdf/relatorio-tecnico-revisao.pdf) e
[HTML editável](../../output/pdf/relatorio-tecnico-revisao.html).
O PDF tem onze páginas, renderizadas e conferidas. Contém os oito tópicos
exigidos, autoria/IA, resultados e limitações, além das correções da auditoria.
O parecer reprovou a versão anterior; este material não presume uma nova
aprovação independente ou revisão dos integrantes.

A seção 2.1 atribui explicitamente a **Guilherme Barea** todas as práticas de
condução do Codex documentadas: prompts, contextualização, planejamento,
critérios, decisões de negócio, solicitação da auditoria e avaliação do parecer.
As fontes são citadas na seção 8 e na [declaração de autoria](AUTORIA_E_USO_CODEX.md),
confirmada pelo próprio integrante nesta revisão.

```powershell
python scripts/gerar-relatorio.py
```

O gerador usa por padrão os XML de `docs/validacao/2026-12-02-refatoracao/suite-completa`.
Requer reportlab e PyMuPDF; `.tools/relatorio` é uma instalação local opcional,
fora do pacote.

## Demonstração

[Vídeo atual](../../output/entrega2/demonstracao-entrega2.mp4), sem áudio,
com novas capturas reais da aplicação e dos testes feitas após a refatoração.
O [roteiro e as fontes](video/README.md) identificam as execuções e os limites.
As gravações anteriores de 26/11 são histórico, não prova da versão corrigida.

## Pacote atual

`output/entrega2/TrabalhoFinal-Entrega2.zip` e seu `.sha256` identificam o
arquivo atual. Inclui fontes, testes, 13 features, SQL/migrações, documentação,
evidências, relatório e vídeo. Ferramentas, `.git`, `target`, backups locais e
credenciais ficam fora. Dependências e instalação estão descritas no README.

```powershell
python scripts/empacotar-entrega.py --extrair-para .tools/nova-validacao-pacote
```

A extração exige uma pasta nova. O teste do pacote exato permanece fora dele,
em `output/entrega2/validacao-pacote-2026-12-02/`, com hash, log e XML da
extração. A prova do fechamento anterior, antes das correções, foi preservada
em `docs/validacao/2026-12-02-fechamento-anterior/`. Assim os resultados não se
misturam e o ZIP testado não é alterado para incluir sua própria validação.

Bases existentes precisam executar as migrações 001 e 002, com backup antes
da atualização. Divergências financeiras reais abortam a migração e exigem
reconciliação manual; não se presume reparo de dados adulterados.

## Limites

Módulos futuros do legado permanecem fora deste escopo. Os 172 Gherkin
ignorados não são aprovações. Revisão dos integrantes e execução em outro
computador físico permanecem necessárias; extração limpa nesta máquina não
equivale a instalação offline ou em outro computador.
