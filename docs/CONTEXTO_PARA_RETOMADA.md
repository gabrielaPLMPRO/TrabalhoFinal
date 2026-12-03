> **Organizacao vigente — D-12, 03/12/2026:** PDF e ZIP foram regenerados na
> raiz: relatorio-tecnico.pdf e TrabalhoFinal.zip. Docs de entrega2 foram
> reunidos em docs, e docs/entrega2 e output removidas. Consulte
> [materiais atuais](MATERIAIS_ENTREGA.md). O video pessoal foi preservado em
> .tools/arquivo-pessoal. Caminhos e estados abaixo podem ser historicos.

> **Inicializacao — D-11, 03/12/2026:** a abertura por `iniciar.cmd` agora
> prepara/inicia PostgreSQL antes da interface. O cluster existente foi
> preservado e recebeu metadados locais para inicio automatico. Instalacoes
> novas usam cluster proprio em `.tools/pg-app-data`, porta 55432.
> Consulte [decisao e limites](DECISOES_ENTREGA_2.md) e
> [validacao](validacao/2026-12-03-inicializacao/README.md). Os materiais
> empacotados antecedem essa correcao.

> **Auditoria — D-10, 03/12/2026:** o usuário determinou registrar a
> revisão do subagente e deixar os três defeitos como evoluções futuras.
> [Decisão e pendências EF-01 a EF-03](DECISOES_ENTREGA_2.md).
> O [parecer independente](auditorias/2026-12-03_REVISAO_INDEPENDENTE_EXPANSAO.md)
> permanece **REPROVADO**, sem correções aplicadas ou aprovação posterior.
> Não retomar automaticamente a implementação desses ajustes. PDF, vídeo e ZIP
> antecedem este registro e não foram regenerados nesta etapa documental.
>
> **Ponto de parada anterior à D-10 — 03/12/2026:** trabalho interrompido a pedido de
> Guilherme Barea para continuar na próxima sessão. Leia primeiro
> [o contexto completo salvo](RETOMADA_2026-12-03.md) e
> [o novo parecer independente](auditorias/2026-12-03_REVISAO_INDEPENDENTE_EXPANSAO.md).
> **Parecer atual: REPROVADO**, com três defeitos novos comprovados, ainda sem
> correção. A suíte independente passou em 205 testes, mas não cobre essas
> falhas. A expansão está no workspace, ainda sem novo commit/push; HEAD
> `34b66c4`. Não declarar o projeto aprovado ou o ZIP atual corrigido.
> Este ponto de retomada prevalece sobre restrições de escopo e estados de
> validação históricos abaixo. Não iniciar correções nesta sessão de salvamento.

> **Estado da implementação — D-09, 02/12/2026:** Valores, Sauna, Reservas,
> Mensalidades/Multas, Relatórios e Administração foram implementados e ligados
> ao núcleo. Validação: **205 aprovações (99 JUnit + 106 BDD)**, zero falhas/erros,
> 126 ignorados. Os 46 cenários de evolução agora são executáveis.
> [Fechamento atual](auditorias/2026-12-02_EXPANSAO_FUNCIONAL.md) substitui as limitações de escopo anteriores;
> os registros abaixo preservam a evolução histórica.

# Contexto para retomar a Entrega 2

> **Etapa posterior à auditoria independente, ainda em 02/12:** o usuário
> autorizou as correções dos três defeitos do parecer. Produtos internos agora
> são protegidos; criação e edição são explícitas; dinheiro usa BigDecimal/numeric,
> com migração 002 aplicada às bases locais. A validação atual tem
> [145 aprovações, incluindo 60 BDD](validacao/2026-12-02-refatoracao/README.md).
> Leia o [parecer](auditorias/2026-12-02_REVISAO_AGENTE.md), a
> [revisão do usuário](auditorias/2026-12-02_REVISAO_USUARIO.md) e as
> [correções](auditorias/2026-12-02_REFATORACOES_AUDITORIA.md). As afirmações
> abaixo sobre código preservado e 130 aprovações são anteriores a essa etapa.

