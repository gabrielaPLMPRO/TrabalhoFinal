# Decisões de implementação da Entrega 2

## D-12 - Simplificar os arquivos de entrega em 03/12/2026

Guilherme solicitou remover as pastas docs/entrega2 e output, regenerar o
relatorio tecnico e manter somente o PDF e o ZIP de entrega na raiz, junto
dos arquivos normais do projeto. Pediu ainda reunir os documentos Markdown
da antiga entrega2 com os demais em docs. Os READMEs passaram a se chamar
MATERIAIS_ENTREGA.md e HISTORICO_PRODUCAO_VIDEO.md; autoria e matriz tambem
foram preservadas em docs, com links atualizados.

Os geradores passam a produzir relatorio-tecnico.pdf e TrabalhoFinal.zip na
raiz. HTML, imagens de revisao, hashes externos e metadados ficam em .tools.
O ZIP inclui fontes, testes, BDD, banco/migracoes, documentacao, instrucoes
e o relatorio, com manifesto interno; nao inclui banco local ou credenciais.
O video renomeado foi preservado em .tools/arquivo-pessoal, fora do Git,
como item separado do ZIP. O enunciado continua exigindo video; nao se
presume atualizacao do escopo do arquivo pessoal. O parecer reprovado e as
evolucoes futuras D-10 permanecem. Historico Git e pareceres nao sao reescritos.

## D-11 - Iniciar PostgreSQL junto com a aplicacao em 03/12/2026

Guilherme relatou que o banco nao funcionava a cada abertura e determinou que
funcione ao abrir o programa, autorizando PostgreSQL instalado no projeto.
O inicializador anterior apenas carregava a credencial; o cluster local estava
parado. `iniciar.cmd` / `iniciar.ps1` agora preparam e verificam o PostgreSQL
antes de abrir JavaFX, usando `scripts/iniciar-banco-aplicacao.ps1`.

- Nesta maquina, preservar o cluster existente e as bases separadas. A
  configuracao DPAPI recebeu os caminhos de binarios/dados e `CriarBanco=false`;
  nao foram aplicadas migracoes nem recriadas tabelas/dados da aplicacao.
- Sem configuracao, instalar binarios oficiais portateis PostgreSQL 17.12-2
  em `.tools`, verificar SHA-256, criar cluster proprio na porta 55432 e preparar
  apenas o banco novo. A senha aleatoria fica protegida por DPAPI. O arquivo
  temporario usado por initdb tem ACL exclusiva e e removido ao final.
- Aguardar inicio, autenticar e conferir estrutura antes de abrir a interface;
  reutilizar processo ativo e dados persistidos. Nao parar o servidor ao fechar
  uma tela; nao substituir destino configurado, ignorar senha incorreta ou
  ocupar porta de outra instancia. Aberturas simultaneas usam trava de arquivo.
- Servidores externos continuam administrados externamente. O lancamento
  direto por Maven/IDE requer banco e ambiente preparados; a automacao de
  abertura no Windows pertence a `iniciar.cmd` / `iniciar.ps1`.

As [evidencias de verificacao](validacao/2026-12-03-inicializacao/README.md)
distinguem instalacao em cluster descartavel da verificacao somente de leitura
da base existente. Os defeitos EF-01 a EF-03 continuam adiados conforme D-10;
esta correcao de inicializacao nao representa nova aprovacao da expansao.
O ZIP/PDF/video existentes antecedem esta alteracao e nao foram regenerados.

## D-10 - Registrar a revisão e adiar correções em 03/12/2026

Guilherme Barea determinou: “vamos apenas registrar a revisao do subagente e
deixar esses problemas como evolucoes futuras”. Os três defeitos comprovados
no [parecer independente](auditorias/2026-12-03_REVISAO_INDEPENDENTE_EXPANSAO.md)
ficam registrados como correções futuras, sem implementação nesta etapa:

| Pendência | Prioridade | Evolução prevista e critério de validação futuro |
|---|---|---|
| EF-01 — Conta legada mista da sauna | Alta | Proteger consumos pagos contra exclusão e evitar nova cobrança de parcelas pagas; reproduzir a migração com consumos pagos e abertos na mesma conta. |
| EF-02 — Fração de centavo na sauna | Média | Unificar cálculo, apresentação e quitação em centavos, preservando preços unitários; testar entrada de 30 e produto de 0,001. |
| EF-03 — Participantes e cobranças históricas | Média | Congelar o grupo por reserva/competência ou definir identidade e vigência; testar geração com Ana e posterior recriação com Ana e Bruno, incluindo multas e cobranças pagas. |

