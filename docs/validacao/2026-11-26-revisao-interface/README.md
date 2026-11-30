# Gravação local para revisão da interface

Data: 26/11/2026. Autorização explícita do usuário: gravar, salvar e registrar
por que a gravação foi feita, nos READMEs das etapas. Sem publicação ou upload.

## Finalidade

Conferir visualmente o fluxo principal e registrar a execução de uma interface
JavaFX real integrada ao PostgreSQL. A gravação complementa assertions, XML e
logs; não substitui a validação do banco e não é o vídeo final da Entrega 2.

## O que a execução percorre

1. Tela inicial e navegação para Clientes.
2. Cadastro de cliente com código automático e nome exclusivo do teste.
3. Cadastro de produto com unidade UN e preço informado como `12,50`.
4. Registro de duas unidades, com total parcial de R$ 25,00.
5. Consulta de persistência: um consumo com quantidade 2, valor unitário 12,50
   e situação não paga, associado aos cadastros criados pelo formulário.
6. Retorno à tela inicial e limpeza dos registros de teste.

Os dados são fictícios e a execução usa exclusivamente `dante_squash_test`.
O teste opera os controles reais e confirma os resultados; não desenha telas
que imitam o sistema. As ações são automatizadas e incluem pausas para leitura.
Não há narração nem captura de áudio. FFmpeg captura pelo título da janela
de revisão, sem gravar o restante da área de trabalho. Diálogos são janelas
separadas e sua inclusão visual depende do capturador; as confirmações também
são verificadas no teste.

## Como reproduzir

Configure JAVA_HOME, DANTE_TEST_DB_URL, DANTE_TEST_DB_USER e
DANTE_TEST_DB_PASSWORD conforme o README principal. Inicie o PostgreSQL e use
um FFmpeg local compatível com `gdigrab` e `libx264`:

```powershell
./scripts/gravar-revisao.ps1 -Ffmpeg 'C:/caminho/ffmpeg.exe'
```

Saída regenerável: `target/validacao-interface/revisao-interface.mp4`, capturas
PNG e log do FFmpeg. O teste executado é
`TelaLoaderTest#deveExecutarFluxoPrincipalPelaInterfaceComPostgresql`.
Na preparação local foi usado FFmpeg 7.1, distribuído pela dependência opcional
imageio-ffmpeg 0.6.0. Essa ferramenta não é dependência da aplicação.

## Resultado e arquivos preservados

- [Gravação de revisão](revisao-interface.mp4): MP4, H.264, 1100 × 900, 10 fps,
  aproximadamente 32,6 segundos, sem áudio.
- [Início](01-inicio.png), [cadastro de cliente](02-cadastro-cliente.png),
  [cadastro de produto](03-cadastro-produto.png) e
  [registro de consumo](04-registro-consumo.png): cenas JavaFX do mesmo teste.
- `TEST-br.ucs.dante.ui.TelaLoaderTest.xml` e `maven.log`: um teste executado
  e aprovado, zero falhas/erros/ignorados. Execução encerrada às 20h58 de
  26/11/2026 (America/Sao_Paulo).

Verificação do arquivo: FFmpeg decodificou o MP4 completo sem erros. Foram
extraídos quadros aos 4, 10, 18 e 25 segundos; todos foram inspecionados
visualmente, com conteúdo legível e total de R$ 25,00.
O vídeo e as capturas foram copiados de `target` para esta pasta para sobreviver
a `mvn clean`. Não há publicação, upload, áudio, credenciais ou dados reais de
clientes nos materiais.

SHA-256 do MP4: `324d5348f80bcfae3b3d4c545eae3d4726085943c508f3ead75da5919a9c0c6f`.

## Limites

A gravação não demonstra quitação, módulos ainda não migrados ou a execução
da suíte inteira/BDD. Esses itens precisam de demonstrações próprias para
compor o vídeo final. Não apresentar o sucesso de um fluxo como prova de
cobertura integral do sistema.
