# Revisão da demonstração

## Direção e conteúdo

Vídeo técnico acadêmico com as cores do relatório, conforme confirmação de
Guilherme Barea. A narrativa liga os requisitos da Entrega 1 ao fluxo real da
aplicação, às execuções verificáveis e às melhorias da reconstrução.
Não foram usados avatar, telas artificiais, música ou imagens promocionais;
a narração e as capturas são o foco desta demonstração.

## Verificações realizadas

- HyperFrames check aprovado: sem erros de lint, execução, layout, movimento
  ou áudio; 62 de 62 verificações de texto passaram no contraste WCAG AA.
- Quadros conferidos visualmente aos 3, 38, 70, 100, 133, 170, 181, 212 e
  240 segundos, abrangendo todos os oito capítulos.
- Novas execuções reais: 145 testes aprovados na suíte, 60 BDD aprovados na
  execução separada e um teste gráfico aprovado. Ignorados não são aprovações.
- 617 palavras retornadas pelo HeyGen comparadas ao roteiro, com tempos
  preservados e sem alteração de velocidade. Conferência técnica da duração,
  presença e níveis do WAV; **o som foi medido, não ouvido por esta revisão**.
- A integridade do MP4 final é registrada pelo script validar-video-entrega.py
  depois da renderização, incluindo decodificação completa de vídeo e áudio.

## Decisões de revisão

O aviso de primeiro quadro vazio foi mantido: o título entra nos primeiros
0,8 s, junto ao início da fala. A entrega terá uma imagem de capa extraída
depois dessa entrada. Os quatro avisos informativos de sobreposição se
limitam às dissoluções de 0,5 s entre cenas, não a sobreposição permanente.

A captura da interface é a cena mais densa. Os valores principais são
repetidos em um painel lateral, as legendas ficam abaixo da captura e o
arquivo é Full HD. A avaliação detalhada dos campos e do log deve ser feita
em tela de computador; a demonstração não foi concebida para leitura
integral dos logs em um celular. O painel lateral do BDD deixa seus totais
legíveis sem depender dessa leitura.

O fluxo de interface é guiado por automação, explicitamente identificado.
Diálogos podem abrir fora da janela capturada; os efeitos e cancelamentos
são conferidos pelas asserções e pela mudança efetiva da dívida. Os testes
são mostrados em recortes identificados, com as fontes completas preservadas.

Não há nova aprovação do auditor independente: o parecer original e as
correções posteriores continuam registrados nos documentos do projeto.
