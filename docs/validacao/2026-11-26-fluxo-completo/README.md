# Gravação real do fluxo com recebimento e estorno

Gravada localmente em 26/11/2026 para revisão e demonstração da Entrega 2.
O arquivo `revisao-interface.mp4` captura somente a janela JavaFX da aplicação,
com FFmpeg, sem áudio. Não há telas simuladas nem publicação externa.

O teste `TelaLoaderTest#deveExecutarFluxoPrincipalPelaInterfaceComPostgresql`
passou: um teste executado, zero falhas/erros. XML, log, sete capturas e
`resultado-gravacao.json` identificam a mesma sessão. Os dados são fictícios
e os registros de teste são removidos ao término.

O fluxo cria cliente/produto, registra duas unidades de R$ 12,50, recebe
R$ 20,00 com desconto de R$ 5,00, verifica dívida zero, testa cancelamentos
e estorna com motivo. Ao final, a dívida volta a R$ 25,00 e o pagamento
permanece no histórico como estornado. Consultas reais conferem os efeitos.

A gravação foi feita para permitir revisar o software funcionando e comprovar
a integração da decisão D-06. Não substitui as verificações de concorrência,
rollback e integridade da suíte completa. Diálogos modais podem ocupar janelas
separadas; o teste verifica suas respostas e a gravação mostra o estado final.

Para reproduzir, configure o banco de testes e execute
`scripts/gravar-revisao.ps1 -Ffmpeg C:/caminho/ffmpeg.exe`. Cada execução usa
pasta nova em `target`, evitando misturar capturas antigas. A tentativa anterior
com erro de sincronização do gravador está preservada em
`../2026-11-26-estorno/gravacao-antes`, sem ser contada como aprovação.
