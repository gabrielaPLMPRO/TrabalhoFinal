"""Executa Maven de verdade e grava seu painel local para a demonstração.

Requer Windows, Python com tkinter, FFmpeg e as variáveis do banco de testes.
Não recebe credenciais em argumentos e captura somente a própria janela.
"""
import argparse
import json
import os
from pathlib import Path
import queue
import shutil
import subprocess
import threading
import time
import tkinter as tk
from tkinter.scrolledtext import ScrolledText
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]

def resultados(pasta, somente_bdd=False):
    arquivos = list(pasta.glob('TEST-*RunCucumberTest.xml' if somente_bdd else 'TEST-*.xml'))
    if not arquivos:
        raise RuntimeError('Não foram encontrados resultados XML da execução.')
    total = ignorados = falhas = 0
    for arquivo in arquivos:
        raiz = ET.parse(arquivo).getroot()
        total += int(raiz.get('tests', 0))
        ignorados += int(raiz.get('skipped', 0))
        falhas += int(raiz.get('failures', 0)) + int(raiz.get('errors', 0))
    return {'descobertos': total, 'executados': total-ignorados, 'ignorados': ignorados, 'falhas_erros': falhas}

class PainelExecucao:
    def __init__(self, ffmpeg, maven, destino):
        self.destino, self.maven = destino, maven
        destino.mkdir(parents=True, exist_ok=True)
        self.fila = queue.Queue()
        self.finalizado = False
        self.resultados = []
        self.processos = []
        self.root = tk.Tk()
        self.root.title('Dante - Execucao real dos testes')
        self.root.geometry('1200x760')
        self.root.configure(bg='#14243a')
        tk.Label(self.root, text='DANTE  |  ENTREGA 2', bg='#14243a', fg='white',
                 font=('Segoe UI', 24, 'bold'), anchor='w').pack(fill='x', padx=24, pady=(20, 3))
        tk.Label(self.root, text='Execução automatizada real - Maven, JUnit, Cucumber e PostgreSQL',
                 bg='#14243a', fg='#b8c9df', font=('Segoe UI', 12), anchor='w').pack(fill='x', padx=24)
        self.comando = tk.StringVar(value='Preparando a execução...')
        tk.Label(self.root, textvariable=self.comando, bg='#243c59', fg='#f1f5fb',
                 font=('Consolas', 12), anchor='w', padx=12, pady=10).pack(fill='x', padx=24, pady=(18, 8))
        self.texto = ScrolledText(self.root, bg='#0d1929', fg='#d5e1ef', insertbackground='white',
                                 font=('Consolas', 10), wrap='word', relief='flat')
        self.texto.pack(fill='both', expand=True, padx=24, pady=(0, 10))
        self.texto.tag_configure('ok', foreground='#8fe3b0')
        self.texto.tag_configure('erro', foreground='#ffaeae')
        self.status = tk.StringVar(value='Base exclusiva: dante_squash_test | Resultados serão lidos dos XML gerados.')
        tk.Label(self.root, textvariable=self.status, bg='#14243a', fg='white', font=('Segoe UI', 11),
                 anchor='w', pady=10).pack(fill='x', padx=24, pady=(0, 12))
        self.root.update()
        self.log_ffmpeg = (destino / 'ffmpeg.log').open('wb')
        self.gravador = subprocess.Popen([
            ffmpeg, '-hide_banner', '-y', '-f', 'gdigrab', '-framerate', '10', '-draw_mouse', '0',
            '-i', 'title=Dante - Execucao real dos testes', '-vf', 'pad=ceil(iw/2)*2:ceil(ih/2)*2',
            '-c:v', 'libx264', '-preset', 'ultrafast', '-crf', '22', '-pix_fmt', 'yuv420p',
            str(destino / 'execucao-testes-bdd.mp4'),
        ], stdin=subprocess.PIPE, stdout=self.log_ffmpeg, stderr=subprocess.STDOUT,
            creationflags=subprocess.CREATE_NO_WINDOW)
        self.root.protocol('WM_DELETE_WINDOW', self.cancelar)
        self.root.after(1500, self.iniciar)
        self.root.after(100, self.atualizar)

    def iniciar(self):
        if self.gravador.poll() is not None:
            self.fila.put(('fim', 'Falha ao iniciar FFmpeg; confira o log.'))
            return
        threading.Thread(target=self.executar, daemon=True).start()

    def executar(self):
        try:
            fases = [('suite-completa', ['-B', 'clean', 'test'], False),
                     ('bdd', ['-B', '-Dtest=RunCucumberTest', 'test'], True)]
            ambiente = dict(os.environ)
            ambiente['MAVEN_OPTS'] = ambiente.get('MAVEN_OPTS', '') + ' -Dfile.encoding=UTF-8 -Dsun.stdout.encoding=UTF-8 -Dsun.stderr.encoding=UTF-8'
            for nome, argumentos, somente_bdd in fases:
                comando = subprocess.list2cmdline([self.maven, *argumentos])
                self.fila.put(('fase', f'{nome}: {comando}'))
                comspec = ambiente.get('COMSPEC', r'C:\Windows\System32\cmd.exe')
                linha_comando = f'"{comspec}" /d /s /c "{comando}"'
                with (self.destino / (nome + '.log')).open('w', encoding='utf-8') as log:
                    processo = subprocess.Popen(linha_comando, cwd=ROOT, env=ambiente,
                        stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True,
                        encoding='utf-8', errors='replace', creationflags=subprocess.CREATE_NO_WINDOW)
                    self.processos.append(processo)
                    for linha in processo.stdout:
                        log.write(linha)
                        self.fila.put(('linha', linha))
                    codigo = processo.wait()
                if codigo != 0:
                    raise RuntimeError(f'Maven terminou com código {codigo} na fase {nome}.')
                resumo = resultados(ROOT / 'target/surefire-reports', somente_bdd)
                if resumo['falhas_erros']:
                    raise RuntimeError('Os XML registraram falhas/erros.')
                resumo['fase'] = nome
                self.resultados.append(resumo)
                pasta_xml = self.destino / nome
                pasta_xml.mkdir(exist_ok=True)
                padrao = 'TEST-*RunCucumberTest.xml' if somente_bdd else 'TEST-*.xml'
                for arquivo in (ROOT / 'target/surefire-reports').glob(padrao):
                    shutil.copy2(arquivo, pasta_xml)
                for arquivo in (ROOT / 'target/bdd').glob('cucumber.*'):
                    if arquivo.suffix in ('.json', '.xml'):
                        shutil.copy2(arquivo, pasta_xml)
                self.fila.put(('resumo', resumo))
                time.sleep(6)
            (self.destino / 'resultados.json').write_text(json.dumps(self.resultados, ensure_ascii=False, indent=2), encoding='utf-8')
            self.fila.put(('fim', None))
        except Exception as erro:
            self.fila.put(('fim', str(erro)))

    def atualizar(self):
        try:
            while True:
                tipo, valor = self.fila.get_nowait()
                if tipo == 'fase':
                    self.comando.set(valor)
                    self.texto.insert('end', '\n' + valor + '\n\n')
                    self.status.set('Em execução: saída real do processo Maven.')
                elif tipo == 'linha':
                    tag = 'ok' if 'BUILD SUCCESS' in valor else ('erro' if '[ERROR]' in valor else '')
                    self.texto.insert('end', valor, tag)
                    self.texto.see('end')
                elif tipo == 'resumo':
                    texto = (f'{valor["fase"]}: {valor["executados"]} executados, '
                             f'{valor["falhas_erros"]} falhas/erros, {valor["ignorados"]} ignorados.')
                    self.status.set(texto)
                    self.texto.insert('end', '\nXML: ' + texto + '\n', 'ok')
                    self.texto.see('end')
                elif tipo == 'fim':
                    self.finalizado = True
                    self.erro = valor
                    if valor:
                        self.status.set('Falha: ' + valor)
                    else:
                        self.status.set('Concluído: suíte completa e BDD aprovados. Casos ignorados não são aprovações.')
                    self.root.after(5000, self.encerrar)
        except queue.Empty:
            pass
        if not self.finalizado:
            self.root.after(100, self.atualizar)

    def encerrar(self):
        if self.gravador.poll() is None:
            self.gravador.stdin.write(b'q\n')
            self.gravador.stdin.flush()
            self.gravador.stdin.close()
            try:
                self.gravador.wait(timeout=15)
            except subprocess.TimeoutExpired:
                self.gravador.kill()
                self.erro = 'FFmpeg não concluiu a gravação.'
        if self.gravador.returncode != 0:
            self.erro = 'FFmpeg terminou com erro; confira o log.'
        self.log_ffmpeg.close()
        self.root.destroy()

    def cancelar(self):
        self.erro = 'Gravação interrompida pelo fechamento do painel.'
        for processo in self.processos:
            if processo.poll() is None:
                processo.terminate()
        self.encerrar()

    def rodar(self):
        self.erro = None
        self.root.mainloop()
        if self.erro:
            raise RuntimeError(self.erro)
        print('Gravação de execuções reais concluída:', self.destino)
        print(json.dumps(self.resultados, ensure_ascii=False))

if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('--ffmpeg', required=True)
    parser.add_argument('--maven', default=str(ROOT / '.tools/apache-maven-3.9.16/bin/mvn.cmd'))
    parser.add_argument('--destino', default='.tools/revisao-testes-gravada')
    args = parser.parse_args()
    if os.name != 'nt':
        raise SystemExit('Este gravador usa captura de janela Windows (gdigrab).')
    if os.environ.get('DANTE_TEST_DB_URL') != 'jdbc:postgresql://localhost:5432/dante_squash_test':
        raise SystemExit('Configure o banco exclusivo de testes.')
    if not os.environ.get('DANTE_TEST_DB_USER') or os.environ.get('DANTE_TEST_DB_PASSWORD') is None:
        raise SystemExit('Configure o usuário e a senha de testes no ambiente.')
    if any(c in args.maven for c in '&|<>^%!"'):
        raise SystemExit('O caminho do Maven contém caracteres não suportados pelo lançador Windows.')
    for programa in (args.ffmpeg, args.maven):
        if not Path(programa).is_file():
            raise SystemExit('Executável não encontrado: ' + programa)
    PainelExecucao(str(Path(args.ffmpeg).resolve()), str(Path(args.maven).resolve()), ROOT / args.destino).rodar()
