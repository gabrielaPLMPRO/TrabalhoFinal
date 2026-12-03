"""Gera a composição editável; renderização é feita pelo CLI HyperFrames."""
import html
import json
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
PROJECT = ROOT / 'docs/entrega2/video/hyperframes'
script = json.loads((PROJECT.parent / 'roteiro-narracao.json').read_text(encoding='utf-8'))
speech = json.loads((PROJECT / 'narracao-heygen.json').read_text(encoding='utf-8'))
words = speech['original_words']
cursor = 0
for part in script:
    tokens = part['texto'].split()
    normalize = lambda x: re.sub(r'\W', '', x).casefold()
    assert [normalize(w) for w in tokens] == [normalize(w['text']) for w in words[cursor:cursor+len(tokens)]]
    part['start'] = words[cursor]['start_time'] if cursor else 0
    cursor += len(tokens)
assert cursor == len(words)
duration = round(speech['duration'] + 1.5, 3)
starts = {p['id']:p['start'] for p in script}
sections = []

def scene(id, start, title, content, kind='cards'):
    sections.append((id,start))
    return f'<section id="{id}" class="scene {kind}"><div class="scene-content"><div class="eyebrow">DANTE / ENTREGA 2</div><h1>{title}</h1>{content}</div></section>'

def cards(items):
    return '<div class="grid">' + ''.join(f'<article><span class="number">{i+1:02}</span><h2>{a}</h2><p>{b}</p></article>' for i,(a,b) in enumerate(items)) + '</div>'

scenes = []
scenes.append(scene('contexto',0,'Do legado ao núcleo reconstruído',
    '<p class="lead">Gestão de clientes, produtos, consumos e pagamentos.</p>' +
    cards([('JavaFX','Interface reconstruída em Java/FXML.'),('PostgreSQL','Dados persistidos em banco relacional.'),('Entrega 1 → Entrega 2','Núcleo implementado e validado.')]) +
    '<p class="note">Equipe: Gabriela Procopio e Guilherme Barea. Implementação ampliada: histórias US01–US11.</p>'))
scenes.append(scene('requisitos',starts['requisitos'],'Requisitos demonstrados no fluxo',cards([
    ('US01 · Clientes','Cadastrar e consultar o cliente que receberá os lançamentos.'),
    ('US02 · Produtos','Cadastrar descrição, unidade e preço do produto.'),
    ('US03 · Consumos','Vincular produto, quantidade e valor ao cliente.'),
    ('US04 · Pagamentos','Receber, quitar e consultar a dívida resultante.')]) +
    '<p class="note">Valores, Sauna, Reservas, Mensalidades/Multas, Relatórios e Administração complementam o núcleo. A seguir: aplicação real em base exclusiva de testes.</p>'))

app_start = starts['aplicacao'] - .1
app_end = starts['evolucao']
scenes.append(scene('aplicacao',app_start,'Fluxo real do sistema',
    '<div class="app-layout"><div class="media-box"><video id="app-video" class="clip" '
    f'data-start="{app_start}" data-duration="{app_end-app_start:.3f}" data-media-start="1.3" data-track-index="1" '
    'src="assets/aplicacao.mp4" muted playsinline></video></div>'
    '<aside><span class="badge">CAPTURA REAL · RECORTES A 1×</span><h2>Do cadastro ao estorno</h2>'
    '<p>Cliente → produto → consumo → pagamento</p><div class="calculation">2 × R$ 12,50 = R$ 25,00</div>'
    '<p>Recebimento: R$ 20,00<br/>Desconto: R$ 5,00</p><div class="calculation">Dívida quitada: R$ 0,00</div>'
    '<p>Estorno com motivo:<br/>dívida restaurada em R$ 25,00 e histórico preservado.</p>'
    '<small>Fluxo executado por TelaLoaderTest, com os controladores reais.</small></aside></div>','footage'))

evo_start=starts['evolucao']
evo_hold=evo_start+20.2
scenes.append(scene('evolucao',evo_start,'Módulos complementares em funcionamento',
    '<div class="app-layout"><div class="media-box">'
    f'<video id="evolucao-video" class="clip" data-start="{evo_start}" data-duration="20.2" data-media-start="0" data-track-index="1" src="assets/evolucao.mp4" muted playsinline></video>'
    f'<img id="evolucao-final" class="clip" data-start="{evo_hold}" data-duration="{starts["testes"]-evo_hold:.3f}" data-track-index="1" src="assets/evolucao-final.png"/>'
    '</div><aside><span class="badge">GRAVAÇÃO E CAPTURA REAIS</span><h2>Do preço à recuperação</h2>'
    '<p>Valores: preços e vencimentos</p><p>Reservas: participantes e intervalos</p><p>Mensalidades: rateio e multas</p>'
    '<p>Sauna: conta, consumo e pagamento</p><p>Relatórios: ficha, caixa e mês</p><p>Administração: backup e restauração</p>'
    '<small>Quadro final mantido para leitura. Recuperação efetiva também validada pelo BDD.</small></aside></div>','footage'))

