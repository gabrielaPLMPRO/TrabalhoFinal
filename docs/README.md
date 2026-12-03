> **Organizacao atual — D-12, 03/12/2026:** os arquivos finais sao
> [relatorio-tecnico.pdf](../relatorio-tecnico.pdf) e
> [TrabalhoFinal.zip](../TrabalhoFinal.zip), na raiz. Os documentos da antiga
> entrega2 estao reunidos em docs; veja [materiais da entrega](MATERIAIS_ENTREGA.md).
> As pastas docs/entrega2 e output foram removidas. Caminhos citados em registros
> historicos descrevem a estrutura anterior.

> **Inicializacao — D-11, 03/12/2026:** `iniciar.cmd` passa a iniciar e verificar
> PostgreSQL antes da interface, preservando o banco existente. Instalacoes
> novas podem preparar PostgreSQL portatil dentro do projeto.
> [Correcao, evidencias e limites](validacao/2026-12-03-inicializacao/README.md).

> **Auditoria — D-10, 03/12/2026:** a
> [revisão independente da expansão](auditorias/2026-12-03_REVISAO_INDEPENDENTE_EXPANSAO.md)
> foi registrada com veredito **REPROVADO**. Por decisão de Guilherme, seus três
> defeitos permanecem como [correções futuras EF-01 a EF-03](DECISOES_ENTREGA_2.md),
> sem implementação nesta etapa. As validações abaixo são históricas e não
> demonstram resolução desses achados.

> **Estado da implementação — D-09, 02/12/2026:** Valores, Sauna, Reservas,
> Mensalidades/Multas, Relatórios e Administração foram implementados e ligados
> ao núcleo. Validação: **205 aprovações (99 JUnit + 106 BDD)**, zero falhas/erros,
> 126 ignorados. Os 46 cenários de evolução agora são executáveis.
> [Fechamento atual](auditorias/2026-12-02_EXPANSAO_FUNCIONAL.md) substitui as limitações de escopo anteriores;
> os registros abaixo preservam a evolução histórica.

# Documentação do Dante Sauna & Squash

Atualizado em: 02/12/2026.

**Após o fechamento inicial:** o [auditor independente](auditorias/2026-12-02_REVISAO_AGENTE.md)
reproduziu três defeitos. O usuário [autorizou as correções](auditorias/2026-12-02_REVISAO_USUARIO.md);
as [refatorações e regressões](auditorias/2026-12-02_REFATORACOES_AUDITORIA.md)
tratam proteção dos internos, criação/edição e dinheiro decimal. O
[prompt integral](prompts/06_SUBAGENTE_AUDITOR_INDEPENDENTE.md) foi preservado.

**Fechamento do escopo:** o usuário confirmou a Entrega 2 do núcleo de Clientes,
Produtos, Consumos e Pagamentos. Leia a [conferência de documentos e commits](auditorias/2026-12-02_FECHAMENTO_NUCLEO.md),
com o que já foi concluído e a classificação dos 172 casos BDD fora do filtro.
Os materiais atuais estão em [Entrega 2](MATERIAIS_ENTREGA.md).

**Para continuar o trabalho:** leia [Contexto para retomada](CONTEXTO_PARA_RETOMADA.md),
com ponto de parada, decisões confirmadas, materiais, ambiente e pendências.
O registro preserva a retomada histórica e aponta para o fechamento atual de 02/12.

**Estado atual:** [145 testes aprovados, incluindo 60 BDD](validacao/2026-12-02-refatoracao/README.md),
com recebimento e estorno integrados e [gravação do fluxo real](validacao/2026-11-26-fluxo-completo/README.md).
As decisões de negócio foram resolvidas na D-06. Consulte os
[materiais da Entrega 2](MATERIAIS_ENTREGA.md). Os totais e pendências das etapas
abaixo são históricos e não substituem esta validação.

Retomada de 26/11: preparação de PostgreSQL reproduzível e primeiros passos/runner
BDD para clientes. Consulte o [registro da execução](validacao/2026-11-26/README.md)
e o [README do projeto](../README.md). Os relatos de 18/11 abaixo são históricos.

