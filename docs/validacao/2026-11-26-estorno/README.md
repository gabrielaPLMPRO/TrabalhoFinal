# Etapa de implementação do estorno

Esta pasta preserva a execução intermediária com 128 aprovações, incluindo
57 casos BDD, antes de duas verificações adicionais de trilha inconsistente.
Os totais atuais são 130 e estão em `../2026-11-26-validacao-final`.

A decisão e a justificativa da mudança funcional estão em D-06, no documento
`docs/DECISOES_ENTREGA_2.md`. A demonstração aprovada de recebimento/estorno
está em `../2026-11-26-fluxo-completo`.

`gravacao-antes/` preserva a tentativa que falhou por sincronização do roteiro
de gravação: o respondedor da confirmação foi agendado antes de uma pausa no
diálogo do motivo. A sequência foi corrigida e a gravação repetida com sucesso.
Esse resultado vermelho não é contabilizado como aprovação nem ocultado no
resultado consolidado; as execuções têm pastas separadas.
