# Demonstração atual após a refatoração

Arquivo: `output/entrega2/demonstracao-entrega2.mp4`. Atualizado em 02/12/2026
com novas capturas reais feitas depois das correções da auditoria. Composição
local, sem áudio nem publicação, H.264, 1280 x 900 e 10 quadros por segundo.

Sequência: contexto do núcleo; aplicação funcionando; categorias de teste;
processos Maven reais; melhorias e resultados/limitações. A aplicação mostra
cadastro de cliente/produto, consumo, recebimento com desconto, cancelamentos
e estorno. O painel mostra suíte completa e BDD, com resultados lidos dos XML.

Fontes atuais:

- `docs/validacao/2026-12-02-refatoracao/fluxo-interface/revisao-interface.mp4`.
- `docs/validacao/2026-12-02-refatoracao/execucao-testes-bdd.mp4`.

O JSON ao lado do vídeo registra hashes das fontes e do resultado.
A suíte completa tem 145 aprovações (85 JUnit e 60 BDD), com 172 ignorados.
Os 60 BDD da execução separada já integram os 145 e não são somados novamente.
As gravações de 26/11 são evidências históricas preservadas em suas pastas.

As melhorias apresentadas incluem proteção de produtos internos, criação sem
sobrescrita, dinheiro decimal, imutabilidade dos consumos e estorno com trilha.
As bordas monetárias e concorrência são verificadas pelas regressões; o fluxo
gráfico usa valores usuais e não é prova isolada de todos os casos de borda.

```powershell
python scripts/compor-demonstracao.py --ffmpeg C:/caminho/ffmpeg.exe
```

Requer Pillow e FFmpeg. As gravações de entrada devem existir. Para gerar
novas fontes, usar `scripts/gravar-revisao.ps1` e `scripts/gravar-testes.py`
com o banco exclusivo de testes. Capturas originais e segmentos intermediários
ficam em `.tools`/`target`, fora do ZIP; as fontes necessárias são preservadas
em docs antes de executar clean. O vídeo final é decodificado integralmente
e quadros são conferidos visualmente.

Diálogos podem abrir fora da janela capturada; as respostas e os efeitos
são verificados pelos testes. O grupo pode acrescentar narração própria depois
de revisar e compreender a solução. A gravação não presume essa revisão.
