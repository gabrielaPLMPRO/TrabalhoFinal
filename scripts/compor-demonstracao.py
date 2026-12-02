"""Compõe demonstração local a partir das gravações reais e cartões explicativos.

Dependências opcionais: Pillow e FFmpeg. Não envia materiais a serviços externos.
"""
import argparse
import hashlib
import json
from pathlib import Path
import subprocess
import sys

ROOT = Path(__file__).resolve().parents[1]
if (ROOT / '.tools/relatorio').is_dir():
    sys.path.insert(0, str(ROOT / '.tools/relatorio'))
from PIL import Image, ImageDraw, ImageFont


def compor(ffmpeg):
    trabalho = ROOT / '.tools/composicao-demonstracao'
    trabalho.mkdir(parents=True, exist_ok=True)
    destino = ROOT / 'output/entrega2/demonstracao-entrega2.mp4'
    destino.parent.mkdir(parents=True, exist_ok=True)
    evidencias = ROOT / 'docs/validacao/2026-12-02-refatoracao'
    resultados = json.loads((evidencias / 'resultados.json').read_text(encoding='utf-8'))
    total = resultados[0]['executados']
    bdd = resultados[1]['executados']
    segmentos = []
    fontes = []
    fonte = Path('C:/Windows/Fonts')
    normal = ImageFont.truetype(str(fonte / 'segoeui.ttf'), 31)
    titulo = ImageFont.truetype(str(fonte / 'segoeuib.ttf'), 48)

    def executar(argumentos):
        subprocess.run([ffmpeg, '-hide_banner', '-loglevel', 'error', '-y', *argumentos], check=True)

    codec = ['-an', '-r', '10', '-c:v', 'libx264', '-preset', 'medium', '-crf', '20',
             '-pix_fmt', 'yuv420p', '-video_track_timescale', '10240']

    def cartao(nome, cabecalho, linhas, segundos):
        tela = Image.new('RGB', (1280, 900), '#14243a')
        desenho = ImageDraw.Draw(tela)
        desenho.text((80, 100), 'DANTE  |  ENTREGA 2', font=normal, fill='#b8c9df')
        desenho.text((80, 210), cabecalho, font=titulo, fill='white')
        for indice, linha in enumerate(linhas):
            desenho.text((80, 325 + indice * 67), linha, font=normal, fill='#e5edf8')
        desenho.text((80, 810), 'Correções auditadas e capturas reais: 02/12/2026 • sem áudio', font=normal, fill='#a9bfd6')
        png = trabalho / (nome + '.png')
        tela.save(png)
        saida = trabalho / (nome + '.mp4')
        executar(['-loop', '1', '-framerate', '10', '-i', str(png), '-t', str(segundos), *codec, str(saida)])
        segmentos.append(saida)

    def gravacao(nome, origem):
        saida = trabalho / (nome + '.mp4')
        executar(['-i', str(origem), '-vf',
                  'scale=1280:900:force_original_aspect_ratio=decrease,pad=1280:900:(ow-iw)/2:(oh-ih)/2,setsar=1',
                  *codec, str(saida)])
        segmentos.append(saida)
        fontes.append({'arquivo': origem.relative_to(ROOT).as_posix(),
                       'sha256': hashlib.sha256(origem.read_bytes()).hexdigest()})

    cartao('01-contexto', 'Reconstrução do sistema legado', [
        'Dante Sauna & Squash • JavaFX e PostgreSQL',
        'Núcleo: clientes, produtos, consumos e pagamentos.',
        'Escopo confirmado: Entrega 2 do núcleo, sem novos módulos.',
        'A seguir: aplicação e testes executados de verdade.',
    ], 10)
    gravacao('02-aplicacao', ROOT / 'docs/validacao/2026-12-02-refatoracao/fluxo-interface/revisao-interface.mp4')
    cartao('03-testes', 'Validação automatizada', [
        'Fluxo principal, banco, arquitetura e interface gráfica.',
        'Primeiro: suíte completa com JUnit e Cucumber.',
        'Depois: execução separada dos cenários BDD.',
        'PostgreSQL real em base exclusiva de testes.',
    ], 9)
    gravacao('04-execucoes', evidencias / 'execucao-testes-bdd.mp4')
    cartao('05-melhorias', 'Melhorias e decisões', [
        'Produtos internos protegidos; criação sem sobrescrita.',
        'Dinheiro decimal do formulário ao banco e ao estorno.',
        'Recebimento e estorno atômicos, com histórico e motivo.',
        'Estorno do mais recente primeiro; excedente rejeitado.',
        'Código e testes com apoio de ChatGPT / Codex.',
    ], 13)
    cartao('06-resultados', 'Resultados e limites', [
        f'{total} testes executados: zero falhas ou erros.',
        f'{bdd} casos BDD incluídos nesse total; 172 fora do filtro.',
        'Escopo do núcleo confirmado; demais módulos são evolução.',
        'Relatório, fontes e evidências acompanham o projeto.',
        'Revisão e compreensão pelos integrantes necessárias.',
    ], 13)
    lista = trabalho / 'segmentos.ffconcat'
    lista.write_text('ffconcat version 1.0\n' + ''.join(f"file '{p.name}'\n" for p in segmentos), encoding='utf-8')
    executar(['-f', 'concat', '-safe', '1', '-i', str(lista), '-c', 'copy', '-movflags', '+faststart', str(destino)])
    executar(['-i', str(destino), '-f', 'null', '-'])
    manifesto = {'video': destino.relative_to(ROOT).as_posix(), 'audio': False,
                 'revisao': '2026-12-02', 'capturas_originais': '2026-12-02',
                 'validacao_posterior': 'docs/validacao/2026-12-02-refatoracao/README.md',
                 'criterio_reuso': 'Novas capturas reais após correções da auditoria independente.',
                 'sha256': hashlib.sha256(destino.read_bytes()).hexdigest(), 'fontes_reais': fontes,
                 'composicao': [p.name for p in segmentos], 'resultados': resultados}
    (destino.with_suffix('.json')).write_text(json.dumps(manifesto, ensure_ascii=False, indent=2), encoding='utf-8')
    print(json.dumps(manifesto, ensure_ascii=False, indent=2))


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('--ffmpeg', required=True)
    compor(str(Path(parser.parse_args().ffmpeg).resolve()))