São defeitos conhecidos adiados, não funcionalidades ausentes nem problemas
resolvidos. As lacunas de regressão e de cancelamento BDD apontadas pelo auditor
também permanecem para a etapa futura. Não há prazo definido.

O parecer original permanece íntegro, com veredito **REPROVADO — necessita
reajuste**. A decisão de adiar não equivale a aprovação técnica. A execução
histórica de 205 testes aprovados e 126 ignorados não cobre os três defeitos.
Não houve nova execução de testes nem nova revisão nesta etapa documental.

Esta decisão substitui a orientação de corrigir imediatamente esses achados
na retomada de 03/12, preservando a expansão D-09 já implementada. Código,
banco, PDF, vídeo e ZIP não são alterados por este registro; os materiais
empacotados antecedem o parecer e esta decisão. Nenhum commit/push foi realizado
na etapa de registro. Posteriormente, em 03/12/2026, Guilherme autorizou
explicitamente os commits e o push das alterações pendentes. Essa autorização
de versionamento não altera a decisão de adiar os três defeitos.

## D-09 - Concluir a expansão funcional em 02/12/2026

Guilherme Barea determinou implementar e finalizar todas as funcionalidades
restantes, sem novas solicitações de permissão. Esta decisão substitui a
limitação de escopo da D-07; o histórico anterior permanece preservado.
São incluídos Valores, Sauna, Reservas, Mensalidades/Multas, Relatórios e
Administração. Reutilizar o núcleo e as políticas já aprovadas: horários sem
sobreposição na mesma quadra, nomes de sauna únicos por dia, vencimentos e
valores crescentes, geração única por reserva/competência, dívidas elegíveis,
rateio em centavos, internos protegidos, backup local e restauração somente
em base nova. Preservar a renomeação local do vídeo feita por Guilherme.

Reservas são semanais (1=segunda, 7=domingo), com início/fim explícitos e
intervalos adjacentes permitidos; reservas históricas recebem duração de
60 minutos, sem alterar seus participantes. A mensalidade da aula usa quatro
aulas, conforme o requisito escrito. Faixa 2 inicia após o vencimento 1 e
faixa 3 após o vencimento 2; multas são incrementos entre valores das faixas,
somente para jogo com dívida vinculada remanescente. A geração atrasada
aplica cada incremento elegível uma única vez. Pagamentos parciais são
atribuídos aos consumos por data/sequência para rastrear a dívida original.
O caixa distingue consumo quitado de dinheiro recebido e exibe ajustes
separadamente. Restauração usa pg_restore transacional em banco novo e
nunca substitui o atual.

## D-08 - Correções do parecer independente em 02/12/2026

O usuário autorizou as três refatorações do item 4 do
[parecer do auditor](auditorias/2026-12-02_REVISAO_AGENTE.md), após esclarecer
o esforço estimado. A [revisão do usuário](auditorias/2026-12-02_REVISAO_USUARIO.md)
preserva suas mensagens. Aplicar proteção de internos, criação/edição explícitas
e BigDecimal/numeric com migração e reconciliação; não apenas limitar montantes.
As correções e regressões estão no [registro de implementação](auditorias/2026-12-02_REFATORACOES_AUDITORIA.md).
Não mudam o escopo de módulos nem as decisões de estorno da D-06.

## D-07 - Fechamento do núcleo confirmado em 02/12/2026

O usuário esclareceu: “Fechar a Entrega 2 do núcleo, com testes, documentos,
vídeo e ZIP atualizados”. O escopo desta revisão preserva Clientes, Produtos,
Consumos e Pagamentos, incluindo inicialização, recebimento e estorno.
Não inclui migração integral do legado. Implementações e testes versionados
em 30/11 são reutilizados, sem recriar o que já está concluído.

