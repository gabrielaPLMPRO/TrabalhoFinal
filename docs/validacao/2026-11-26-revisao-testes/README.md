# Gravação da execução real de testes e BDD

Data: 26/11/2026. Finalidade: preservar a execução das suítes como material
de revisão e de apoio ao vídeo final da Entrega 2. Sem upload ou publicação.

- [Vídeo da execução](execucao-testes-bdd.mp4): H.264, 1200 x 760, 10 fps,
  aproximadamente 84,3 segundos, sem áudio.
- `suite-completa.log` e `suite-completa/`: execução `mvn -B clean test`,
  encerrada às 21h13min25s; 104 executados, zero falhas/erros, 175 ignorados.
- `bdd.log` e `bdd/`: execução separada `mvn -B -Dtest=RunCucumberTest test`,
  encerrada às 21h13min55s; 45 casos executados, zero falhas/erros, 175 ignorados.
- `resultados.json`: totais calculados a partir dos XML das duas execuções.

As 45 execuções da segunda fase repetem o subconjunto BDD da primeira; não
representam 45 novos casos nem devem ser somadas a 104 como cobertura distinta.

## Como a gravação foi feita

`scripts/gravar-testes.py` abre um painel local que inicia os processos Maven,
mostra sua saída em tempo real e lê os XML após cada fase. O painel é apenas
um apresentador da execução real, não uma reprodução de logs previamente
prontos. FFmpeg captura somente essa janela por seu título. Os testes usam
o PostgreSQL real, no banco exclusivo `dante_squash_test`.

Foram mantidas pausas de leitura entre as fases e ao final. A cópia preservada
foi recodificada para reduzir o tamanho, mantendo conteúdo, resolução, duração
e taxa de quadros. Quadros aos 2, 40, 50 e 80 segundos foram inspecionados:
comando, saída técnica, aprovação geral e resultado BDD aparecem legíveis.
Os avisos do JavaFX/ArchUnit fazem parte da saída original e não foram ocultados.

## Reprodução

Com Java, Maven, Python com tkinter e FFmpeg instalados, configure as variáveis
do banco de testes conforme o README principal. No Windows:

```powershell
python scripts/gravar-testes.py --ffmpeg C:/caminho/ffmpeg.exe --maven C:/caminho/mvn.cmd
```

O destino padrão é `.tools/revisao-testes-gravada`, fora de `target`, porque a
primeira fase executa `clean`. A gravação não é necessária para testar o sistema.
Não há credenciais em argumentos ou na saída gravada.

## Limites

O vídeo complementa a gravação da interface e não demonstra pagamentos ou
quitação financeira. Contextualização, explicação das melhorias e a parte
financeira ainda precisam compor o vídeo final. A revisão dos integrantes e
o atendimento integral da atividade não são presumidos pelo sucesso das suítes.
