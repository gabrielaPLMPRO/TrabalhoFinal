# Matriz atual — D-09

| Exigência | Evidência atual | Situação |
|---|---|---|
| Requisitos funcionais | US01–US11, serviços/repositórios, dez telas de módulos e início | Implementados no escopo documental reconstruído |
| Regras preservadas e mudanças justificadas | D-06, D-08 e D-09; mapeamento do legado | Documentadas |
| Orientação a objetos e arquitetura | Camadas separadas e quatro verificações ArchUnit | Aprovadas |
| Sem métodos estáticos próprios de produção | Regra ArchUnit e lançamento JavaFX sem main | Verificado |
| Fluxo e interface | Testes JavaFX do núcleo e de todos os módulos complementares | Aprovados com gravações reais |
| Banco, transações e falhas | PostgreSQL real, rollback induzido, concorrência, migração e restauração | Aprovados |
| BDD executável | 106 casos, incluindo os 46 de expansão | Aprovados; 126 históricos/adicionais fora do filtro |
| Resultados | 205 aprovações = 99 JUnit + 106 BDD | Zero falhas/erros na execução final |
| ZIP e instruções | README, scripts, esquema, migrações 001–003, manifesto/CRC/SHA | Pacote atual verificado separadamente |
| Relatório técnico | PDF/HTML, oito tópicos, dez páginas renderizadas e conferidas | Atualizado para o escopo ampliado |
| Vídeo | HeyGen, HyperFrames e capturas reais do software e dos processos Maven | Atualizado; procedência e legendas preservadas |
| IA e autoria | Guilherme Barea, Codex, NotebookLM, prompt do auditor e revisão do parecer | Declarados |
| Limitações | Autenticação ausente, cobertura não integral, reprodução em outra máquina física não comprovada | Declaradas |

Fontes: [fechamento](../auditorias/2026-12-02_EXPANSAO_FUNCIONAL.md),
[evidências](../validacao/2026-12-02-expansao/README.md) e
[decisões](../DECISOES_ENTREGA_2.md). Não há nova aprovação atribuída ao
auditor independente: seu parecer original é preservado como histórico.