As políticas de reservas, sauna, vencimentos, multas, rateio, proteção de produtos
internos e backup discutidas nesta sessão foram aprovadas para uma futura
evolução. Essa aprovação não significa implementação nesta entrega do núcleo.
O início de expansão foi retirado antes de aplicar migrações ao banco.
As limitações e a classificação BDD estão na
[conferência de fechamento](auditorias/2026-12-02_FECHAMENTO_NUCLEO.md).

Registro iniciado em 26/11/2026. Autorização: preparar a Entrega 2, decidir
questões técnicas e registrar evidências, consultando somente lacunas de negócio.
Sem push nem publicação de materiais.

## Escopo e fontes

A Entrega 1, `contexto IA/TRABALHO FINAL.pdf`, pp. 2, 4-5 e 8, descreve a
reconstrução parcial de Clientes, Produtos, Consumos e Pagamentos. Os demais
módulos são explicitamente continuidade. A preparação prioriza concluir e
validar esse núcleo e sua inicialização, distinguindo o catálogo de evolução
US-06 a US-11 de funcionalidades efetivamente entregues. Não será declarado
que todo o legado foi migrado. O enunciado atual exige justificar mudanças e
declarar limitações; a completude funcional continua um critério de avaliação.

## D-01 - Valor unitário nos consumos

DEC-02 do catálogo foi resolvida por evidência do legado:
`DaoPagamento.totalPagar` calcula `sum(valor * quantidade)`;
`CoConsumo.calcularTotal` multiplica preço por quantidade; `DaoConsumo` grava
`VoConsumo.getPreco()` em `valor`. Preservar preço unitário armazenado e mostrar
o total parcial calculado. O teste antigo que usava quantidade 2 e valor 20
não demonstrava preço total: era apenas um exemplo de persistência.

## D-02 - Preservação dos consumos

A história §1.2.4 (p. 5) proíbe alterar consumos e excluir consumos pagos;
`BoConsumo.excluir` confirma o segundo bloqueio no legado. Remover o caminho
de edição manual da interface e rejeitá-lo também no repositório. A quitação
financeira terá uma operação própria, transacional, em vez de liberar edição
genérica. A exclusão deve conferir o estado pago no banco no próprio comando,
evitando confiar no estado antigo apresentado na tela.

## D-03 - Evidência de desconto e saldo parcial

`BoPagamento.salvar` calcula saldo = dívida - recebimento - desconto.
`DaoPagamento.alterarPagoConsumosCliente` registra desconto como consumo de
produto interno 0, quantidade 1, valor negativo e situação paga. Um pagamento
parcial gera consumo de produto 0, quantidade 1, valor do saldo e não pago.
São evidências para DEC-03, não justificativa para reproduzir falhas como
ausência de transação ou geração de crédito negativo por excedente.
Recebimento acima da dívida, estorno e políticas não descritas exigem decisão
antes de implementar comportamentos financeiros novos.

## D-04 - Métodos estáticos e lançamento JavaFX

