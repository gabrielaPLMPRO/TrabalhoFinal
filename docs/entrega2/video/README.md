# Demonstração local para revisão

Arquivo: `output/entrega2/demonstracao-entrega2.mp4`. A composição é silenciosa,
H.264, 1280 × 900, 10 quadros/s. Cartões explicam o contexto, as categorias
de teste, as melhorias e os limites. O restante mostra software e processos
reais, com dados fictícios. A finalidade é revisar e preparar a apresentação
exigida na Entrega 2; nenhum material foi publicado.

Sequência: contextualização (10 s); gravação integral da aplicação; categorias
de teste (9 s); gravação integral das duas execuções Maven; melhorias (13 s);
resultados e limitações (13 s). Os 57 BDD integram os 130 testes aprovados;
172 casos fora do filtro não são aprovações.

Fontes: `docs/validacao/2026-11-26-fluxo-completo/revisao-interface.mp4` e
`docs/validacao/2026-11-26-validacao-final/execucao-testes-bdd.mp4`, com seus
XML, logs e resultados preservados. O JSON ao lado do vídeo registra hashes
das fontes e do resultado. Os diálogos podem abrir fora da janela capturada;
suas respostas e efeitos são conferidos pelo teste da interface.

Para recompor no Windows, instale Pillow e FFmpeg e execute:

```powershell
python scripts/compor-demonstracao.py --ffmpeg C:/caminho/ffmpeg.exe
```

Os cartões e segmentos intermediários ficam em `.tools/composicao-demonstracao`;
o script não modifica as gravações originais. O resultado é decodificado
integralmente pelo FFmpeg. O grupo pode adicionar narração própria após revisar
o código, os resultados e as limitações; não foi presumida essa revisão.
