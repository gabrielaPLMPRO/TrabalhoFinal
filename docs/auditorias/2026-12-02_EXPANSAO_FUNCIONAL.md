# Conclusão dos módulos complementares — D-09

Guilherme Barea determinou: “entao comece a fazer o restante das funcionalidades,
nao precisa me pedir permissao, apenas as finalize”. Essa orientação substitui
a limitação anterior ao núcleo. Foram cruzados o enunciado atual, a Entrega 1,
as histórias do legado, os 46 cenários antes classificados como evolução e o
código Swing, preservando o núcleo existente e as políticas já aprovadas.

## Implementação

| História | Operações entregues | Principais regras |
|---|---|---|
| US06 Valores | Consulta e atualização da configuração única | Preços positivos com centavos; vencimentos 1–28; pares opcionais completos; valores e dias crescentes. |
| US07 Sauna | Abrir conta avulsa, consultar dia/conta, adicionar/remover consumo, excluir conta não paga e receber | Nome único por dia; entrada automática; contas isoladas; alterações somente hoje; conta anterior pode ser paga; recebimento e quitação atômicos; pagos preservados. |
| US08 Reservas | Grade semanal, jogo/aula, seleção de participantes, cadastro e exclusão confirmada/cancelada | Intervalos sem sobreposição na mesma quadra; adjacência permitida; participantes existentes e distintos; horários dentro do dia. |
| US09 Mensalidades | Geração mensal e das duas faixas de multa | Jogo rateado em centavos, resto por ordem de código; quatro aulas/aluno; geração única; preço congelado; apenas jogo com dívida rastreada elegível recebe multa. |
| US10 Relatórios | Ficha de cliente, caixa por período, resumo mensal, CSV | Isolamento de clientes/datas; categorias, ajustes e dinheiro recebido separados; estornos deixam de compor recebimentos ativos. |
| US11 Administração | Backup e restauração verificados | pg_dump custom; pg_restore transacional; nenhum destino existente ou base atual é substituído; senha somente no ambiente do processo. |

Há controladores, serviços e repositórios próprios, integrados por TelaLoader.
O menu tem Valores e Administração, e os outros quatro itens deixaram de
mostrar aviso de implementação pendente. A navegação lateral ganhou rolagem.
Não foram adicionados métodos estáticos próprios ao código de produção.

## Dados, migração e histórico

A migração 003 é idempotente e transacional. Ela acrescenta duração às reservas,
identidade das contas de sauna e vínculos das mensalidades/multas aos consumos.
Contas antigas são vinculadas por nome/data; reservas existentes recebem
duração de 60 minutos. Nenhum cadastro, reserva, consumo ou pagamento anterior
foi removido. O arquivo de backup anterior à aplicação da migração foi
verificado com pg_restore --list; o registro de hash está nas evidências.
A cópia fica em .tools e não é versionada ou distribuída.

Para multas após pagamento parcial, DividaRastreada segue os efeitos de
quitação e os saldos posteriores, atribuindo o abatimento por data/sequência.
Assim, uma mensalidade integralmente coberta não recebe multa apenas porque
o cliente ainda deve outro produto. Estornar a quitação pode reabrir essa
elegibilidade, sem duplicar multas já geradas. Cobranças antigas sem vínculo
conhecido não são geradas novamente nem recebem multas inferidas.

## Evidências finais

- Suíte completa: **331 descobertos, 205 aprovados (99 JUnit + 106 BDD),
  126 ignorados e zero falhas/erros**; 21 XML Surefire.
- BDD separado: **106 aprovados**, 126 ignorados e zero falhas/erros. São os
  mesmos 106 que integram os 205, não uma soma adicional.
- Os 46 cenários US06–US11 estão executáveis e selecionados. O catálogo
  continua com 232 casos; os 126 fora do filtro são adicionais/históricos do
  núcleo, incluindo caracterizações substituídas pela D-06.
- Interface: teste gráfico adicional aprovado, percorrendo todos os novos
  módulos, com capturas e gravação reais preservadas.
- Backup BDD: arquivo real, restauração em base nova, leitura dos dados e
  relacionamentos restaurados e confirmação de que a origem foi preservada.
- Regressões verificam concorrência, centavos, faixas, pagamentos parciais,
  estorno, rollback de conta/pagamento/geração, migração repetida e falhas de
  backup/restauração.

As falhas intermediárias em associação de passos com datas e preparação do
CSS/skin JavaFX foram corrigidas; seus logs foram preservados separadamente.
Consultar [evidências atuais](../validacao/2026-12-02-expansao/README.md).
O parecer independente anterior permanece histórico; esta implementação
não declara uma nova aprovação desse auditor.

## Limites declarados

Não há autenticação de operadores. Backup requer ferramentas compatíveis e
permissão para criar a base nova. A restauração não troca automaticamente a
conexão da aplicação. Não se declara cobertura de todos os ramos ou aprovação
dos 126 casos ignorados. Testes nesta máquina e na extração do pacote não
equivalem à execução em outro computador físico.
