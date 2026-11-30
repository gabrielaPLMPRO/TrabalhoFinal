# Matriz de preparação e evidências da Entrega 2

Atualizada em 26/11/2026. Critério: somente fatos comprovados são concluídos;
itens parciais ou sem evidência não equivalem à entrega pronta.

| Exigência do enunciado | Evidência atual | Situação |
|---|---|---|
| Reconstrução a partir da Entrega 1 | Quatro módulos JavaFX; fontes originais preservadas; decisões D-01 a D-06 | Núcleo implementado; módulos de continuidade explicitamente não migrados |
| Preservação de regras e melhorias justificadas | Registro CJ, decisões e reprodução/correção de dez falhas de consumos; D-06 aprovada | Núcleo validado, incluindo quitação e estorno |
| Código orientado a objetos e organizado | Produção em model/service/repository/controller/ui; ArchUnit executado | Verificado para as regras arquiteturais implementadas |
| Não definir métodos estáticos próprios | `DanteApp` sem main; testes com ciclo de vida por instância; regra ArchUnit | Produção verificada e lançamento real conferido; legado histórico fora da compilação |
| Testes do fluxo principal | Cadastro, consumo, recebimento com desconto e estorno pela interface + PostgreSQL | Executado e gravado; dívida restaurada e histórico preservado |
| Testes de banco | Repositórios e prontidão com esquemas isolados, PostgreSQL real | Executados |
| Testes de arquitetura | Quatro regras sobre dependências e métodos próprios | Executados; sem alegação de certificação arquitetural integral |
| Testes de interface | JavaFX/FXML, navegação, total parcial, bloqueios e fluxo com PostgreSQL | Executados para o núcleo descrito |
| Cenários BDD associados a requisitos | Tags US/RN e 57 casos executáveis de clientes, produtos, consumos, recebimento e estorno | Executados; 172 casos do catálogo fora do filtro, sem alegação de aprovação |
| Resultados e correções | XML, JSON e logs preservados; 130 aprovações na suíte consolidada | Executado e documentado |
| ZIP completo com fontes, testes e dependências/instruções | Gerador com manifesto SHA-256 e verificação CRC; fontes, testes, SQL, relatório e vídeo | Pacote gerado; resultado da extração identificado externamente em output/entrega2/validacao-pacote-final |
| README para configurar, compilar, executar e testar | README principal, SQL compartilhado e scripts PowerShell | Disponível; revisão em outra máquina física pendente |
| Relatório técnico com oito tópicos | PDF de oito páginas e HTML editável, gerados dos XML finais | Preparado para revisão pelos integrantes |
| Declaração das ferramentas de IA, etapas e finalidade | Seção 2 do relatório e histórico de prompts/decisões | Documentada; compreensão/revisão dos integrantes não é presumida |
| Vídeo com software funcionando | Vídeo composto inclui fluxo real de cadastro, consumo, recebimento e estorno | Gravado localmente; sem áudio |
| Vídeo de execução dos testes técnicos e BDD | Processos Maven reais; XML e logs preservados; gravação incorporada ao vídeo | Executados e gravados; 130 total e 57 BDD separado |
| Contextualização e melhorias no vídeo final | Cartões de texto antes/depois das capturas reais | Incluídas; duração total 3 min 20,6 s |
| Limitações e diferenças frente ao legado | Relatório, catálogo BDD e matriz atual | Documentadas, sem equivalência a funcionalidades prontas |
| Responsabilidade/autoria e revisão pelo grupo | Nomes da Entrega 1 preservados; relatório explicita revisão humana pendente | Revisão pelos integrantes necessária |

## Decisões de negócio resolvidas

1. Recebimento + desconto acima da dívida: rejeitar sem alterar dados.
2. Correção após quitação: estorno transacional, preservando pagamento e motivo.
3. Ordem de estorno: primeiro os recebimentos mais recentes na confirmação.

Decisões confirmadas explicitamente pelo usuário, documentadas em D-06,
implementadas e testadas. Nenhum push ou material publicado. Evidências atuais:
`../validacao/2026-11-26-validacao-final` e `../validacao/2026-11-26-fluxo-completo`.
