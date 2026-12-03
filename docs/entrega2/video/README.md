# Demonstração atual — US01–US11

Arquivo final: `output/entrega2/demonstracao-entrega2.mp4`, Full HD a 24 fps.
Narração em português brasileiro pelo **HeyGen** e montagem editável no
**HyperFrames**. Visual técnico azul/branco/escuro do relatório, aprovado por
Guilherme Barea. A versão atual inclui todos os módulos complementares da D-09.

| Trecho aproximado | Demonstração |
|---|---|
| 00:00–00:23 | Contexto e escopo ampliado |
| 00:23–00:41 | Requisitos e módulos |
| 00:41–01:19 | Cadastros, consumo, pagamento e estorno |
| 01:19–01:56 | Valores, Reservas, Mensalidades, Sauna, Relatórios e Administração |
| 01:56–02:23 | Execução real da suíte e resultados |
| 02:23–02:48 | Execução separada dos cenários BDD |
| 02:48–03:00 | Organização, transações e rollback |
| 03:00–03:20 | Precisão, proteção e rastreabilidade |
| 03:20–03:46 | Guilherme Barea, Codex, NotebookLM e materiais |

Os seis itens do vídeo exigido no enunciado estão representados: contexto,
funcionamento real, requisitos, testes automatizados, BDD e melhorias. O
catálogo é a complementação feita na reconstrução; não é atribuído como um
conjunto BDD que já existia no PDF da Entrega 1.

## Gravações e resultados reais

As gravações atuais do núcleo e da expansão usam os controladores e
repositórios reais, operados por testes de interface, em base exclusiva.
As fontes completas estão em `docs/validacao/2026-12-02-expansao/nucleo` e
`interface/expansao`. O painel de testes acompanha processos Maven reais.

- Suíte: **331 descobertos, 205 aprovados (99 JUnit + 106 BDD), 126 ignorados,
  zero falhas/erros**, em 21 XML Surefire.
- BDD separado: **106 aprovados**, 126 ignorados e zero falhas/erros. Já estão
  incluídos nos 205; não somar novamente.
- Interface: Valores, reserva compartilhada, cancelamento de exclusão,
  mensalidades, conta/consumo/pagamento da sauna, ficha, resumo e Administração.
- A recuperação é executada de fato pelo BDD: backup oficial, base nova,
  conferência dos dados/relacionamentos recuperados e preservação da origem.

O núcleo usa recortes dos intervalos 0–34,5 s e 40,5–46 s de sua gravação,
sem acelerar ações. A expansão usa 20,2 s reais e mantém uma captura final
para leitura, identificada na imagem. Testes também usam recortes
identificados. Não há interface ou terminal simulado por IA. Diálogos podem
abrir fora da janela gravada; efeitos e cancelamentos são verificados pelos
testes e pelo resultado visível nas telas.

## Narração, edição e procedência

Voz pública **Murilo - Bright & Articulate**, português brasileiro, ID
`d703f08d1ef34302a36945aa3efc7b3f`. Uma síntese do roteiro atual, com 547 palavras
e duração de 224.521 s, sem alteração de velocidade. Modelo escolhido pelo
servidor e não identificado no retorno. Áudio original, tempos e texto ficam
em `hyperframes/assets/narracao.wav`, `narracao-heygen.json` e
`roteiro-narracao.json`. Legendas SRT acompanham o MP4 e também são incorporadas
à imagem; os tempos vêm das palavras retornadas pelo HeyGen.

Composição: `hyperframes/index.html`, cores em `DESIGN.md` e capítulos exatos
em `capitulos.json`. HyperFrames 0.10.10, HTML/CSS/GSAP. A revisão visual e
as limitações estão em `hyperframes/REVIEW.md`; check e render são preservados
em `evidencias`. O áudio é verificado tecnicamente, sem escuta humana.

O vídeo `demonstracao-guilherme.mp4`, renomeado pelo usuário, permanece
preservado. O arquivo canônico desta seção é a revisão ampliada atual.

## Como reconstruir

O projeto editável completo e suas mídias existem na pasta de trabalho/repositório.
O ZIP de execução do sistema contém o MP4 final, mas omite os arquivos grandes
de apoio/históricos de docs; para editar o vídeo, use também as mídias de
`hyperframes/assets` e as capturas originais. Elas não são dependências da
compilação ou dos testes Java.

Requer Node.js 22+, Chrome, FFmpeg e FFprobe. O gerador usa a biblioteca padrão
Python e não solicita nova síntese nem consome quota do HeyGen.

```powershell
python scripts/gerar-video-hyperframes.py
Set-Location docs/entrega2/video/hyperframes
$env:HYPERFRAMES_FFMPEG_PATH = 'C:/caminho/ffmpeg.exe'
$env:HYPERFRAMES_FFPROBE_PATH = 'C:/caminho/ffprobe.exe'
npm run check
npm run render -- --output ../../../../output/entrega2/demonstracao-entrega2.mp4 --fps 24 --quality high --workers 1
```

Para novas gravações, usar `scripts/gravar-testes.py` e
`scripts/gravar-revisao.ps1`, com PostgreSQL exclusivo de testes. Nunca inserir
credenciais em argumentos ou arquivos versionados.
