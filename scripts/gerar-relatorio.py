"""Gera o relatório de revisão e renderiza suas páginas a partir de evidências preservadas.

Dependências opcionais: reportlab e pymupdf. Não são dependências da aplicação.
"""
from pathlib import Path
import argparse
from datetime import datetime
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
    data = datetime.now().strftime('%d/%m/%Y')
    destino.mkdir(parents=True, exist_ok=True)
    estilos = getSampleStyleSheet()
    estilos.add(ParagraphStyle('CorpoDante', fontName='Helvetica', fontSize=10, leading=15,
                               spaceAfter=9, textColor=colors.HexColor('#233449')))
    estilos.add(ParagraphStyle('TituloDante', fontName='Helvetica-Bold', fontSize=25,
                               leading=30, textColor=colors.HexColor('#14243a'), spaceAfter=16))
    estilos.add(ParagraphStyle('SecaoDante', fontName='Helvetica-Bold', fontSize=15,
                               leading=20, textColor=colors.HexColor('#14243a'), spaceBefore=15,
                               spaceAfter=10, keepWithNext=True))
    estilos.add(ParagraphStyle('CelulaDante', fontName='Helvetica', fontSize=8.4,
                               leading=11.5, textColor=colors.HexColor('#233449')))
    estilos.add(ParagraphStyle('LegendaDante', fontName='Helvetica', fontSize=8,
                               leading=11, textColor=colors.HexColor('#526579'), spaceAfter=10))
    corpo, html = [], []

    def p(texto):
        corpo.append(Paragraph(escape(texto), estilos['CorpoDante']))
        html.append('<p>' + escape(texto) + '</p>')

    def h(texto):
        corpo.append(Paragraph(escape(texto), estilos['SecaoDante']))
        html.append('<h2>' + escape(texto) + '</h2>')

    def tabela(cabecalho, dados, larguras):
        conteudo = [[Paragraph(escape(str(c)), estilos['CelulaDante']) for c in linha]
                    for linha in [cabecalho, *dados]]
        tab = Table(conteudo, colWidths=larguras, repeatRows=1, hAlign='LEFT')
        tab.setStyle(TableStyle([
            ('BACKGROUND', (0, 0), (-1, 0), colors.HexColor('#e6edf6')),
            ('ROWBACKGROUNDS', (0, 1), (-1, -1), [colors.white, colors.HexColor('#f6f8fb')]),
            ('VALIGN', (0, 0), (-1, -1), 'TOP'), ('LEFTPADDING', (0, 0), (-1, -1), 8),
            ('RIGHTPADDING', (0, 0), (-1, -1), 8), ('TOPPADDING', (0, 0), (-1, -1), 8),
            ('BOTTOMPADDING', (0, 0), (-1, -1), 8),
            ('LINEBELOW', (0, 0), (-1, 0), 0.7, colors.HexColor('#bdcce0')),
        ]))
        corpo.extend([tab, Spacer(1, 10)])
        html.append('<table><thead><tr>' + ''.join('<th>'+escape(str(c))+'</th>' for c in cabecalho)
                    + '</tr></thead><tbody>' + ''.join('<tr>'+''.join('<td>'+escape(str(c))+'</td>'
                    for c in linha)+'</tr>' for linha in dados) + '</tbody></table>')

    corpo.extend([Spacer(1, 22*mm), Paragraph('DANTE<br/>SAUNA &amp; SQUASH', estilos['TituloDante']),
                  Paragraph('Trabalho Final - Entrega 2', estilos['Heading2']), Spacer(1, 8*mm)])
    html.append('<h1>Dante Sauna &amp; Squash</h1><h2>Trabalho Final - Entrega 2</h2>')
    p('Relatório técnico de implementação - versão para revisão')
    p('Universidade de Caxias do Sul | Teste de Software')
    p('Equipe identificada na Entrega 1: Gabriela Procopio e Guilherme Barea.')
    p('Emissão: ' + data + '. Esta versão documenta somente o estado comprovado pelas evidências indicadas.')
    tabela(['Resultado verificado', 'Limite atual'], [
        (f'{executados} testes e casos executados; {falhas} falhas/erros.',
         f'{ignorados} casos BDD fora do filtro; módulos de continuidade não migrados.'),
        ('Aplicação JavaFX e PostgreSQL reais; gravação local de revisão.',
         'Migração parcial; revisão de autoria pelos integrantes necessária.'),
    ], [235, 240])
    p('Aprovação automática dos testes não equivale a aprovação da atividade ou revisão de autoria pelos integrantes. '
      'Os integrantes devem conferir as soluções e compreender as decisões antes da apresentação.')
    corpo.append(PageBreak())

    h('1. Metodologia de reconstrução')
    p('A reconstrução parte do relatório da Entrega 1 e das histórias do sistema original, confrontados com '
      'o código Swing de referência. A Entrega 1 descreve Clientes, Produtos, Consumos e Pagamentos como '
      'núcleo reconstruído e enumera os demais módulos como continuidade. O enunciado atual orienta '
      'preservação das regras, testes executáveis e justificativa das alterações.')
    p('O processo adotado inclui leitura das fontes, identificação de divergências, especificação de '
      'comportamentos, reprodução de falhas, correção, execução de testes e preservação de XML, logs e '
      'capturas. Os 12 arquivos Gherkin posteriores à Entrega 1 são uma complementação metodológica; '
      'não são apresentados como cenários que já existiam naquela entrega.')
    p('A implementação usa JavaFX/FXML/CSS na interface, modelos de dados, serviços e repositórios JDBC. '
      'A composição é feita por DanteApp, Inicializacao e TelaLoader. O legado permanece como fonte '
      'de consulta em src/dao, src/gui e src/model e não integra a compilação Maven da reconstrução.')

    h('2. Ferramentas e uso de Inteligência Artificial')
    tabela(['Ferramenta', 'Uso efetivo'], [
        ('ChatGPT / Codex', 'Apoio à leitura, diagnóstico, código Java/FXML/SQL, testes, scripts, documentação e revisão de evidências.'),
        ('Java / JavaFX / Maven', 'JDK 25.0.4 local, compilação release 21; JavaFX 21.0.11; Maven 3.9.16.'),
        ('PostgreSQL / JDBC', 'PostgreSQL 17.12 local; driver 42.7.4; bases dante_squash e dante_squash_test separadas.'),
        ('JUnit / Cucumber / ArchUnit', 'JUnit 5.11.4, Cucumber 7.20.1 e ArchUnit 1.3.0 para testes técnicos, aceitação e dependências.'),
        ('FFmpeg / Python', 'Gravação local da janela de revisão; geração e conferência deste relatório. Sem geração artificial das telas.'),
        ('Git', 'Histórico e revisão local; sem push ou publicação nesta preparação.'),
    ], [135, 340])
    p('A ferramenta de IA executou as verificações registradas. A responsabilidade acadêmica, a revisão '
      'do código e a capacidade de explicar as soluções permanecem com os integrantes. Não foi presumida '
      'uma revisão humana que não esteja documentada. SonarQube, Mockito e JaCoCo não foram utilizados '
      'nesta etapa e não são listados como evidência de qualidade ou cobertura.')

    h('3. Melhorias implementadas e justificativas')
    tabela(['Mudança', 'Motivo e evidência'], [
        ('Composição e navegação centralizadas', 'Redução de duplicação; dependências fornecidas ao carregar os quatro módulos; testes de FXML e navegação.'),
        ('Prontidão do banco', 'Verificação de dez tabelas, colunas e registros internos. Falta de esquema não é tratada como conexão válida.'),
        ('Recebimento e estorno transacionais', 'Pagamento, quitação, desconto e saldo são atômicos. Estorno preserva pagamento, motivo e snapshots, reabre consumos e remove ajustes ativos. Rollback e concorrência testados.'),
        ('Preservação dos consumos', 'A história do legado proíbe edição e exclusão de pagos. Dez falhas foram reproduzidas antes de corrigir repositório e interface.'),
        ('Valor unitário e total parcial', 'O legado calcula sum(valor * quantidade). A tela calcula e exibe o total sem reinterpretar os dados como valor total armazenado.'),
        ('Métodos estáticos próprios', 'Retirada do main e dos auxiliares estáticos próprios dos testes; lançamento JavaFX real conferido; regra ArchUnit sobre produção.'),
        ('Banco e execução reproduzíveis', 'Esquema compartilhado e scripts que não sobrescrevem bases existentes; credenciais fora dos artefatos versionáveis.'),
    ], [150, 325])

    h('4. Requisitos implementados e rastreabilidade')
    tabela(['História / requisito local', 'Implementação e comprovação', 'Situação'], [
        ('US-01 / RN-01 e RN-02', 'ClienteService/ClienteRepository; validação de nome; vínculos; 11 casos BDD; testes de repositório e interface.', 'Implementado no núcleo'),
        ('US-02 / Produtos', 'ProdutoService/ProdutoRepository; campos, limites, decimais e vínculo com consumo; 23 casos BDD.', 'Implementado; política completa de produtos internos pendente'),
        ('US-03 / Consumos', 'Registro, consulta, total parcial, imutabilidade manual e exclusão somente de não pagos; 11 casos BDD e fluxo de interface.', 'Correções verificadas'),
        ('US-04 / Pagamentos', 'Recebimento integral/parcial, desconto, saldo, estorno, rollback e concorrência; 12 casos BDD e fluxo gráfico real.', 'Núcleo implementado'),
        ('US-05 / Inicialização', 'Configuração, conexão, esquema, dados internos e navegação; DatabaseCheckTest, InicializacaoTest e TelaLoaderTest.', 'Núcleo verificado'),
        ('US-06 a US-11', 'Valores, Sauna, Reservas, Mensalidades, Relatórios e Administração presentes no catálogo de evolução.', 'Não migrados integralmente'),
    ], [110, 265, 100])
    p('O catálogo amplo não equivale a funcionalidades entregues. A indisponibilidade dos módulos '
      'restantes é apresentada explicitamente pelo menu. Não se declara migração integral do legado.')
    p('A decisão D-06 registra uma evolução aprovada pelo usuário: substituir a edição/exclusão isolada de pagamentos por estorno transacional. O histórico original é preservado, exige-se motivo e os recebimentos são revertidos na ordem inversa de confirmação, mesmo com data retroativa. Recebimento mais desconto acima da dívida é rejeitado sem alterar dados. A Entrega 1 não definia esta operação; a mudança permite corrigir recebimentos sem deixar quitações inconsistentes. Registros antigos sem trilha não recebem estorno automático inferido.')

    h('5. Testes automatizados e BDD')
    tabela(['Categoria exigida', 'Dados, condição e resultado esperado'], [
        ('Fluxo principal', 'Cliente e produto; duas unidades a R$ 12,50 geram dívida de R$ 25,00. Receber R$ 20,00 com desconto de R$ 5,00 zera a dívida. Cancelamentos não alteram dados. Estorno confirmado preserva o pagamento e restaura R$ 25,00.'),
        ('Banco de dados', 'Cadastros, consultas, atualizações permitidas, exclusões, chaves e vínculos no PostgreSQL. Esquemas isolados testam ausência de tabela, coluna e produto interno.'),
        ('Arquitetura', 'Bytecode de produção inspecionado por ArchUnit: modelos sem dependência de UI/JDBC, repositórios sem UI/serviços, serviços sem UI e sem métodos estáticos próprios não sintéticos.'),
        ('Interface gráfica', 'JavaFX/FXML reais, navegação, bloqueios, cálculo parcial e limpeza. Cinco testes usam substituto JDBC; um fluxo completo usa PostgreSQL real.'),
        ('BDD', f'{bdd} casos executáveis associados a US-01/02/03/04. Passos chamam serviços, repositórios e conversão do formulário reais; fixtures são limpas ao final.'),
    ], [100, 375])
    p('O runner seleciona explicitamente @automatizado. Os casos excluídos não são considerados '
      'aprovados, nem substituídos por passos que retornam o resultado esperado sem exercitar o sistema.')

    h('6. Resultados e evidências')
    tabela(['Grupo', 'Executados', 'Falhas/erros'], [
        ('JUnit (incluindo interface, banco e arquitetura)', junit, sum(l[3] for l in linhas if 'RunCucumberTest' not in l[0])),
        ('Cucumber BDD', bdd, sum(l[3] for l in linhas if 'RunCucumberTest' in l[0])),
        ('Total efetivamente executado', executados, falhas),
        ('Casos BDD excluídos pelo filtro', ignorados, 'Não executados'),
    ], [315, 80, 80])
    p('Fonte dos totais: ' + evidencias.relative_to(ROOT).as_posix() + '/TEST-*.xml. '
      'O log Maven e os relatórios Cucumber estão na mesma pasta. A execução com 279 itens '
      'descobertos da etapa anterior foi ampliada; nesta versão são '
      + str(executados + ignorados) + ' descobertos, dos quais ' + str(ignorados) + ' ignorados. '
      'Somente os efetivamente executados integram o total de aprovações.')
    p('A etapa de consumos preserva antes/depois em docs/validacao/2026-11-26-consumos: dez falhas reproduzidas antes da correção e aprovação posterior. O fluxo financeiro gravado está em docs/validacao/2026-11-26-fluxo-completo. A demonstração local combina a aplicação real e as execuções reais de Maven/JUnit/Cucumber, com contextualização e melhorias em cartões de texto, sem áudio. As gravações não substituem os XML e logs.')

    h('7. Dificuldades, limitações e pendências')
    p('O ambiente inicialmente não tinha PostgreSQL. Foi preparada uma instância portátil local '
      'com autenticação e bases separadas. Caminhos relativos resolveram uma falha de partida '
      'do servidor no Windows. O wrapper PowerShell foi ajustado para respeitar o código de '
      'saída do Maven diante de avisos JavaFX em stderr.')
    p('O legado esclarece preço unitário, desconto como lançamento negativo e saldo parcial como novo consumo em aberto. As políticas de excedente e estorno foram confirmadas pelo usuário e implementadas na interface e nos serviços. Testes verificam falha antes do commit, recebimentos concorrentes, estorno duplicado, ordem de confirmação, trilha divergente ou incompleta e isolamento entre clientes. A trilha requer a migração SQL 001 em bases existentes; bases novas já a incluem.')
    p('O conjunto não cobre todos os módulos ou todos os ramos do código. Há casos propostos e '
      'regras pendentes no catálogo. A prontidão não inventa preços de sauna/squash. A restrição '
      'a métodos estáticos trata métodos próprios de produção, distinguindo chamadas a APIs '
      'da plataforma e métodos sintéticos de lambdas.')
    p('O empacotador verifica conteúdo, CRC e manifesto SHA-256 por arquivo e permite extração em pasta nova. Evidências de ensaios são mantidas separadamente para identificar exatamente o ZIP testado, sem circularidade de hashes. Extração nesta máquina não equivale a teste em outro computador físico. A revisão pelos integrantes permanece necessária. Materiais não foram publicados nem enviados a plataformas de vídeo.')

    corpo.append(PageBreak())
    h('8. Referências')
    referencias = [
        'Entrega 1: TRABALHO FINAL.pdf, 9 páginas, preservado em docs/contexto IA.',
        'Histórias sistema Dante Sauna e Squash, 24 páginas, preservadas em docs/contexto IA.',
        'Enunciado da Entrega 2: o que nao pode faltar.pdf, 4 páginas, preservado em docs/contexto IA.',
        'Código legado: DaoEsquema, DaoConsumo, DaoPagamento, BoConsumo, BoPagamento e CoConsumo.',
        'OpenJFX / Oracle. Application, JavaFX 21. https://docs.oracle.com/en/java/java-components/javafx/21/docs/javafx.graphics/javafx/application/Application.html',
        'Cucumber. JUnit Platform Engine, versão 7.20.1. https://github.com/cucumber/cucumber-jvm/tree/v7.20.1/cucumber-junit-platform-engine',
        'ArchUnit. Documentação e biblioteca. https://www.archunit.org/',
        'PostgreSQL. Documentação. https://www.postgresql.org/docs/17/',
        'Apache Maven. Build lifecycle. https://maven.apache.org/guides/introduction/introduction-to-the-lifecycle.html',
        'JUnit Team. User Guide, 5.11.4. https://docs.junit.org/5.11.4/user-guide/',
    ]
    for ref in referencias: p(ref)

    corpo.append(PageBreak())
    h('Apêndice - Evidências visuais do fluxo')
    for nome, legenda in [
        ('06-recebimento-confirmado.png', 'Recebimento de R$ 20,00 e desconto de R$ 5,00: dívida quitada na aplicação real.'),
        ('07-estorno-confirmado.png', 'Pagamento preservado como estornado; dívida restaurada e motivo registrado.'),
    ]:
        fonte = ROOT / 'docs/validacao/2026-11-26-fluxo-completo' / nome
        if fonte.is_file():
            imagem = Image(str(fonte), width=155*mm, height=155*mm*900/1100)
            corpo.append(KeepTogether([imagem, Paragraph(escape(legenda), estilos['LegendaDante'])]))
            html.append('<figure><img src="../../docs/validacao/2026-11-26-fluxo-completo/' + nome
                        + '"><figcaption>' + escape(legenda) + '</figcaption></figure>')

    def rodape(canvas, doc):
        canvas.saveState()
        canvas.setStrokeColor(colors.HexColor('#d7e0ec'))
        canvas.line(20*mm, 16*mm, A4[0]-20*mm, 16*mm)
        canvas.setFont('Helvetica', 8)
        canvas.setFillColor(colors.HexColor('#526579'))
        canvas.drawString(20*mm, 11*mm, 'Dante Sauna & Squash | Entrega 2 | Revisão - ' + data)
        canvas.drawRightString(A4[0]-20*mm, 11*mm, str(doc.page))
        canvas.restoreState()

    pdf = destino / 'relatorio-tecnico-revisao.pdf'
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
    (destino / 'relatorio-tecnico-revisao.html').write_text(
        '<!doctype html><html lang="pt-BR"><meta charset="utf-8"><title>Entrega 2 - relatório de revisão</title>'
        + '<style>' + estilo_html + '</style><body>' + '\n'.join(html) + '</body></html>', encoding='utf-8')
    import pymupdf
    render = ROOT / '.tools/revisao-relatorio'
    render.mkdir(parents=True, exist_ok=True)
    with pymupdf.open(pdf) as documento:
        for i, pagina in enumerate(documento):
            pagina.get_pixmap(matrix=pymupdf.Matrix(1.25, 1.25)).save(render / f'pagina-{i+1:02d}.png')
        print(f'PDF gerado e renderizado: {len(documento)} páginas; {executados} executados, {falhas} falhas/erros.')
    return pdf

if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('--evidencias', default='docs/validacao/2026-11-26-validacao-final/suite-completa')
    parser.add_argument('--destino', default='output/pdf')
    args = parser.parse_args()
    gerar(ROOT / args.evidencias, ROOT / args.destino)
