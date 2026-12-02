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
    evidencia=projeto.parent/'evidencias'
    dados=json.loads(subprocess.check_output([ffprobe,'-v','quiet','-show_format','-show_streams','-of','json',str(video)],text=True,encoding='utf-8'))
    v=next(x for x in dados['streams'] if x['codec_type']=='video')
    a=next(x for x in dados['streams'] if x['codec_type']=='audio')
    assert (v['width'],v['height'])==(1920,1080)
    assert v['codec_name']=='h264' and a['codec_name']=='aac'
    assert 255<float(dados['format']['duration'])<258
    verificador=subprocess.run([ffmpeg,'-hide_banner','-v','error','-i',str(video),'-f','null','-'],capture_output=True,text=True,encoding='utf-8',errors='replace')
    assert verificador.returncode==0 and not verificador.stderr.strip(),verificador.stderr
    resultados=json.loads((evidencia/'resultados.json').read_text(encoding='utf-8'))
    assert resultados[0]['executados']==145 and resultados[1]['executados']==60
    assert all(x['falhas_erros']==0 for x in resultados)
    reports=list((evidencia/'suite-completa').glob('TEST-*.xml'))
    assert len(reports)==19
    fluxo=ET.parse(evidencia/'TEST-fluxo-interface.xml').getroot()
    assert int(fluxo.get('tests'))==1 and int(fluxo.get('failures'))+int(fluxo.get('errors'))==0
    check=json.loads((evidencia/'hyperframes-check.json').read_text(encoding='utf-8'))
    assert check['ok'] and not check['browserSkipped']
    fontes=[]
    for rel in ['docs/entrega2/video/roteiro-narracao.json','docs/entrega2/video/hyperframes/index.html',
        'docs/entrega2/video/hyperframes/DESIGN.md','docs/entrega2/video/hyperframes/narracao-heygen.json',
        'docs/entrega2/video/hyperframes/assets/aplicacao.mp4','docs/entrega2/video/hyperframes/assets/testes-bdd.mp4',
        'docs/entrega2/video/hyperframes/assets/narracao.wav','output/entrega2/demonstracao-entrega2.srt']:
        fontes.append({'arquivo':rel,'sha256':sha(ROOT/rel)})
    resumo={
        'arquivo':video.relative_to(ROOT).as_posix(),'data_gravacoes':'2026-12-02',
        'sha256':sha(video),'bytes':video.stat().st_size,'duracao_segundos':float(dados['format']['duration']),
        'resolucao':[v['width'],v['height']],'fps':v['r_frame_rate'],'video_codec':v['codec_name'],'audio_codec':a['codec_name'],
        'narracao':{'servico':'HeyGen','voz':'Murilo - Bright & Articulate','idioma':'pt-BR','sinteses':1,'modelo':'escolhido pelo servidor; nome não informado','palavras':617,'alteracao_velocidade':False},
        'montagem':{'ferramenta':'HyperFrames','versao':'0.10.10','fonte':'docs/entrega2/video/hyperframes/index.html'},
        'fontes':fontes,'resultados_reais':resultados,
        'teste_interface':{'executados':1,'falhas_erros':0},
        'verificacoes':{'decodificacao_integral_video_audio':'aprovada','quadros_chave':'conferidos visualmente em todos os oito capítulos','legendas':'617 palavras conferidas contra o roteiro e tempos retornados pelo HeyGen','revisao_auditiva_humana':False,'check_hyperframes':'aprovado; relatório preservado nas evidências'},
        'observacoes':['172 ignorados não são aprovações.','Os 60 BDD separados já integram os 145 da suíte.','Interface operada por teste automatizado; capturas reais a 1×.','Trechos dos testes são recortes identificados na imagem.','URL de áudio original substituída por arquivo local preservado no projeto.','Vídeo produzido após o ZIP anterior; esse ZIP ainda contém a demonstração sem narração.'],
        'capitulos':json.loads((projeto/'capitulos.json').read_text(encoding='utf-8'))['sections']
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