Avanços posteriores de 26/11: [correção de consumos](validacao/2026-11-26-consumos/README.md),
[decisões de implementação](DECISOES_ENTREGA_2.md) e
[gravação local do fluxo pela interface](validacao/2026-11-26-revisao-interface/README.md).
Resultado consolidado mais recente: [104 aprovações no núcleo](validacao/2026-11-26-nucleo/README.md).
Etapa posterior: [111 aprovações com recebimento transacional](validacao/2026-11-26-recebimento/README.md),
ainda sem integração financeira final da interface.
Materiais em preparação: [relatório e ZIP](MATERIAIS_ENTREGA.md),
[ensaio do pacote extraído](validacao/2026-11-26-pacote/README.md) e
[gravação das suítes técnicas e BDD](validacao/2026-11-26-revisao-testes/README.md).

## Por onde começar

1. [Auditoria de documentação, status e coerência](auditorias/2026-11-18_AUDITORIA_DOCUMENTACAO.md): ponto de parada, entregas, divergências e prioridades.
2. [Consolidação de artefatos, lacuna BDD e expansão de contexto](bdd/2026-11-18_LACUNA_BDD_E_CONTEXTO.md): orientação da próxima etapa e integração do PDF recebido.
3. [Fontes de contexto](contexto%20IA/README.md): três PDFs recebidos, seus papéis e metadados.
4. [Plano de issues e commits](PLANO_ISSUES_COMMITS.md): tarefas existentes e atualização da prioridade de BDD.
5. [Evidências de validação](validacao/README.md): como interpretar e reproduzir os testes.
6. [Complemento da auditoria: exigências da Entrega 2](auditorias/2026-11-18_COMPLEMENTO_ENTREGA_2.md): BDD obrigatório, categorias de testes, métodos estáticos e materiais finais.
7. [Histórias de usuário e cenários Gherkin](bdd/HISTORIAS_USUARIO_E_CENARIOS.md): 11 histórias locais, critérios por funcionalidade e rastreabilidade. Há 57 casos executáveis; o restante é catálogo adicional/histórico ou evolução futura.
8. [Correções e justificativas perante a Entrega 1](CORRECOES_JUSTIFICATIVAS_ENTREGA_1.md): registro CJ-01 a CJ-13, com base documental, mudança, justificativa, situação e critérios de validação.

## Histórico e instruções

**Fontes identificadas pelo usuário:** `contexto IA/TRABALHO FINAL.pdf` é a Entrega 1; `contexto IA/o que nao pode faltar.pdf` é o enunciado da entrega atual. O documento de histórias do legado é fonte de apoio. Consultar o [inventário](contexto%20IA/README.md) para interpretar seu papel e registrar mudanças de escopo/estratégia.

- [Diagnóstico e histórico do processo](DIAGNOSTICO_REFATORACAO.md): registros de 17/11 e complemento de 18/11. As conclusões antigas devem ser lidas no contexto das fontes disponíveis à época.
- [Prompts de execução](prompts/README.md): solicitações preservadas; instruções históricas não representam tarefas já executadas nem substituem decisões posteriores.

## Convenções

- `auditorias/`: relatórios datados; preservar resultados históricos e registrar novas verificações separadamente.
- `bdd/`: diagnóstico metodológico e plano de especificação executável; não confundir exemplos documentais com cenários automatizados.
- `contexto IA/`: fontes recebidas e seu inventário. Material anunciado só passa a recebido após conferência do arquivo.
- `prompts/`: origem das solicitações, metadados e instruções de execução.
- `validacao/`: logs/XML históricos, com limites de evidência explícitos.

BDD foi definido como necessário pela orientação de 18/11/2026 e confirmado como obrigatório pelo enunciado da Entrega 2, recebido em `contexto IA/o que nao pode faltar.pdf`. A primeira especificação foi concluída em 18/11; a automação começou em 26/11 com um subconjunto explícito de clientes. A cobertura do catálogo completo continua pendente.
