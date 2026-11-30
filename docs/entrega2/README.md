# Preparação dos materiais da Entrega 2

Situação em 26/11/2026: núcleo de Clientes, Produtos, Consumos e Pagamentos
validado com 130 testes/casos aprovados, incluindo 57 BDD. Recebimento e
estorno estão integrados à interface; excedentes são rejeitados sem efeitos.
As regras aprovadas e sua justificativa estão na decisão D-06.
Não se declara migração de todos os módulos históricos.

Consulte a [matriz de exigências e evidências](MATRIZ_DE_ENTREGA.md) e o
[ensaio em extração limpa](../validacao/2026-11-26-pacote/README.md).

## Relatório técnico

- [PDF de revisão](../../output/pdf/relatorio-tecnico-revisao.pdf).
- [HTML editável para revisão](../../output/pdf/relatorio-tecnico-revisao.html).

O relatório contém os oito tópicos exigidos, declaração de IA, rastreabilidade,
resultados calculados dos XML e limitações. As oito páginas foram renderizadas
e inspecionadas visualmente. As referências da
Entrega 1 foram preservadas e a especificação BDD posterior é identificada
como complementação, sem atribuição retroativa ao documento anterior.

Para regenerar, instale `reportlab` e `pymupdf` em um ambiente Python e execute:

```powershell
python scripts/gerar-relatorio.py
```

O parâmetro `--evidencias` seleciona a pasta com os XML completos da execução
que deve constar do relatório. A pasta local `.tools/relatorio`, quando existe,
é usada pelo gerador; ela não entra no pacote.

## ZIP reproduzível

Arquivo: `output/entrega2/TrabalhoFinal-Entrega2.zip`; o `.sha256` ao lado
identifica sua versão exata. O registro de teste da extração final fica fora
do ZIP em `output/entrega2/validacao-pacote-final`, evitando alterar o pacote
depois de conferir seu hash. O ZIP antigo com sufixo `revisao` é histórico.

```powershell
python scripts/empacotar-entrega.py --extrair-para .tools/nova-validacao-pacote
```

O ZIP inclui fontes atuais e legado de referência, recursos, testes, features,
scripts, SQL, documentação, evidências, gravação de revisão e relatório.
Dependências Maven são declaradas no POM; a instalação de Java/Maven/PostgreSQL
e sua configuração estão no README principal. `.tools`, `.git`, `target`,
credenciais locais e caches Python ficam fora do pacote. O arquivo possui
manifesto SHA-256 de cada membro e verificação de integridade do ZIP.

A opção de extração exige uma pasta nova e não sobrescreve uma extração
existente. O ensaio da extração limpa nesta mesma máquina deverá ser registrado
separadamente; ele não equivale a uma validação em outro computador físico.

## Vídeo

O [vídeo composto](../../output/entrega2/demonstracao-entrega2.mp4) reúne
contextualização, aplicação funcionando (cadastros, consumo, recebimento e
estorno), execução real da suíte completa e do BDD e explicação das melhorias.
É um vídeo sem áudio, com cartões explicativos e capturas reais, produzido
para revisão local. O [roteiro e a reprodução](video/README.md) identificam
as fontes e os limites. Nada foi publicado ou enviado a plataformas de vídeo.

## Revisão final ainda necessária

- Conferir os materiais com os integrantes e validar em outro computador.
- Manter as limitações funcionais explícitas, inclusive módulos não migrados.