tests_start=starts['testes']
bdd_start=starts['bdd']
cut=tests_start+12
scenes.append(scene('testes',tests_start,'Testes automatizados: execução e resultado',
    '<div class="test-layout"><div class="media-box">'
    f'<video id="test-init" class="clip" data-start="{tests_start}" data-duration="12" data-media-start="1.5" data-track-index="1" src="assets/testes-bdd.mp4" muted playsinline></video>'
    f'<video id="test-result" class="clip" data-start="{cut}" data-duration="{bdd_start-cut:.3f}" data-media-start="107" data-track-index="1" src="assets/testes-bdd.mp4" muted playsinline></video>'
    '</div><aside><span class="badge">GRAVAÇÃO REAL · RECORTES</span><div class="stat">205</div><h2>aprovados</h2>'
    '<p>99 JUnit + 106 BDD</p><p>0 falhas e 0 erros</p><p class="muted">331 descobertos<br/>126 ignorados pelo filtro</p>'
    '<code>mvn -B clean test</code><small>Resultado conferido nos 21 XML Surefire desta execução.</small></aside></div>','footage'))

scenes.append(scene('bdd',bdd_start,'BDD: Dado, Quando e Então em execução',
    '<div class="test-layout"><div class="media-box">'
    f'<video id="bdd-run" class="clip" data-start="{bdd_start}" data-duration="{starts["melhorias"]-bdd_start:.3f}" data-media-start="{202.4-(starts["melhorias"]-bdd_start):.3f}" data-track-index="1" src="assets/testes-bdd.mp4" muted playsinline></video>'
    '</div><aside><span class="badge">GRAVAÇÃO REAL · RECORTE</span><div class="stat">106</div><h2>cenários aprovados</h2>'
    '<p>Histórias US01–US11</p><p>Incluem os 46 cenários dos módulos complementares.</p>'
    '<code>mvn -B -Dtest=RunCucumberTest test</code><small>Os 106 já integram os 205 da suíte completa. Não somar novamente.</small></aside></div>','footage'))

arch_start=starts['melhorias']
money_start=next(w['start_time'] for w in words if w['text']=='BigDecimal')
scenes.append(scene('arquitetura',arch_start,'Melhorias no código e na consistência',cards([
    ('Responsabilidades claras','Interface → controladores → serviços → repositórios JDBC.'),
    ('Transações financeiras','Recebimento e estorno confirmam todos os efeitos juntos.'),
    ('Rollback em falha','Uma operação incompleta não deixa quitação parcial gravada.')])+
    '<p class="note">Navegação centralizada e dependências fornecidas pelo ponto de composição.</p>'))
scenes.append(scene('financeiro',money_start,'Precisão, proteção e rastreabilidade',cards([
    ('BigDecimal + numeric','Valores decimais, migração validada e centavos preservados.'),
    ('Cadastros protegidos','Criação separada de edição; produtos internos não podem ser excluídos.'),
    ('Estorno rastreável','Motivo, instante e efeitos preservados; ordem inversa de confirmação.'),
    ('Excedente rejeitado','Recebimento + desconto não podem ultrapassar a dívida.')])+
    '<p class="note">Desconto e saldo parcial já existiam no legado. O estorno rastreável e as proteções são evoluções da reconstrução.</p>'))
scenes.append(scene('autoria',starts['autoria'],'Condução humana e materiais da entrega',cards([
    ('Guilherme Barea','Prompts, contexto, decisões, solicitação da auditoria e avaliação das correções.'),
    ('Codex + NotebookLM','Código e validação com Codex; prompts especializados com apoio do acervo de artigos no NotebookLM.'),
    ('Materiais verificáveis','Código, README, testes, BDD, relatório técnico e evidências no repositório.')])+
    '<p class="note">Narração: HeyGen · Montagem: HyperFrames · Aplicação e testes: gravações reais de 02/12/2026.</p>'))

# Legendas por grupos de palavras, usando os tempos retornados pelo HeyGen.
captions=[]
group=[]
for w in words:
    group.append(w)
    if len(group)>=11 or (len(group)>=5 and w['text'][-1:] in '.?!;:'):
        captions.append(group);group=[]
if group: captions.append(group)
caption_html=[]
srt=[]
def srt_time(t):
    ms=round(t*1000); h,ms=divmod(ms,3600000);m,ms=divmod(ms,60000);s,ms=divmod(ms,1000)
    return f'{h:02}:{m:02}:{s:02},{ms:03}'
for i,g in enumerate(captions):
    start=g[0]['start_time'];end=g[-1]['end_time']+.10
    if i+1<len(captions):end=min(end,captions[i+1][0]['start_time'])
    text=' '.join(w['text'] for w in g)
    caption_html.append(f'<div id="cap-{i}" class="caption clip" data-start="{start}" data-duration="{end-start:.3f}" data-track-index="5">{html.escape(text)}</div>')
    srt.append(f'{i+1}\n{srt_time(start)} --> {srt_time(end)}\n{text}\n')

