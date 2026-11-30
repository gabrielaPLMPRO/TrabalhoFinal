# Validação consolidada com PostgreSQL

Em 26/11/2026, execução real e gravada de `mvn -B clean test`, seguida de
`mvn -B -Dtest=RunCucumberTest test`. Resultados lidos dos XML produzidos:

| Execução | Descobertos | Executados | Ignorados | Falhas/erros |
|---|---:|---:|---:|---:|
| Suíte completa | 302 | 130 | 172 | 0 |
| Somente BDD | 229 | 57 | 172 | 0 |

Os 57 BDD já integram os 130; não somar as duas execuções. São 73 testes
JUnit e 57 casos Cucumber. Os 172 ignorados ficam fora do filtro
`@automatizado` e não são aprovações. Há 12 features e 229 casos expandidos.

`suite-completa/` e `bdd/` preservam XML e resultados Cucumber de cada fase;
os logs estão na raiz. `resultados.json` guarda a contagem e o MP4
`execucao-testes-bdd.mp4` mostra processos Maven reais no painel local.
Não há publicação, saída de terminal inventada ou credenciais em argumentos.

Categorias exigidas: fluxo principal e JavaFX com PostgreSQL em TelaLoaderTest;
repositórios, prontidão, recebimento e estorno no banco real; quatro regras
ArchUnit; serviços e testes de interface com substituto JDBC. Testes financeiros
incluem ordem de estorno mesmo com datas retroativas, excedente sem efeitos,
rollback, concorrência, duplicidade e rejeição de trilha incompleta/divergente
ou associada a outro cliente. As fixtures são limpas ao final.

Para reproduzir a gravação, configure o ambiente de testes descrito no README
principal e execute `python scripts/gravar-testes.py --ffmpeg C:/caminho/ffmpeg.exe
--destino .tools/nova-gravacao`. Requer Windows, Python com Tkinter e FFmpeg.
O gravador captura apenas sua janela, sem áudio. A execução sem gravação usa
`scripts/testar.ps1`. Os testes não comprovam módulos de continuidade ainda
não migrados nem substituem a revisão dos integrantes.
