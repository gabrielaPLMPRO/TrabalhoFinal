"""Gera o relatório de revisão e renderiza suas páginas a partir de evidências preservadas.

Dependências opcionais: reportlab e pymupdf. Não são dependências da aplicação.
"""
from pathlib import Path
import argparse
from datetime import datetime, timedelta, timezone
from html import escape
import sys
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
if (ROOT / '.tools/relatorio').is_dir():
    sys.path.insert(0, str(ROOT / '.tools/relatorio'))
from reportlab.lib import colors
from reportlab.lib.pagesizes import A4
from reportlab.lib.styles import ParagraphStyle, getSampleStyleSheet
from reportlab.lib.units import mm
from reportlab.platypus import (
    SimpleDocTemplate, Paragraph, Spacer, Table, TableStyle, Image, PageBreak,
    KeepTogether,
)

def ler_resultados(pasta):
    linhas = []
    for arquivo in sorted(pasta.glob('TEST-*.xml')):
        suite = ET.parse(arquivo).getroot()
        descobertos = int(suite.get('tests', 0))
        ignorados = int(suite.get('skipped', 0))
        falhas = int(suite.get('failures', 0)) + int(suite.get('errors', 0))
        linhas.append((suite.get('name', arquivo.stem), descobertos - ignorados, ignorados, falhas))
    if not linhas:
        raise SystemExit('Não há XML de testes na pasta de evidências.')
    return linhas