> **Atualização de 02/12/2026:** o usuário confirmou fechar a Entrega 2 do núcleo,
> sem migrar os módulos futuros. Banco, fluxo financeiro, testes e materiais
> já foram versionados nos commits `83dd1f0`, `3aef47f`, `63a18b1` e `c8f4a3f`.
> A validação de 30/11 confirmou novamente 130 aprovações. As afirmações abaixo
> sobre alterações não commitadas e pendências são o retrato histórico de 26/11.
> Consulte a [conferência atual](auditorias/2026-12-02_FECHAMENTO_NUCLEO.md)
> e o [índice dos materiais](MATERIAIS_ENTREGA.md). Não reiniciar implementação
> de módulos futuros nem repetir criação de bancos, quitação ou estorno.

Atualizado em 26/11/2026, após o pedido do usuário para salvar o contexto e
voltar depois para finalizar as pendências. Este é o ponto de entrada da
próxima sessão. O trabalho não deve ser tratado como migração integral pronta.

## Solicitação e autorização do usuário

Preparar a Entrega 2 a partir das fontes da Entrega 1, com código, testes
automatizados, BDD, PostgreSQL, relatório e demonstração real do software.
O usuário autorizou alterar o projeto, executar testes e configurar bancos
locais, tomando decisões técnicas e registrando justificativas em docs.
Consultar somente regras de negócio sem definição nas fontes. Não fazer push,
não publicar materiais nem enviá-los a serviços de vídeo. Gravações locais
para revisão foram autorizadas, com documentação da finalidade e do processo.

O pedido mais recente é salvar este contexto para retomar as pendências;
não iniciar agora a expansão de módulos ou uma nova rodada de implementação.

## Estado comprovado

- Núcleo JavaFX implementado: Clientes, Produtos, Consumos e Pagamentos,
  incluindo recebimento integral/parcial, desconto, saldo e estorno.
- PostgreSQL real preparado em bases separadas: `dante_squash` para aplicação
  e `dante_squash_test` para testes, em localhost:5432.
- Suíte consolidada: 302 itens descobertos, 130 executados e aprovados,
  172 ignorados pelo filtro, zero falhas/erros. Os 130 são 73 JUnit + 57 BDD.
- Execução separada de BDD: 57 aprovados e 172 fora do filtro. Esses 57 já
  integram os 130; não somar as execuções.
- Há testes do fluxo principal, banco real, arquitetura (ArchUnit) e interface
  JavaFX. Cinco testes de interface usam substituto JDBC; o fluxo completo
  usa PostgreSQL real. Testes independentes de banco não são equivalentes aos
  testes com PostgreSQL.
- Fluxo gráfico gravado: cliente/produto, duas unidades de R$ 12,50, dívida
  R$ 25,00, recebimento R$ 20,00 + desconto R$ 5,00, quitação, cancelamentos
  sem efeitos e estorno com motivo restaurando R$ 25,00.
- ZIP extraído em pasta nova foi compilado do zero e passou nos mesmos
  130 testes. Testado nesta máquina física, com JDK/Maven/cache externos à
  extração; não declarar teste em outro computador ou instalação offline.
- Nenhum push ou publicação foi realizado. Alterações permanecem no workspace;
  não presumir que estejam commitadas. Conferir `git status` ao retomar.

## Decisões de negócio que não precisam ser perguntadas novamente

A decisão D-06 em [DECISOES_ENTREGA_2.md](DECISOES_ENTREGA_2.md) registra a
escolha explícita do usuário de implementar estorno e sua justificativa:

1. Corrigir recebimentos por estorno transacional, preservando pagamento,
   motivo, instante e histórico de efeitos; registrar novamente se necessário.
2. Estornar primeiro os recebimentos mais recentes na **ordem de confirmação**
   do mesmo cliente, mesmo com data informada retroativa.
3. Rejeitar recebimento + desconto acima da dívida sem alterar dados nem
   gerar crédito.

