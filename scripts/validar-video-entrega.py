"""Confere o MP4 final, decodifica-o e registra procedência e requisitos."""
import argparse
import hashlib
import json
from pathlib import Path
import subprocess
import xml.etree.ElementTree as ET

ROOT=Path(__file__).resolve().parents[1]

def sha(path):
    h=hashlib.sha256()
    with path.open('rb') as file:
        for chunk in iter(lambda:file.read(1024*1024),b''):
            h.update(chunk)
    return h.hexdigest()

def executar(ffmpeg,ffprobe):
    video=ROOT/'output/entrega2/demonstracao-entrega2.mp4'
    projeto=ROOT/'docs/entrega2/video/hyperframes'
    evidencia=ROOT/'docs/validacao/2026-12-02-expansao'
    capitulos=json.loads((projeto/'capitulos.json').read_text(encoding='utf-8'))
    narracao=json.loads((projeto/'narracao-heygen.json').read_text(encoding='utf-8'))
    dados=json.loads(subprocess.check_output([ffprobe,'-v','quiet','-show_format','-show_streams','-of','json',str(video)],text=True,encoding='utf-8'))
    v=next(x for x in dados['streams'] if x['codec_type']=='video')
    a=next(x for x in dados['streams'] if x['codec_type']=='audio')
    assert (v['width'],v['height'])==(1920,1080)
    assert v['codec_name']=='h264' and a['codec_name']=='aac'
    assert abs(float(dados['format']['duration'])-capitulos['duration'])<0.1
    verificador=subprocess.run([ffmpeg,'-hide_banner','-v','error','-i',str(video),'-f','null','-'],capture_output=True,text=True,encoding='utf-8',errors='replace')
    assert verificador.returncode==0 and not verificador.stderr.strip(),verificador.stderr
    resultados=json.loads((evidencia/'resultados.json').read_text(encoding='utf-8'))
    assert resultados[0]['executados']==205 and resultados[1]['executados']==106
    assert all(x['falhas_erros']==0 for x in resultados)
    reports=list((evidencia/'suite-completa').glob('TEST-*.xml'))
    assert len(reports)==21
    fluxo=ET.parse(evidencia/'suite-completa/TEST-br.ucs.dante.ui.TelaLoaderTest.xml').getroot()
    caso=next(t for t in fluxo.iter('testcase') if t.get('name')=='deveExecutarOsModulosComplementaresPelaInterface')
    assert caso.find('failure') is None and caso.find('error') is None
    check=json.loads((projeto.parent/'evidencias/hyperframes-check.json').read_text(encoding='utf-8'))
    assert check['ok'] and not check['browserSkipped']
    fontes=[]
    for rel in ['docs/entrega2/video/roteiro-narracao.json','docs/entrega2/video/hyperframes/index.html',
        'docs/entrega2/video/hyperframes/DESIGN.md','docs/entrega2/video/hyperframes/narracao-heygen.json',
        'docs/entrega2/video/hyperframes/assets/aplicacao.mp4','docs/entrega2/video/hyperframes/assets/testes-bdd.mp4',
        'docs/entrega2/video/hyperframes/assets/evolucao.mp4','docs/entrega2/video/hyperframes/assets/evolucao-final.png',
        'docs/validacao/2026-12-02-expansao/nucleo/revisao-interface.mp4',
        'docs/validacao/2026-12-02-expansao/interface/expansao/revisao-interface.mp4',
        'docs/entrega2/video/hyperframes/assets/narracao.wav','output/entrega2/demonstracao-entrega2.srt']:
        fontes.append({'arquivo':rel,'sha256':sha(ROOT/rel)})
    resumo={
        'arquivo':video.relative_to(ROOT).as_posix(),'data_gravacoes':'2026-12-02',
        'sha256':sha(video),'bytes':video.stat().st_size,'duracao_segundos':float(dados['format']['duration']),
        'resolucao':[v['width'],v['height']],'fps':v['r_frame_rate'],'video_codec':v['codec_name'],'audio_codec':a['codec_name'],
        'narracao':{'servico':'HeyGen','voz':'Murilo - Bright & Articulate','idioma':'pt-BR','sinteses_do_roteiro_atual':1,'modelo':'escolhido pelo servidor; nome não informado','palavras':len(narracao['original_words']),'alteracao_velocidade':False},
        'montagem':{'ferramenta':'HyperFrames','versao':'0.10.10','fonte':'docs/entrega2/video/hyperframes/index.html'},
        'fontes':fontes,'resultados_reais':resultados,
        'teste_interface':{'executados':1,'falhas_erros':0},
        'verificacoes':{'decodificacao_integral_video_audio':'aprovada','quadros_chave':'conferidos visualmente nos nove capítulos','legendas':'palavras conferidas contra o roteiro e tempos retornados pelo HeyGen','revisao_auditiva_humana':False,'check_hyperframes':'aprovado; relatório preservado nas evidências'},
        'observacoes':['126 ignorados não são aprovações.','Os 106 BDD separados já integram os 205 da suíte.','Interface operada por testes automatizados; capturas reais e recortes a 1×.','Núcleo: trechos [0,34.5] e [40.5,46] segundos, com corte de pausas, sem acelerar ações.','Módulos complementares: 20.2 segundos reais, seguidos de captura final identificada.','Trechos dos testes são recortes identificados na imagem.','URL de áudio original substituída por arquivo local preservado no projeto.','O arquivo demonstracao-guilherme.mp4 renomeado pelo usuário é preservado.'],
        'capitulos':capitulos['sections']
    }
    (video.with_suffix('.json')).write_text(json.dumps(resumo,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
    (video.with_suffix('.mp4.sha256')).write_text(resumo['sha256']+'  '+video.name+'\n',encoding='utf-8')
    print(json.dumps({k:resumo[k] for k in ['sha256','duracao_segundos','bytes','fps']},ensure_ascii=False))

if __name__=='__main__':
    parser=argparse.ArgumentParser()
    parser.add_argument('--ffmpeg',required=True)
    parser.add_argument('--ffprobe',required=True)
    args=parser.parse_args()
    executar(args.ffmpeg,args.ffprobe)