css='''*{box-sizing:border-box}body{margin:0;width:1920px;height:1080px;overflow:hidden;background:#14243a;color:white;font-family:"Segoe UI",sans-serif}
.scene{position:absolute;inset:0;background:#14243a;opacity:0}.scene:first-child{opacity:1}.scene-content{width:100%;height:100%;padding:55px 64px 105px;display:flex;flex-direction:column;gap:28px}
.eyebrow{font:24px Consolas,monospace;color:#b8c9df;letter-spacing:.12em}h1{font-size:64px;line-height:1.12;letter-spacing:-.035em;margin:0;font-weight:800}h2{font-size:34px;margin:0 0 16px;line-height:1.2}p{font-size:29px;line-height:1.45;margin:0}.lead{font-size:37px;color:#b8c9df}.grid{display:grid;grid-template-columns:repeat(2,1fr);gap:24px;margin-top:22px}.grid:has(article:nth-child(3):last-child){grid-template-columns:repeat(3,1fr)}article{padding:32px;background:#243c59;border-top:3px solid #b8c9df;min-height:240px}article p{color:#e6edf6}.number{font:28px Consolas,monospace;display:block;color:#8fe3b0;margin-bottom:22px}.note{font-size:27px;color:#b8c9df;margin-top:18px;max-width:1660px}
.footage .scene-content{padding:30px 48px 98px;gap:14px}.footage h1{font-size:48px}.footage .eyebrow{font-size:20px}.app-layout,.test-layout{display:flex;gap:54px;flex:1;min-height:0;align-items:center}.media-box{position:relative;flex:none;background:#0d1929;border:1px solid #b8c9df}.app-layout .media-box{width:1015px;height:830px}.test-layout .media-box{width:1300px;height:824px}.media-box video{position:absolute;inset:0;width:100%;height:100%;object-fit:contain}aside{flex:1;display:flex;flex-direction:column;gap:26px;min-width:0}aside h2{font-size:40px;margin:0}aside p{font-size:28px}aside small{font-size:23px;color:#b8c9df;line-height:1.4}.badge{font:21px Consolas,monospace;color:#8fe3b0}.calculation{padding:16px;background:#243c59;font:29px Consolas,monospace}.stat{font:800 108px "Segoe UI",sans-serif;color:#8fe3b0;line-height:1}.muted{color:#b8c9df}code{font:23px Consolas,monospace;background:#243c59;padding:16px;overflow-wrap:anywhere;line-height:1.45}
.caption{position:absolute;left:90px;bottom:18px;width:1740px;padding:10px 22px;background:#0d1929;text-align:center;font-size:30px;line-height:1.2;color:white;z-index:90}.progress{position:absolute;bottom:0;left:0;height:5px;width:1920px;background:#8fe3b0;transform-origin:left;z-index:100}
'''
css=css.replace('.media-box video{','.media-box video,.media-box img{')
animations=[]
css=css.replace('font-size:27px','font-size:28px').replace('font-size:20px','font-size:28px').replace('font-size:23px','font-size:28px').replace('font:21px','font:28px').replace('font:23px','font:28px').replace('font:24px','font:28px')
for i,(id,start) in enumerate(sections):
    if i:
        animations.append(f'tl.to("#{id}",{{opacity:1,duration:.5,ease:"sine.inOut"}},{start:.3f});')
        animations.append(f'tl.set("#{sections[i-1][0]}",{{opacity:0}},{start+.5:.3f});')
    animations.append(f'tl.from("#{id} .eyebrow",{{opacity:0,x:-16,duration:.4,ease:"power2.out"}},{start+.15:.3f});')
    animations.append(f'tl.from("#{id} h1",{{opacity:0,y:22,duration:.6,ease:"power3.out"}},{start+.22:.3f});')
    animations.append(f'tl.from("#{id} article, #{id} .lead, #{id} .note, #{id} .media-box, #{id} aside",{{opacity:0,y:15,duration:.6,stagger:.1,ease:"sine.out"}},{start+.3:.3f});')
animations.append(f'tl.from(".progress",{{scaleX:0,duration:{duration},ease:"none"}},0);')
document=f'''<!doctype html><html lang="pt-BR"><head><meta charset="UTF-8"><meta name="viewport" content="width=1920,height=1080"><script src="assets/gsap.min.js"></script><style>{css}</style></head><body>
<main id="film" data-composition-id="dante-entrega2" data-start="0" data-duration="{duration}" data-width="1920" data-height="1080" data-fps="24">
{''.join(scenes)}
<audio id="narracao" data-start="0" data-duration="{speech['duration']}" data-track-index="4" src="assets/narracao.wav" data-volume="1"></audio>
{''.join(caption_html)}<div class="progress"></div></main>
<script>window.__timelines=window.__timelines||{{}};const tl=gsap.timeline({{paused:true}});{''.join(animations)}window.__timelines['dante-entrega2']=tl;</script></body></html>'''
(PROJECT/'index.html').write_text(document,encoding='utf-8')
(ROOT/'output/entrega2/demonstracao-entrega2.srt').write_text('\n'.join(srt),encoding='utf-8')
(PROJECT/'capitulos.json').write_text(json.dumps({'duration':duration,'sections':sections,'speech_sections':script},ensure_ascii=False,indent=2),encoding='utf-8')
print('Composição gerada:',duration,'segundos;',len(captions),'legendas com tempos HeyGen.')