O estorno reabre consumos quitados e remove ajustes ativos de desconto/saldo,
preservando snapshots. Motivo obrigatório, limite técnico de 500 caracteres.
Pagamentos antigos sem trilha não recebem estorno automático inferido.
Duplicidade, ordem inválida, falha no commit e trilha incompleta/divergente
ou de outro cliente são tratados e testados. As tabelas `recebimentos` e
`recebimento_efeitos` complementam as oito do legado. Bases existentes usam
`database/migrations/001-recebimentos-estornos.sql`; bases novas já incluem
as dez tabelas. A migração foi reaplicada com sucesso nas duas bases locais.

Outras decisões: consumo tem valor **unitário**, total = valor × quantidade;
consumos não admitem edição manual e os pagos não podem ser excluídos;
ajustes financeiros são revertidos pelo estorno. Não inventar preços de
serviços. Métodos estáticos próprios da produção foram removidos, incluindo
`main`; lançamento JavaFX sem main foi conferido. O legado histórico fora
da compilação Maven permanece como referência.

## Materiais disponíveis

| Material | Local |
|---|---|
| ZIP preparado | `output/entrega2/TrabalhoFinal-Entrega2.zip` |
| Hash do ZIP | `output/entrega2/TrabalhoFinal-Entrega2.zip.sha256` |
| Relatório PDF, oito páginas conferidas visualmente | `output/pdf/relatorio-tecnico-revisao.pdf` |
| Relatório HTML editável | `output/pdf/relatorio-tecnico-revisao.html` |
| Vídeo composto, 3 min 20,6 s, sem áudio | `output/entrega2/demonstracao-entrega2.mp4` |
| Hashes/fontes do vídeo | `output/entrega2/demonstracao-entrega2.json` |
| Conferência dos materiais | `output/entrega2/AUDITORIA_FINAL.md` |
| Prova da extração testada | `output/entrega2/validacao-pacote-final/` |
| Índice dos materiais e matriz de exigências | `docs/entrega2/` |
| Suíte consolidada e gravação Maven | `docs/validacao/2026-11-26-validacao-final/` |
| Gravação aprovada do fluxo financeiro | `docs/validacao/2026-11-26-fluxo-completo/` |

ZIP validado: 439 arquivos no manifesto, SHA-256
`ed724c084977a4fcc7eb4086f79cb47da9a40370eb7910e90304511693702800`.
Extração testada: `.tools/validacao-pacote-final-2/TrabalhoFinal`.
O ZIP com sufixo `revisao` e as pastas de validações anteriores são históricos.

**Este contexto e seu link no índice foram salvos depois do empacotamento.**
O ZIP validado continua preservado, mas não contém estas últimas anotações.
Não afirmar que o workspace inteiro segue idêntico àquele pacote. Após novas
mudanças, regenerar relatório/vídeo quando afetados, empacotar novamente e
testar uma nova extração antes de entregar. Não substituir evidências antigas
por totais novos sem identificar a execução correspondente.

## Pendências para a próxima sessão

1. Revisar o escopo do que ainda precisa ser implementado com base nas fontes
   da Entrega 1/2 e na matriz atual, antes de considerar a entrega integral.
   Valores, Sauna, Reservas de Squash, Mensalidades, Relatórios e Administração
   constam como continuidade; os módulos não migrados exibem avisos no menu.
2. Examinar os 172 casos BDD fora do filtro. O catálogo mistura evolução,
   regras pendentes e caracterizações históricas substituídas por estorno;
   não automatizar todos cegamente nem contar ignorados como aprovações.
   Há 12 features e 229 casos expandidos; US-01 a US-11 são IDs locais,
   não numeração oficial da Entrega 1.
3. Revisar as demais limitações de regras, incluindo política completa de
   produtos internos, a partir das fontes. Perguntar apenas o que continuar
   indefinido e necessário ao escopo escolhido; não reabrir D-06.
