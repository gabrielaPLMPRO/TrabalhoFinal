# Vídeo narrado da Entrega 2

Arquivo final: `output/entrega2/demonstracao-entrega2.mp4`.
Narração gerada no **HeyGen**; composição editável e renderização no **HyperFrames**.
Visual técnico escuro, azul e branco do relatório, aprovado por Guilherme Barea.

## Cobertura da entrega

| Item | Trecho aproximado | Conteúdo |
|---|---|---|
| Contextualização | 00:00–00:30 | Propósito do Dante e escopo concluído do núcleo. |
| Requisitos da Entrega 1 | 00:30–01:00 | Correspondência de US01–US04 com Clientes, Produtos, Consumos e Pagamentos. |
| Sistema em execução | 01:00–01:43 | Cadastros, consumo de 2 unidades a R$ 12,50, recebimento de R$ 20,00 com desconto de R$ 5,00 e estorno restaurando a dívida. |
| Testes automatizados | 01:43–02:20 | Recortes da execução real de Maven, saída do processo e resultado da suíte. |
| Cenários BDD | 02:20–02:54 | Recorte real de Cucumber, passos Gherkin e resultado separado. |
| Melhorias | 02:54–03:44 | Responsabilidades, transações, rollback, precisão decimal, cadastros protegidos e estorno rastreável. |
| Autoria e materiais | 03:44–04:16 | Condução de Guilherme Barea, Codex, NotebookLM e materiais entregues. |

Tempos exatos: [capitulos.json](hyperframes/capitulos.json).
Texto completo: [roteiro-narracao.json](roteiro-narracao.json).
Legendas incorporadas à imagem e arquivo SRT ao lado do MP4, com tempos
das palavras retornados pelo HeyGen, sem distribuição uniforme artificial.

## Capturas reais e validação

Novas gravações feitas em 02/12/2026:

- [Aplicação](hyperframes/assets/aplicacao.mp4): teste gráfico
  `TelaLoaderTest#deveExecutarFluxoPrincipalPelaInterfaceComPostgresql`, com
  controladores/repositórios reais, dados temporários e base `dante_squash_test`.
- [Testes e BDD](hyperframes/assets/testes-bdd.mp4): painel de
  `scripts/gravar-testes.py` acompanhando processos Maven reais.
- [Logs, XML e totais](evidencias/): suíte com 317 descobertos, **145 aprovados
  (85 JUnit + 60 BDD)**, 172 ignorados, zero falhas/erros. BDD separado:
  60 aprovados, 172 ignorados, zero falhas/erros. Teste gráfico: um aprovado.

Os 60 BDD já integram os 145; não são somados novamente. A interface é
reproduzida a 1× e os recortes dos testes são identificados. Telas e terminal
não foram simulados por IA. Diálogos podem abrir fora da janela capturada;
cancelamentos e efeitos são verificados pelas asserções do teste gráfico.
Não foram alterados dados da base de aplicação.

Sauna, reservas e mensalidades permanecem como continuidade. Desconto e saldo
parcial já existiam no legado; o vídeo distingue essas operações das evoluções
aprovadas na decisão D-06. O fluxo gráfico não demonstra sozinho todos os
casos de borda, verificados pelos testes.

## Narração e composição

Voz pública **Murilo - Bright & Articulate**, português brasileiro, ID
`d703f08d1ef34302a36945aa3efc7b3f`, obtido pelo catálogo HeyGen Voice.
Uma única síntese de 617 palavras, duração retornada de 254,915 s, sem
clonagem ou alteração de velocidade. Modelo escolhido pelo servidor e não
identificado no retorno. Procedência e tempos em
[narracao-heygen.json](hyperframes/narracao-heygen.json); WAV original preservado
em `hyperframes/assets/narracao.wav`.

HyperFrames 0.10.10, HTML/CSS/GSAP, 1920 × 1080, 24 fps. Identidade em
[DESIGN.md](hyperframes/DESIGN.md). [index.html](hyperframes/index.html) é a
composição editável e inclui suas mídias locais, sem depender da URL HeyGen.
O relatório de verificação da composição acompanha as evidências.

## Como reconstruir a montagem

Requer Node.js 22+, Chrome, FFmpeg e FFprobe. O gerador Python usa apenas
a biblioteca padrão e não solicita nova síntese ao HeyGen.

```powershell
python scripts/gerar-video-hyperframes.py
Set-Location docs/entrega2/video/hyperframes
$env:HYPERFRAMES_FFMPEG_PATH = 'C:/caminho/ffmpeg.exe'
$env:HYPERFRAMES_FFPROBE_PATH = 'C:/caminho/ffprobe.exe'
npm run check
npm run render -- --output ../../../../output/entrega2/demonstracao-entrega2.mp4 --fps 24 --quality high --workers 1
```

Para novas capturas, configurar Java 21+, Maven, PostgreSQL exclusivo de
testes e usar `scripts/gravar-testes.py` e `scripts/gravar-revisao.ps1`.
Credenciais devem permanecer fora de argumentos, logs e arquivos versionados.
