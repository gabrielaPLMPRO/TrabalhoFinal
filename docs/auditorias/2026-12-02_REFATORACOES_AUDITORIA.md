# Correções decorrentes da revisão independente

Data: 02/12/2026. Origem: [parecer do subagente](2026-12-02_REVISAO_AGENTE.md),
[revisão e autorização do usuário](2026-12-02_REVISAO_USUARIO.md) e
[prompt integral](../prompts/06_SUBAGENTE_AUDITOR_INDEPENDENTE.md).

O parecer original permanece **REPROVADO**, como retrato da versão auditada.
Este registro descreve a correção feita pelo agente implementador, não uma
nova aprovação independente. O escopo permanece o núcleo da Entrega 2.

## A-01 - Produtos internos

`ProdutoRepository.excluir` rejeita os códigos -3, -2, -1, 0 e 1 antes de
qualquer DELETE. O formulário apresenta o motivo pelo tratamento já existente
de IllegalArgumentException. A existência do registro deixa de depender de
ter um consumo vinculado. Códigos comuns continuam sujeitos à integridade
referencial e às confirmações da interface.

Regressão: `RefatoracaoAuditoriaTest.internosNaoPodemSerExcluidosNemComprometerInicializacao`
verifica os cinco registros e a prontidão após cada tentativa. O cenário
US-02 em `auditoria.feature` demonstra a proteção do produto Sauna.

## A-02 - Intenção de criação e edição

Clientes e produtos passam a ter `cadastrar` (somente INSERT) e
`atualizarCadastro` (somente UPDATE). Os controllers escolhem explicitamente
pela intenção registrada na tela. O serviço de clientes expõe os mesmos
contratos. A antiga operação pública `salvar`, que decidia atualizar após
consultar a existência, foi removida dos caminhos de produção e fixtures.

Os locks de geração automática foram preservados. Conflito 23505 reverte
a transação e informa código já cadastrado; não atualiza o concorrente.
UPDATE exige uma linha alterada: um registro removido entre consulta e
confirmação não reaparece como novo cadastro. O código do objeto só é
atribuído depois do commit.

Regressões com PostgreSQL e duas threads sincronizadas por barreira verificam
clientes e produtos: ambos observam o código livre, exatamente um confirma,
o outro recebe conflito e os dados do vencedor são preservados. Há teste de
UPDATE de registro removido e BDD do fluxo de dois atendentes.

## A-03 - Representação monetária decimal

Produto.preco, Consumo.valor e Pagamento.valor/desconto usam BigDecimal.
Entrada, cálculo parcial, leitura/gravação JDBC e snapshots do estorno não
passam por double. As colunas de produtos, consumos, pagamentos, efeitos e
valores usam numeric; a trilha de recebimentos já era decimal.

O arredondamento final de recebimento/desconto e dívida continua a dois
decimais, HALF_UP, conforme a decisão financeira existente. Preço unitário
pode preservar até oito casas. Como proteção técnica da entrada, são aceitos
até 22 dígitos inteiros e oito decimais, com texto de até 64 caracteres.
NaN, infinito e expoentes/escala excessivos são rejeitados antes da formatação.
Isso permite o montante da reprodução original; não substitui a correção por
um teto que simplesmente impeça seu teste.

### Migração e reconciliação

`database/migrations/002-dinheiro-decimal.sql` é transacional e reaplicável.
O script de atualização executa todas as migrações por nome em ordem.
`DatabaseCheck` exige os tipos numeric e orienta aplicar a migração quando
encontra a estrutura antiga. Bases novas já são criadas com os tipos corretos.

Antes de reconciliar dados legados, a migração confere se pagamento e ajustes
correspondem à representação binária da trilha numeric. Só então recupera
o valor exato do pagamento, desconto e saldo a partir da trilha. Atualiza
também snapshots posteriores que se referem ao mesmo ajuste. Não inventa
centavos de preços originais, para os quais não existe uma fonte exata.

Se o pagamento ou ajuste divergir da trilha, ou os totais dos snapshots não
fecharem, a operação aborta e solicita reconciliação manual. Uma falha na
conferência final reverte inclusive as conversões de colunas. Não há exclusão
de histórico ou relaxamento das verificações de estorno para obter aprovação.

Um backup local da aplicação foi criado antes da migração em
`.tools/backup-antes-decimal/dante_squash.dump`, com leitura do catálogo por
pg_restore conferida. Ferramentas, backup e credenciais ficam fora do pacote.
A migração foi aplicada às bases locais de testes e aplicação. Não se apagou
nem recriou uma base existente.

### Regressões

- Recebimento exato de 99999999999999,99 sobre dívida 100000000000000,00,
  saldo de 0,01 e estorno restaurando a dívida.
- Persistência do preço alto sem perda de centavos.
- Conversão da estrutura legada com recuperação do caso original, reaplicação
  e estorno após a migração.
- Divergência real de pagamento rejeitada sem reparo presumido.
- Divergência detectada depois do ALTER reverte a conversão transacional.
- Estrutura com double precision recusada pela prontidão.
- Entrada decimal exata, limites técnicos, NaN/infinito e expoentes excessivos.

## Execuções e rastreabilidade

As primeiras 11 regressões passaram. A execução completa intermediária teve
316 descobertos, 144 executados, dois casos BDD falhos e 172 ignorados:
os dois verificavam a mensagem de preço e ainda esperavam o vocabulário do
conversor antigo. O parser decimal usa “monetário”; a verificação foi
compatibilizada sem remover as asserções de rejeição e ausência de gravação.
O log/XML/JSON intermediário foi preservado em
`docs/validacao/2026-12-02-refatoracao/antes-ajuste-mensagens/`.

A execução consolidada posterior e sua gravação ficam em
[validação da refatoração](../validacao/2026-12-02-refatoracao/README.md).
Os casos do catálogo anterior que continuam fora do filtro não são considerados
aprovados. Os três cenários novos estão em `auditoria.feature`, ligados às
histórias US-01, US-02 e US-04.

Relatório, vídeo e ZIP devem refletir a refatoração. As capturas de 26/11 e o
pacote anterior são evidências históricas, não prova desta versão alterada.
Revisão dos integrantes e teste em outro computador físico permanecem pendentes.
