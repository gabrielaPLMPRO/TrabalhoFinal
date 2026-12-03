"""Confere o histórico, as evidências e o manifesto do ZIP sem modificar o projeto.

Uso: python scripts/auditar-entrega.py [--pacote caminho.zip] [--extracao pasta]
"""
import argparse
from collections import Counter, defaultdict
import hashlib
import json
from pathlib import Path
import subprocess
import xml.etree.ElementTree as ET
import zipfile

ROOT = Path(__file__).resolve().parents[1]


def git(*args):
    return subprocess.check_output(['git', *args], cwd=ROOT).decode('utf-8').strip()


def auditar(pacote=None, extracao=None):
    arquivos = sorted(p for p in (ROOT / 'docs').rglob('*') if p.is_file()
                      and not any(d in {'.hyperframes','.transcode-cache','node_modules','renders'} for d in p.parts))
    resumo = {'documentos_por_extensao': dict(Counter(p.suffix for p in arquivos))}
    suites = defaultdict(Counter)
    for p in arquivos:
        if p.suffix in ('.md', '.log'):
            # Há logs históricos em UTF-16 e outros em UTF-8.
            dados = p.read_bytes()
            dados.decode('utf-16' if dados.startswith((b'\xff\xfe', b'\xfe\xff')) else 'utf-8-sig', errors='replace')
        elif p.suffix == '.json':
            json.loads(p.read_text(encoding='utf-8-sig'))
        elif p.suffix == '.xml':
            r = ET.parse(p).getroot()
            if p.name.startswith('TEST-'):
                suites[p.parent.relative_to(ROOT).as_posix()].update(
                    {k: int(r.get(k, 0)) for k in ('tests', 'skipped', 'failures', 'errors')})
    resumo['suites_historicas'] = dict(suites)
    commits = []
    for linha in git('log', '--all', '--format=%h%x09%T%x09%s').splitlines():
        sha, arvore, titulo = linha.split('\t', 2)
        # A lista completa de alterações de cada commit é lida, inclusive checkpoints.
        alteracoes = git('diff-tree', '--root', '--no-commit-id', '--name-status', '-r', sha)
        commits.append({'commit': sha, 'arvore': arvore, 'titulo': titulo,
                        'arquivos_alterados': alteracoes.splitlines()})
    resumo['commits'] = commits
    resumo['arvores_distintas'] = len({c['arvore'] for c in commits})
    grupos = defaultdict(lambda: {'executados': 0, 'ignorados': 0})
    ultimo = ROOT / 'docs/validacao/2026-12-02-expansao/suite-completa/TEST-br.ucs.dante.bdd.RunCucumberTest.xml'
    for caso in ET.parse(ultimo).getroot().iter('testcase'):
        nome = caso.get('classname', '').split(' - ')[0]
        grupos[nome]['ignorados' if caso.find('skipped') is not None else 'executados'] += 1
    resumo['bdd_por_funcionalidade'] = dict(grupos)
    if pacote:
        pacote = pacote.resolve()
        with zipfile.ZipFile(pacote) as z:
            assert z.testzip() is None, 'Erro CRC no ZIP'
            manifesto = z.read('TrabalhoFinal/MANIFEST-SHA256.txt').decode('utf-8').splitlines()
            membros = set()
            diferentes = []
            for linha in manifesto:
                sha, nome = linha.split('  ', 1)
                assert not Path(nome).is_absolute() and '..' not in Path(nome).parts
                assert nome not in membros
                membros.add(nome)
                dados = z.read('TrabalhoFinal/' + nome)
                assert hashlib.sha256(dados).hexdigest() == sha, nome
                if not (ROOT / nome).is_file() or (ROOT / nome).read_bytes() != dados:
                    diferentes.append(nome)
                if extracao:
                    assert (extracao / 'TrabalhoFinal' / nome).read_bytes() == dados, nome
            assert len(z.namelist()) == len(membros) + 1
            assert set(z.namelist()) == {'TrabalhoFinal/' + n for n in membros} | {'TrabalhoFinal/MANIFEST-SHA256.txt'}
            assert not any(p in {'.git', '.tools', 'target', '__pycache__'} for n in membros for p in Path(n).parts)
            assert not any('.local' in n or Path(n).name.startswith('.env') for n in membros)
            resumo['pacote'] = {'arquivo': str(pacote), 'sha256': hashlib.sha256(pacote.read_bytes()).hexdigest(),
                                'arquivos': len(membros), 'divergentes_workspace': diferentes,
                                'extracao_comparada': str(extracao) if extracao else None}
    return resumo


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('--pacote', type=Path)
    parser.add_argument('--extracao', type=Path)
    args = parser.parse_args()
    print(json.dumps(auditar(args.pacote, args.extracao), ensure_ascii=False, indent=2))