4. Os integrantes devem revisar código, relatório, vídeo e decisões para
   compreender e explicar a implementação e declarar o uso de IA. Essa revisão
   humana não foi realizada ou presumida pelo agente.
5. Validar configuração/execução em outro computador físico, se disponível;
   a evidência atual é de extração limpa nesta máquina.
6. Após resolver as pendências aplicáveis, atualizar matriz/relatório e
   demonstração, gerar novo ZIP e registrar a validação do pacote exato.
   O vídeo atual é silencioso; eventual narração própria fica para a revisão
   do grupo, sem tratar a gravação existente como narrada.

## Fontes e evidências a ler primeiro

- [Índice e inventário das fontes](contexto%20IA/README.md):
  `TRABALHO FINAL.pdf` é a Entrega 1; `o que nao pode faltar.pdf` é a Entrega 2;
  o terceiro PDF contém histórias do legado. O legado em src/dao, src/gui e
  src/model também é fonte de regras.
- [Matriz atual](MATRIZ_DE_ENTREGA.md),
  [correções justificadas](CORRECOES_JUSTIFICATIVAS_ENTREGA_1.md) e
  [decisões](DECISOES_ENTREGA_2.md).
- [Catálogo BDD](bdd/HISTORIAS_USUARIO_E_CENARIOS.md) e
  `src/test/resources/features/`; executar somente tags definidas pelo runner.
- [Validação atual](validacao/2026-11-26-validacao-final/README.md).

Os documentos e totais de 17/11, 18/11 e das fases anteriores de 26/11 são
históricos. A Entrega 1 não tinha o catálogo Gherkin atual: ele é uma
complementação posterior, explicitada no relatório, não evidência retroativa.

## Ambiente local e reprodução

JavaFX 21.0.11, compilação release 21, JDK local 25.0.4, Maven 3.9.16,
PostgreSQL 17.12, JDBC 42.7.4, JUnit 5.11.4, Cucumber 7.20.1 e ArchUnit 1.3.0.
O README principal contém os comandos portáveis de instalação/configuração.

Nesta máquina, o Maven está em `.tools/apache-maven-3.9.16/bin/mvn.cmd`,
o runtime PostgreSQL em `.tools/pg-test-runtime/pgsql/bin` e o JDK em
`C:/Users/guiba/AppData/Local/Programs/Eclipse Adoptium/jdk-25.0.4.7-hotspot`.
Conferir se o servidor está ativo ao retomar; não presumir que continuará
rodando depois de fechar a sessão ou reiniciar o computador.

Credencial local protegida por DPAPI em
`.tools/pg-test-credential.local.xml`, fora do pacote; não imprimir sua senha,
copiar para docs ou incluí-la no ZIP. Configurar no ambiente
`DANTE_TEST_DB_URL=jdbc:postgresql://localhost:5432/dante_squash_test`,
`DANTE_TEST_DB_USER` e `DANTE_TEST_DB_PASSWORD`. Nunca apontar os testes para
a base da aplicação. Scripts de preparação recusam bases existentes; não
apagar bancos para repetir testes, pois as fixtures limpam seus registros.

Com o ambiente configurado:

```powershell
./scripts/testar.ps1
./scripts/testar.ps1 -SomenteBdd
```

Geração de artefatos: `scripts/gerar-relatorio.py`,
`scripts/gravar-revisao.ps1`, `scripts/gravar-testes.py`,
`scripts/compor-demonstracao.py` e `scripts/empacotar-entrega.py`.
Dependências opcionais para materiais: reportlab/PyMuPDF/Pillow/FFmpeg;
gravação local usa Windows e Tkinter. Não executar `mvn clean` antes de
preservar gravações de `target` fora dessa pasta.

## Sugestão de mensagem para retomar

“Leia docs/CONTEXTO_PARA_RETOMADA.md e as fontes indicadas. Vamos finalizar
as pendências da Entrega 2, preservando as decisões de estorno e excedente.
Confira o estado atual antes de alterar; não faça push nem publique.”
