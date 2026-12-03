"""Empacota fontes, documentação e evidências; verifica hashes e extrai opcionalmente.

Usa somente a biblioteca padrão do Python. Não inclui .tools, .git ou target.
"""
import argparse
from datetime import datetime, timezone
import hashlib
import json
from pathlib import Path
import zipfile

ROOT = Path(__file__).resolve().parents[1]
PASTAS = ('src', 'database', 'scripts', 'docs', '.github')
ARQUIVOS = ('pom.xml', 'README.md', '.gitignore', '.gitattributes', 'iniciar.cmd', 'iniciar.ps1', 'relatorio-tecnico.pdf')

def hash_bytes(dados):
    return hashlib.sha256(dados).hexdigest()

def arquivos_pacote():
    fontes = [ROOT / nome for nome in ARQUIVOS]
    for pasta in PASTAS:
        fontes.extend((ROOT / pasta).rglob('*'))
    resultado = []
    for fonte in fontes:
        if not fonte.is_file():
            continue
        if fonte.is_symlink() or not fonte.resolve().is_relative_to(ROOT):
            raise ValueError(f'Arquivo fora da raiz permitida: {fonte}')
        relativo = fonte.relative_to(ROOT)
        if any(p in {'.tools', '.git', 'target', '__pycache__', '.hyperframes', '.transcode-cache', 'node_modules'} for p in relativo.parts):
            continue
        # O video pessoal e entregue separadamente. O ZIP contem fontes,
        # testes, BDD, documentacao, instrucoes e o relatorio tecnico.
        if relativo.parts[0] == 'docs' and fonte.suffix.lower() in {'.mp4','.wav','.mp3','.webm','.mov'}:
            continue
        if fonte.name.startswith('.env') or '.local' in fonte.name or fonte.suffix == '.pyc':
            continue
        resultado.append((fonte, relativo.as_posix()))
    return sorted(resultado, key=lambda item: item[1])

def verificar(pacote):
    with zipfile.ZipFile(pacote) as arquivo:
        manifesto = arquivo.read('TrabalhoFinal/MANIFEST-SHA256.txt').decode('utf-8')
        caminhos = set()
        for linha in manifesto.splitlines():
            esperado, nome = linha.split('  ', 1)
            if nome.startswith('/') or '..' in Path(nome).parts:
                raise ValueError('Caminho inválido no manifesto.')
            if nome in caminhos:
                raise ValueError('Arquivo duplicado no manifesto.')
            caminhos.add(nome)
            if hash_bytes(arquivo.read('TrabalhoFinal/' + nome)) != esperado:
                raise ValueError('Hash divergente: ' + nome)
        membros = set(arquivo.namelist())
        esperados = {'TrabalhoFinal/' + nome for nome in caminhos} | {'TrabalhoFinal/MANIFEST-SHA256.txt'}
        if membros != esperados or len(membros) != len(arquivo.namelist()):
            raise ValueError('Conteúdo do ZIP diverge do manifesto.')
        if arquivo.testzip() is not None:
            raise ValueError('ZIP com erro de integridade.')
        return len(caminhos)

def empacotar(destino, extrair):
    if not destino.resolve().is_relative_to(ROOT):
        raise ValueError('O destino deve permanecer dentro do projeto.')
    destino.parent.mkdir(parents=True, exist_ok=True)
    for nome in ARQUIVOS:
        if not (ROOT / nome).is_file():
            raise ValueError('Arquivo obrigatorio ausente: ' + nome)
    metadados = ROOT / '.tools/entrega-atual'
    metadados.mkdir(parents=True, exist_ok=True)
    manifesto = []
    with zipfile.ZipFile(destino, 'w', compression=zipfile.ZIP_DEFLATED, compresslevel=7) as arquivo:
        for fonte, relativo in arquivos_pacote():
            dados = fonte.read_bytes()
            arquivo.writestr('TrabalhoFinal/' + relativo, dados)
            manifesto.append(hash_bytes(dados) + '  ' + relativo)
        arquivo.writestr('TrabalhoFinal/MANIFEST-SHA256.txt', '\n'.join(manifesto) + '\n')
    quantidade = verificar(destino)
    sha = hash_bytes(destino.read_bytes())
    (metadados / (destino.name + '.sha256')).write_text(sha + '  ' + destino.name + '\n', encoding='utf-8')
    if extrair:
        destino_extraido = ROOT / extrair
        if not destino_extraido.resolve().is_relative_to(ROOT) or destino_extraido.exists():
            raise ValueError('A extração exige uma pasta nova dentro do projeto.')
        with zipfile.ZipFile(destino) as arquivo:
            arquivo.extractall(destino_extraido)
    registro = {
        'estado': 'preparado_para_revisao_dos_integrantes',
        'gerado_em_utc': datetime.now(timezone.utc).isoformat(),
        'pacote': destino.relative_to(ROOT).as_posix(),
        'arquivos_com_hash': quantidade,
        'sha256': sha,
        'excluidos': ['.git', '.tools', 'target', 'credenciais locais', 'caches',
                     'videos e midias auxiliares/historicas; video pessoal entregue separadamente'],
        'escopo': 'US01–US11; núcleo e Valores, Sauna, Reservas, Mensalidades/Multas, Relatórios e Administração.',
        'limite': 'Parecer independente reprovado; EF-01 a EF-03 adiados. Revisao dos integrantes, cobertura integral e teste em outra maquina fisica nao presumidos.',
    }
    (metadados / (destino.stem + '.json')).write_text(json.dumps(registro, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')
    print(f'ZIP criado e verificado: {quantidade} arquivos; SHA-256 {sha}')

if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('--destino', default='TrabalhoFinal.zip')
    parser.add_argument('--extrair-para')
    args = parser.parse_args()
    empacotar(ROOT / args.destino, args.extrair_para)