def gerar(evidencias, destino):
    linhas = ler_resultados(evidencias)
    executados = sum(l[1] for l in linhas)
    ignorados = sum(l[2] for l in linhas)
    falhas = sum(l[3] for l in linhas)
    bdd = sum(l[1] for l in linhas if 'RunCucumberTest' in l[0])
    junit = executados - bdd
    data = datetime.now(timezone(timedelta(hours=-3))).strftime('%d/%m/%Y')
    destino.parent.mkdir(parents=True, exist_ok=True)
    auxiliares = ROOT / '.tools/relatorio-atual'
    auxiliares.mkdir(parents=True, exist_ok=True)
    estilos = getSampleStyleSheet()
    estilos.add(ParagraphStyle('CorpoDante', fontName='Helvetica', fontSize=10, leading=15,
                               spaceAfter=9, textColor=colors.HexColor('#233449'),
                               allowWidows=0, allowOrphans=0))
    estilos.add(ParagraphStyle('TituloDante', fontName='Helvetica-Bold', fontSize=25,
                               leading=30, textColor=colors.HexColor('#14243a'), spaceAfter=16))
    estilos.add(ParagraphStyle('SecaoDante', fontName='Helvetica-Bold', fontSize=15,
                               leading=20, textColor=colors.HexColor('#14243a'), spaceBefore=15,
                               spaceAfter=10, keepWithNext=True))
    estilos.add(ParagraphStyle('CelulaDante', fontName='Helvetica', fontSize=8.4,
                               leading=11.5, textColor=colors.HexColor('#233449')))
    estilos.add(ParagraphStyle('CelulaCompactaDante', fontName='Helvetica', fontSize=7.6,
                               leading=10, textColor=colors.HexColor('#233449')))
    estilos.add(ParagraphStyle('LegendaDante', fontName='Helvetica', fontSize=8,
                               leading=11, textColor=colors.HexColor('#526579'), spaceAfter=10))
    corpo, html = [], []

    def p(texto):
        corpo.append(Paragraph(escape(texto), estilos['CorpoDante']))
        html.append('<p>' + escape(texto) + '</p>')

    def h(texto):
        corpo.append(Paragraph(escape(texto), estilos['SecaoDante']))
        html.append('<h2>' + escape(texto) + '</h2>')

    def tabela(cabecalho, dados, larguras, compacta=False):
        estilo_celula = estilos['CelulaCompactaDante' if compacta else 'CelulaDante']
        margem_vertical = 5 if compacta else 8
        conteudo = [[Paragraph(escape(str(c)), estilo_celula) for c in linha]
                    for linha in [cabecalho, *dados]]
        tab = Table(conteudo, colWidths=larguras, repeatRows=1, hAlign='LEFT')
        tab.setStyle(TableStyle([
            ('BACKGROUND', (0, 0), (-1, 0), colors.HexColor('#e6edf6')),
            ('ROWBACKGROUNDS', (0, 1), (-1, -1), [colors.white, colors.HexColor('#f6f8fb')]),
            ('VALIGN', (0, 0), (-1, -1), 'TOP'), ('LEFTPADDING', (0, 0), (-1, -1), 8),
            ('RIGHTPADDING', (0, 0), (-1, -1), 8), ('TOPPADDING', (0, 0), (-1, -1), margem_vertical),
            ('BOTTOMPADDING', (0, 0), (-1, -1), margem_vertical),
            ('LINEBELOW', (0, 0), (-1, 0), 0.7, colors.HexColor('#bdcce0')),
        ]))
        corpo.extend([tab, Spacer(1, 10)])
        html.append('<table><thead><tr>' + ''.join('<th>'+escape(str(c))+'</th>' for c in cabecalho)
                    + '</tr></thead><tbody>' + ''.join('<tr>'+''.join('<td>'+escape(str(c))+'</td>'
                    for c in linha)+'</tr>' for linha in dados) + '</tbody></table>')

    corpo.extend([Spacer(1, 22*mm), Paragraph('DANTE<br/>SAUNA &amp; SQUASH', estilos['TituloDante']),
                  Paragraph('Trabalho Final - Entrega 2', estilos['Heading2']), Spacer(1, 8*mm)])
    html.append('<h1>Dante Sauna &amp; Squash</h1><h2>Trabalho Final - Entrega 2</h2>')
    p('Relatório técnico de implementação - reconstrução dos módulos US-01 a US-11')
    p('Equipe: Gabriela Procopio e Guilherme Barea.')
    p('Guilherme Barea conduziu todas as práticas de geração e revisão com Codex descritas neste relatório: elaboração de prompts, seleção de fontes, critérios, planejamento, decisões de negócio, direcionamento das iterações, solicitação da auditoria independente, avaliação do parecer, autorização das correções e exigência de testes e documentação [AUT].')
    p('O Codex executou as tarefas delegadas de programação e validação. A responsabilidade acadêmica, a compreensão e a apresentação das soluções pertencem aos integrantes.')
    p(f'Revisão documental de {data}. Inclui a expansão D-09, o adiamento de correções D-10 e a inicialização automática do PostgreSQL D-11 [D, E, A2, I].')
    p(f'Execução integral histórica: {executados} testes aprovados/executados, sendo {junit} JUnit e {bdd} BDD; {ignorados} ignorados; {falhas} falhas/erros. A correção de inicialização teve 23 testes selecionados e oito verificações de instalação/reabertura, sem somar casos repetidos.')
    p('Estado da auditoria independente de 03/12/2026: REPROVADO - necessita reajuste. Três defeitos financeiros comprovados permanecem conhecidos e foram adiados por decisão de Guilherme como evoluções futuras. Testes aprovados não representam resolução desses achados [A2, D-10].')
    corpo.append(PageBreak())

    h('1. Metodologia de reconstrução')
    p('A reconstrução parte da Entrega 1 (TRABALHO FINAL.pdf), das histórias funcionais e do código Swing original. O enunciado o que nao pode faltar.pdf determina preservar requisitos e regras, implementar testes e BDD e justificar alterações. A descrição da entrega anterior como parcial não foi tratada como aceite definitivo de funcionalidades ausentes.')
    p('O trabalho cruzou requisitos, implementação, histórico Git e cenários existentes; preservou o que já estava concluído; separou controladores, serviços, modelos e repositórios JDBC; e implementou os módulos faltantes sob as políticas aprovadas por Guilherme. Foram executados testes de fluxo, banco real, arquitetura, interface e aceitação. Falhas de compilação, associação dos passos BDD e preparação visual do JavaFX encontradas durante a expansão foram corrigidas antes da suíte final [E].')
    p('A D-09 ampliou a implementação antes limitada ao núcleo para Valores, Sauna, Reservas, Mensalidades/Multas, Relatórios e Administração. Reservas são semanais, possuem início e duração e não se sobrepõem na mesma quadra. A duração de reservas históricas foi preservada como 60 minutos. A cobrança de aulas considera quatro aulas mensais, conforme a história escrita. As diferenças frente ao legado estão justificadas na D-09.')
    p('A migração 003 acrescenta identificação das contas avulsas, duração e rastreabilidade das cobranças sem remover dados anteriores. Foi aplicada à base da aplicação após backup local validado; bases novas usam o esquema completo. Testes usam exclusivamente dante_squash_test e esquemas temporários isolados. Restaurações de teste usam bases novas identificadas e descartáveis.')

    h('2. Ferramentas e uso de Inteligência Artificial')
    tabela(['Ferramenta', 'Uso efetivo'], [
        ('ChatGPT / Codex', 'Leitura, diagnóstico, implementação Java/FXML/SQL, refatoração, testes, scripts, documentação e análise de evidências sob a condução de Guilherme Barea.'),
        ('NotebookLM', 'Guilherme reuniu artigos sobre uso de IA e engenharia de prompts em seu notebook e utilizou esse acervo para gerar prompts especializados empregados no trabalho com Codex [AUT].'),
        ('HeyGen / HyperFrames', 'Usados historicamente na narração e montagem da demonstração com capturas reais. Por solicitação posterior, os materiais de produção foram removidos; o vídeo renomeado foi preservado localmente fora do repositório.'),
        ('Java / JavaFX / Maven', 'JDK local 25.0.4, compilação release 21, JavaFX 21.0.11 e Maven 3.9.16.'),
        ('PostgreSQL / JDBC', 'PostgreSQL 17.12, driver JDBC 42.7.4, transações e bloqueios; pg_dump/pg_restore para cópia e recuperação.'),
        ('JUnit / Cucumber / ArchUnit', 'JUnit 5.11.4, Cucumber 7.20.1 e ArchUnit 1.3.0; aceitação executável e dependências arquiteturais.'),
        ('FFmpeg / Python / Git', 'Gravações reais, conferência das mídias, geração do relatório, integridade do pacote e versionamento. SonarQube, Mockito e JaCoCo não foram usados.'),
    ], [125,350])
    h('2.1. Práticas realizadas por Guilherme Barea')
    tabela(['Prática', 'Atuação de Guilherme e fontes'], [
        ('Engenharia de prompts', 'Usou NotebookLM e seu acervo de artigos; elaborou instruções com papel do agente, contexto, objetivo, etapas, restrições e formato de resposta [AUT, P01, P03, P05, P06].'),
        ('Contexto e diagnóstico', 'Forneceu PDFs, documentação e legado; exigiu leitura prévia e consulta dos commits para não repetir trabalho [P01, P03, F].'),
        ('Planejamento e versionamento', 'Solicitou issues, critérios de aceite e commits coesos com Conventional Commits [P02, PL].'),
        ('BDD e validação', 'Exigiu histórias, exemplos Gherkin, testes de sucesso e falha e preservação de logs e resultados [P04, P05, E].'),
        ('Decisões de negócio', 'Escolheu estorno em ordem inversa de confirmação, rejeição de excedente e as políticas de reservas, sauna, faixas, rateio e recuperação [D].'),
        ('Auditoria e revisão do parecer', 'Elaborou o prompt do auditor independente, solicitou a revisão, avaliou o esforço e autorizou as correções do item 4 [P06, A, U, C].'),
        ('Ampliação e rastreabilidade', 'Determinou concluir as funcionalidades restantes e preservar decisões, prompts, documentação, autoria e evidências [D-09, R, AUT].'),
    ], [125,350])
    p('Essas atividades foram atribuídas nominalmente a Guilherme por sua confirmação explícita. O NotebookLM foi informado por ele; os títulos dos artigos de seu acervo não foram fornecidos e não são inventados como referências bibliográficas. O subagente realizou a revisão automatizada solicitada; o parecer original permanece histórico e não foi convertido em nova aprovação independente [AUT, A].')

    h('3. Melhorias implementadas em relação ao original')
    tabela(['Melhoria', 'Comportamento e justificativa'], [
        ('Arquitetura e inicialização', 'Camadas separadas, diagnóstico de conexão/esquema e configuração DPAPI. iniciar.cmd prepara/inicia PostgreSQL antes de JavaFX; instalação nova usa cluster próprio na porta 55432 e binários oficiais com SHA-256. A base existente é preservada [I].'),
        ('Consistência financeira', 'Recebimento e estorno atômicos; pagamento original, motivo, instante e snapshots preservados; rollback e concorrência testados. Excedente é rejeitado.'),
        ('Dinheiro decimal', 'BigDecimal/numeric em modelos, JDBC e banco, sem conversão intermediária para double. Entradas limitadas a 22 dígitos inteiros e oito decimais; serviços configuráveis usam centavos.'),
        ('Cadastros e consumos', 'INSERT e UPDATE distintos impedem sobrescrita por concorrência. Produtos internos são protegidos. Consumos pagos e cobranças rastreadas preservam histórico.'),
        ('Reservas e sauna', 'Conflitos por intervalo são rejeitados em vez de substituir reservas silenciosamente. Contas avulsas têm identidade por nome/data, isolamento de consumos e pagamento transacional.'),
        ('Cobranças e relatórios', 'Rateio em centavos, preços registrados na geração e multas sobre dívida remanescente. Repetição com o mesmo grupo não duplica cobranças; mudanças de participantes têm defeito conhecido EF-03. Relatórios distinguem consumo quitado de dinheiro recebido.'),
        ('Cópia e recuperação', 'Arquivo local PostgreSQL verificado antes da confirmação; restauração em base nova e transacional, preservando a atual e rejeitando destinos existentes.'),
        ('Testabilidade', 'Clock injetável, esquemas isolados, falhas de commit induzidas, testes concorrentes, BDD executável e regra ArchUnit que impede métodos estáticos próprios em produção.'),
    ], [125,350])

    h('4. Requisitos funcionais implementados')
    tabela(['História', 'Implementação e regras'], [
        ('US-01 Clientes', 'Cadastrar, consultar, atualizar e excluir com validação e proteção de vínculos, inclusive mensalidades históricas.'),
        ('US-02 Produtos', 'Descrição, preço, unidade, criação/edição explícitas e proteção dos cinco produtos internos contra exclusão.'),
        ('US-03 Consumos', 'Registro por cliente/data/sequência, quantidade e preço unitário; consulta, total parcial e preservação de pagos.'),
        ('US-04 Pagamentos', 'Recebimento integral/parcial, desconto, saldo, rejeição de excedente e estorno rastreável em ordem inversa de confirmação.'),
        ('US-05 Inicialização', 'No Windows, iniciar.cmd inicia/verifica o banco local e pode instalar PostgreSQL portátil. Configuração de outro servidor é respeitada. JDK/Maven continuam necessários; IDE/Maven direto exige ambiente preparado.'),
        ('US-06 Valores', 'Configuração única de sauna, aula e quadra; faixas opcionais completas, vencimentos 1–28 e dias/valores crescentes.'),
        ('US-07 Sauna', 'Contas avulsas por nome/data, entrada automática, inclusão explícita de produtos e quitação integral com desconto; alterações somente hoje e pagamento de conta anterior. Limitações EF-01 e EF-02 permanecem.'),
        ('US-08 Reservas', 'Jogo/aula com participantes selecionáveis, dia/quadra/início/duração, consulta da grade, rejeição de sobreposição e exclusão confirmável.'),
        ('US-09 Mensalidades e multas', 'Geração manual por competência, rateio em centavos, quatro aulas por aluno e incrementos de multa para jogos com dívida elegível. A garantia de repetição não cobre mudança do grupo após geração (EF-03).'),
        ('US-10 Relatórios', 'Ficha isolada por cliente com reservas, consumos e dívida; caixa por dia/período/categoria, resumo mensal e exportação CSV.'),
        ('US-11 Administração', 'Backup local com pg_dump, validação com pg_restore e restauração transacional apenas em base nova, sem confirmação falsa em erro.'),
    ], [110,365])
    p('Os módulos antes marcados como pendentes agora possuem telas e operações reais. Configurações continua como diagnóstico de conexão; Valores e Administração têm entradas próprias no menu. A grade semanal mantém os participantes históricos. A recuperação não troca automaticamente a conexão da aplicação para a base restaurada.')

    h('5. Testes automatizados e cenários BDD')
    p('A suíte cobre fluxo principal, PostgreSQL, arquitetura e interface. Os testes de expansão verificam validação das faixas, conflitos concorrentes e horários adjacentes, isolamento/pagamento de contas da sauna, geração idempotente e concorrente de cobranças, rateio do restante, dívida após pagamentos parciais e estorno, relatórios isolados, migração idempotente e falhas de commit. Backup/restauração são executados com as ferramentas oficiais, inclusive leitura dos dados e relacionamentos recuperados em base nova.')
    p(f'O runner Cucumber seleciona @automatizado: {bdd} casos executáveis dos módulos US-01 a US-11, incluindo os 46 casos de expansão antes excluídos. O catálogo completo contém 232 casos expandidos em 13 features. Os {ignorados} não selecionados são caracterizações históricas e critérios adicionais do núcleo; não equivalem a aprovação nem a cobertura integral de todos os ramos. O BDD foi complementado nesta reconstrução: não era um conjunto formal já presente no PDF da Entrega 1.')
    tabela(['Suíte / classe', 'Executados', 'Ignorados', 'Falhas/erros'],
           [(nome.split('.')[-1],execucoes,pulados,erros) for nome,execucoes,pulados,erros in linhas],[280,65,65,65])
    p('O teste gráfico percorre Valores, reserva compartilhada, cancelamento da exclusão, geração de mensalidades, conta/consumo/pagamento da sauna, ficha, resumo mensal e Administração, além do fluxo original de recebimento e estorno. As capturas mostram a aplicação efetiva, operada pela automação, e não telas geradas por IA.')

    h('6. Resultados e evidências de execução')
    p(f'Execução integral preservada em 02/12/2026, mvn -B clean test: {executados + ignorados} descobertos, {executados} executados/aprovados ({junit} JUnit + {bdd} BDD), {ignorados} ignorados e {falhas} falhas/erros. O BDD separado reexecuta os mesmos {bdd} casos e não é somado. As contagens são extraídas dos XML Surefire preservados. O auditor reexecutou a suíte em 03/12 e confirmou os mesmos totais, mas suas provas adicionais reproduziram os três defeitos [A2].')
    p('Evidências atuais: docs/validacao/2026-12-02-expansao/suite-completa e bdd, logs Maven, resultados.json e capturas da interface. A gravação de expansão é uma execução adicional do teste gráfico; não aumenta o total de casos distintos. Falhas intermediárias de associação de passos com datas e de preparação do CSS/skin do JavaFX foram corrigidas; os resultados finais acima são da execução posterior às correções.')
    p('A migração 003 foi aplicada após backup validado da base dante_squash. A cópia anterior fica fora do pacote, em .tools, pois contém dados locais. O relatório de migração identifica seu hash sem expor senhas. A documentação de fechamento distingue a validação do código, a integridade do ZIP e a composição do vídeo para não atribuir uma execução Maven a outro pacote.')
    p('Inicialização D-11: 23 testes aprovados, sem falhas/erros/ignorados, nas classes InicializacaoTest, DatabaseConnectionTest, DatabaseCheckTest e TelaLoaderTest. Oito verificações adicionais em cluster descartável cobrem instalação a partir do ZIP oficial, primeira preparação, reutilização do processo, ausência de registro interno, reinício com persistência, senha incorreta, ambiente parcial e conflito de porta [I].')
    p('A instalação portátil foi validada com o arquivo oficial já disponível e seu SHA-256; o download completo não foi repetido. A base existente foi conferida somente por leitura e preservada. As 23 execuções selecionadas pertencem à suíte já existente e não representam 23 novos testes distintos. Esta regeneração documental não implica nova execução integral de JUnit/BDD.')

    h('7. Dificuldades, decisões e limitações')
    p('As fontes combinam implementação parcial, descrições funcionais e comportamento legado. As decisões D-06/D-08 preservam dinheiro e histórico; a D-09 resolve políticas da expansão e explicita diferenças como intervalos sem sobreposição, rateio dos centavos e quatro aulas por mês. Pagamentos parciais são atribuídos em ordem de data/sequência para seguir a parcela original nas trilhas de saldo e decidir multas. Atraso é aferido pelo relógio injetado; cobranças já geradas preservam seus valores mesmo se os preços forem alterados.')
    p('Cobranças legadas sem vínculo verificável não recebem multa automática inferida. Dados pagos antigos sem trilha não viram entradas de caixa presumidas. Contas da sauna integralmente pagas têm bloqueio de edição/exclusão, mas contas legadas mistas apresentam a falha EF-01 abaixo. O estorno do cadastro comum continua restrito a recebimentos rastreados de clientes comuns.')
    h('7.1. Revisão independente e evoluções futuras')
    p('O parecer de 03/12/2026 permanece integralmente preservado, com veredito REPROVADO - necessita reajuste. Guilherme decidiu registrar os achados e adiar as correções, sem prazo definido (D-10). A mudança de planejamento não representa aprovação do auditor nem eliminação dos defeitos.')
    tabela(['Achado / prioridade', 'Comportamento reproduzido e correção futura'], [
        ('EF-01 - Alta', 'A migração pode reunir consumo pago e aberto em uma conta legada da sauna. A exclusão da conta pode remover ambos. Futuro: proteger cada consumo pago na transação e tratar recebimento/exclusão de conta mista.'),
        ('EF-02 - Média', 'Entrada de 30 com produto de 0,001 produz total de 30,001, impossível de quitar com recebimento/desconto em centavos. Futuro: política monetária uniforme no cálculo, persistência e interface, preservando preço unitário.'),
        ('EF-03 - Média', 'Gerar Ana sozinha por 200 e recriar a reserva com Ana e Bruno pode manter Ana em 200 e cobrar Bruno 100, também afetando multas. Futuro: congelar o grupo por competência ou definir identidade e vigência das alterações.'),
    ], [110,365])
    p('As provas de conta mista usam dados legados representáveis; não demonstram que o fluxo novo cria esse estado naturalmente. Permanecem lacunas de regressão para os três casos e uma etapa BDD de cancelamento que não exercita a ação; outro teste JavaFX efetivamente verifica cancelamento. Locks globais e propagação de opções JDBC/TLS ao backup são riscos inferidos, sem defeito de segurança/carga comprovado [A2].')
    p('Backup exige ferramentas PostgreSQL compatíveis, acesso ao arquivo e permissão para criar a base nova. Uma restauração que falhe pode deixar o destino novo criado para inspeção; ele não é apagado automaticamente. O arquivo contém dados do estabelecimento e deve ser guardado de forma protegida. Não foi acrescentado sistema de autenticação de operadores, que não estava especificado no escopo.')
    p('Os testes foram realizados nesta máquina e em extrações isoladas quando documentadas; isso não comprova execução em outro computador físico. Não se declara cobertura integral do catálogo ou de todos os caminhos. A conferência integral do código e a capacidade de explicá-lo pelos integrantes permanecem responsabilidade humana.')
    p('Organização atual: relatorio-tecnico.pdf e TrabalhoFinal.zip ficam na raiz. Os documentos Markdown foram reunidos em docs; docs/entrega2 e output foram removidas a pedido. HTML de apoio, imagens de revisão e metadados de empacotamento ficam em .tools, fora do Git. O vídeo demonstracao-guilherme.mp4 foi preservado localmente em .tools/arquivo-pessoal e é um material separado do ZIP de fontes. As antigas evidências de pacotes não devem ser atribuídas automaticamente ao ZIP regenerado.')

    h('8. Referências bibliográficas e documentais')
    for ref in [
        'Entrega 1: TRABALHO FINAL.pdf, 9 páginas; histórias do Dante, 24 páginas; enunciado o que nao pode faltar.pdf, 4 páginas. Todos preservados em docs/contexto IA.',
        'Legado: DaoEsquema, DaoPagamento, DaoConsumoSauna, DaoHorariosSquash, BoValores, BoSauna, BoMensalidade e DaoFluxoCaixa, preservados em src/dao e src/model.',
        'OpenJFX / Oracle. Application e JavaFX 21. https://docs.oracle.com/en/java/java-components/javafx/21/docs/javafx.graphics/javafx/application/Application.html',
        'PostgreSQL. Documentação versão 17: transações, pg_dump e pg_restore. https://www.postgresql.org/docs/17/',
        'JUnit Team. User Guide 5.11.4. https://docs.junit.org/5.11.4/user-guide/',
        'Cucumber JVM. JUnit Platform Engine 7.20.1. https://github.com/cucumber/cucumber-jvm/tree/v7.20.1/cucumber-junit-platform-engine',
        'ArchUnit. Documentação. https://www.archunit.org/ ; Apache Maven. Build lifecycle. https://maven.apache.org/guides/introduction/introduction-to-the-lifecycle.html',
    ]:p(ref)
    tabela(['ID','Fonte no repositório'],[
        ('AUT','docs/AUTORIA_E_USO_CODEX.md - atribuição confirmada por Guilherme e declaração de uso do NotebookLM.'),
        ('P01–P06','docs/prompts/01 a 06 — instruções de diagnóstico, planejamento, documentação, BDD e auditor independente.'),
        ('D','docs/DECISOES_ENTREGA_2.md - D-06, D-08, D-09, D-10 e D-11.'),
        ('PL / F','docs/PLANO_ISSUES_COMMITS.md e docs/auditorias/2026-12-02_FECHAMENTO_NUCLEO.md — histórico anterior.'),
        ('A / U / C','docs/auditorias/2026-12-02_REVISAO_AGENTE.md, REVISAO_USUARIO.md e REFATORACOES_AUDITORIA.md.'),
        ('E','docs/auditorias/2026-12-02_EXPANSAO_FUNCIONAL.md e docs/validacao/2026-12-02-expansao/README.md — fechamento atual.'),
        ('R','docs/CONTEXTO_PARA_RETOMADA.md — contexto e evolução.'),
        ('A2','docs/auditorias/2026-12-03_REVISAO_INDEPENDENTE_EXPANSAO.md - parecer reprovado e provas adicionais.'),
        ('I','docs/validacao/2026-12-03-inicializacao/README.md - 23 testes e oito verificações do inicializador.'),
    ],[65,410],compacta=True)
    corpo.append(PageBreak())
    h('Apêndice — Capturas reais dos módulos complementares')
    for nome,legenda in [('02-reserva-compartilhada.png','Reserva semanal compartilhada, com dia, quadra, horário, duração e participantes.'),
                         ('05-sauna-paga.png','Conta avulsa com entrada, produtos e pagamento confirmado, isolada das demais contas.')]:
        fonte=ROOT/'docs/validacao/2026-12-02-expansao/interface/expansao'/nome
        if fonte.is_file():
            imagem=Image(str(fonte),width=155*mm,height=155*mm*1000/1280)
            corpo.append(KeepTogether([imagem,Paragraph(escape(legenda),estilos['LegendaDante'])]))
            html.append('<figure><img src="../../docs/validacao/2026-12-02-expansao/interface/expansao/'+nome+'"><figcaption>'+escape(legenda)+'</figcaption></figure>')

    def rodape(canvas, doc):
        canvas.saveState()
        canvas.setStrokeColor(colors.HexColor('#d7e0ec'))
        canvas.line(20*mm, 16*mm, A4[0]-20*mm, 16*mm)
        canvas.setFont('Helvetica', 8)
        canvas.setFillColor(colors.HexColor('#526579'))
        canvas.drawString(20*mm, 11*mm, 'Dante Sauna & Squash | Entrega 2 | Revisão - ' + data)
        canvas.drawRightString(A4[0]-20*mm, 11*mm, str(doc.page))
        canvas.restoreState()

    pdf = destino
    doc = SimpleDocTemplate(str(pdf), pagesize=A4, rightMargin=20*mm, leftMargin=20*mm,
                            topMargin=19*mm, bottomMargin=23*mm,
                            title='Dante Sauna & Squash - Entrega 2 - Relatório de revisão',
                            author='Equipe do Trabalho Final, com apoio de ChatGPT / Codex')
    doc.build(corpo, onFirstPage=rodape, onLaterPages=rodape)
    estilo_html = '''body{font-family:Arial,sans-serif;max-width:950px;margin:50px auto;color:#233449;line-height:1.6}
    h1,h2{color:#14243a}h2{margin-top:32px}table{border-collapse:collapse;width:100%;font-size:14px}
    th,td{padding:12px;text-align:left;vertical-align:top;border-bottom:1px solid #d7e0ec}th{background:#e6edf6}
    img{max-width:100%}figcaption{font-size:13px;color:#526579}@media print{body{margin:0;max-width:none}}
    '''
    (auxiliares / 'relatorio-tecnico.html').write_text(
        '<!doctype html><html lang="pt-BR"><meta charset="utf-8"><title>Entrega 2 - relatório de revisão</title>'
        + '<style>' + estilo_html + '</style><body>' + '\n'.join(html) + '</body></html>', encoding='utf-8')
    import pymupdf
    render = auxiliares / 'paginas'
    render.mkdir(parents=True, exist_ok=True)
    with pymupdf.open(pdf) as documento:
        for i, pagina in enumerate(documento):
            pagina.get_pixmap(matrix=pymupdf.Matrix(1.25, 1.25)).save(render / f'pagina-{i+1:02d}.png')
        print(f'PDF gerado e renderizado: {len(documento)} páginas; {executados} executados, {falhas} falhas/erros.')
    return pdf

if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('--evidencias', default='docs/validacao/2026-12-02-expansao/suite-completa')
    parser.add_argument('--destino', default='relatorio-tecnico.pdf')
    args = parser.parse_args()
    gerar(ROOT / args.evidencias, ROOT / args.destino)