A aplicação JavaFX pode iniciar diretamente como subclasse de `Application`,
sem um método `main` próprio, conforme a
[documentação JavaFX 21](https://docs.oracle.com/en/java/java-components/javafx/21/docs/javafx.graphics/javafx/application/Application.html).
A retirada do `main` só será considerada validada após partida pelo lançador
real. Ciclos de vida JUnit podem usar instância `PER_CLASS`. Chamadas a APIs
estáticas da plataforma não são métodos estáticos definidos pelo grupo;
o inventário deve distinguir essas situações e o legado de referência excluído
da compilação. Não alterar o legado histórico para alegar migração integral.

## D-05 - Transação dos casos financeiros já definidos

Os recebimentos integral/parcial com desconto não negativo e sem excedente
podem ser implementados independentemente das duas perguntas encaminhadas.
`RecebimentoService.receberDentroDaDivida` e `RecebimentoRepository` são uma
operação explicitamente limitada a esses casos. Não definem política para
excedente/crédito e ainda não substituem o formulário antigo de pagamentos.

O cálculo usa BigDecimal e arredondamento monetário final a dois decimais,
HALF_UP, coerente com a apresentação existente em centavos. Pagamento,
quitação dos consumos em aberto, desconto negativo pago e saldo devedor
positivo não pago compartilham uma transação. Valores/quantidades originais
dos consumos são preservados. Os locks de cadastro são adquiridos na ordem
3, 4 e depois o cliente, antes de ler/bloquear a dívida, evitando inversão
com os INSERTs existentes e suas FKs. A verificação de rollback induz falha
somente no commit de uma conexão PostgreSQL real.

Na etapa D-05, as perguntas sobre excedente e manutenção/estorno ainda estavam
pendentes, sem resposta presumida. Foram resolvidas na decisão D-06 abaixo.
A implementação intermediária não concluía US-04 nem transformava
caracterizações antigas de manutenção em regras aceitas.

## D-06 - Estorno e excedente confirmados pelo usuário

**Data:** 26/11/2026. **Origem:** decisão explícita do usuário após esclarecimento
das alternativas. **Situação:** implementada e validada no fluxo gráfico com
PostgreSQL; resultados consolidados em `validacao/2026-11-26-validacao-final`.

O usuário decidiu: “vamos implementar o estorno”. Em seguida confirmou:
“Exigir estornar primeiro os pagamentos mais recentes” e “Rejeitar o excedente
sem alterar dados”. Esta decisão supera as pendências de D-03/D-05.

### Justificativa da opção escolhida

A alternativa de apenas bloquear alteração/exclusão após a quitação foi
considerada, mas deixaria um recebimento incorreto sem mecanismo de correção
nesta versão. Optou-se por implementar estorno para permitir corrigir o
lançamento sem sobrescrever o pagamento original nem deixar consumos pagos
sem o recebimento correspondente.

Na Entrega 1, o cadastro permitia atualizar/excluir pagamentos e a integração
com a quitação não estava confirmada (seção 4, p. 5, e seção 7.2, p. 8).
Com a quitação transacional, uma alteração isolada do registro deixa de ser
uma correção suficiente: é necessário desfazer também os efeitos associados.
A adoção de estorno é uma evolução funcional aprovada e deve ser justificada
no relatório da Entrega 2, conforme a exigência de registrar mudanças de
requisitos ou estratégia. Não é uma regra já definida na Entrega 1 nem uma
implementação que existia integralmente no legado.

### Regras confirmadas e efeitos esperados

A ordem é a de confirmação, para respeitar as dependências de saldos mesmo
se houver data informada retroativa. O estorno é uma nova operação, não
exclusão física do pagamento. Serão preservados instante, motivo e snapshots
dos efeitos de cada recebimento. O estorno restaura os consumos quitados e
retira da conta ativa os ajustes de desconto/saldo criados pelo recebimento;
seus valores continuam preservados no histórico de efeitos. Um novo pagamento
corrige os valores após o estorno, sem sobrescrever o original.

As duas tabelas novas de rastreabilidade são uma complementação técnica ao
esquema legado, necessária para reverter efeitos sem inferi-los de totais.
Cadastros históricos sem esses vínculos não terão estorno automático presumido.
O motivo é obrigatório, com limite técnico de 500 caracteres. Essa operação
não implementa autenticação de operadores, ausente do escopo original.

Recebimento mais desconto superior à dívida será rejeitado antes de qualquer
gravação, sem geração de crédito ou mudança nos consumos. Um recebimento
anterior só poderá ser estornado após os posteriores ainda ativos do mesmo
cliente. Estornar novamente o mesmo recebimento será rejeitado sem novos
efeitos. Dados de outros clientes e novos consumos independentes devem ser
preservados.

### Critérios para considerar a implementação concluída

- Estornar recebimento integral reabre a dívida e mantém o pagamento no histórico.
- Estornar recebimento parcial/desconto restaura os consumos e remove os ajustes
  da conta ativa, preservando seus snapshots na trilha.
- Rejeitar estorno fora da ordem, duplicado ou sem motivo válido sem alterações.
- Falhas antes do commit revertem todos os efeitos da tentativa de estorno.
- Mostrar situação e motivo do estorno na interface e conferir o saldo resultante.
- Executar testes JUnit/BDD e do fluxo gráfico com PostgreSQL real; registrar
  resultados, migração, limitações de dados antigos e demonstração em vídeo.

O fluxo gráfico aprovado está em `validacao/2026-11-26-fluxo-completo`:
pagamento de R$ 20,00 com desconto de R$ 5,00 quita R$ 25,00; estorno
restaura a dívida e preserva pagamento/motivo. Testes também cobrem ordem,
duplicidade, rollback, concorrência, excedente e trilha inconsistente.
