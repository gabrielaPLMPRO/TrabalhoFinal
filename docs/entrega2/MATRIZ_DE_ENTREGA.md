# Matriz atual de preparação e evidências da Entrega 2

Atualizada em 02/12/2026, após refatorações autorizadas pelo usuário.
Escopo confirmado: núcleo de Clientes, Produtos, Consumos e Pagamentos.

| Exigência | Evidência atual | Situação |
|---|---|---|
| Continuidade da Entrega 1 | Núcleo JavaFX e fontes preservadas; D-01 a D-08 | Implementado no escopo confirmado |
| Regras e melhorias justificadas | Estorno D-06; parecer independente e autorização das correções | Decisões e mudanças rastreadas |
| Orientação a objetos e organização | Model/service/repository/controller/ui e quatro regras ArchUnit | Verificado para as regras implementadas, sem certificação SOLID integral |
| Sem métodos estáticos próprios de produção | Lançamento JavaFX sem main e ArchUnit | Verificado |
| Fluxo principal e interface | JavaFX real, PostgreSQL, cadastro/consumo/recebimento/estorno; nova gravação | Executado após as correções |
| Banco de dados | Repositórios, prontidão, migração e rollback com PostgreSQL real | Executado |
| Correções A-01/A-02/A-03 | Internos protegidos, criação/edição separadas, BigDecimal/numeric e reconciliação | Regressões aprovadas |
| BDD executável e associado a requisitos | 60 casos executados, 13 features e 232 casos descobertos | 172 fora do filtro, sem alegação de aprovação |
| Resultados e evidências | 145 aprovações: 85 JUnit e 60 BDD; logs, XML e JSON | Zero falhas/erros na execução consolidada |
| Configuração e execução | README, scripts e migrações 001/002; backup local antes da migração | Disponíveis; outra máquina física não comprovada |
| ZIP com fontes e instruções | Manifesto SHA-256 e CRC, extração em pasta nova | Resultado do pacote exato em output/entrega2/validacao-pacote-2026-12-02 |
| Relatório com oito tópicos | PDF atualizado de onze páginas e HTML editável; práticas de uso do Codex atribuídas a Guilherme Barea e citadas em docs | Gerado, renderizado e conferido |
| Vídeo do software e testes/BDD | Novas capturas reais de 02/12 e composição local sem áudio | Gravado; não publicado |
| Uso de IA e responsabilidade | Prompt do auditor, parecer, revisão do usuário e declaração no relatório | Documentados; revisão dos integrantes necessária |
| Limitações e diferenças | 46 casos BDD futuros e 126 adicionais/históricos do núcleo | Declaradas, sem alegação de migração integral |

Evidências: [validação atual](../validacao/2026-12-02-refatoracao/README.md),
[parecer independente](../auditorias/2026-12-02_REVISAO_AGENTE.md),
[revisão do usuário](../auditorias/2026-12-02_REVISAO_USUARIO.md) e
[correções](../auditorias/2026-12-02_REFATORACOES_AUDITORIA.md).

O parecer original reprovou a versão anterior. A correção e a execução das
regressões pelo implementador não representam novo parecer independente.
Revisão humana e teste em outro computador físico continuam necessários.
