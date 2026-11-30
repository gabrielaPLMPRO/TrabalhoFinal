# Ensaio do pacote em extração limpa

Data: 26/11/2026. Pacote de revisão criado por `scripts/empacotar-entrega.py`
com 290 arquivos cobertos por manifesto SHA-256. Hash do ZIP ensaiado:
`e2a77cb6a7e36b84fbc29f6bae1898590ed11ac0a46cc82abdfc4fe160ea6150`.

O pacote foi extraído em uma pasta nova:
`.tools/validacao-pacote/TrabalhoFinal`. A partir dessa raiz foi executado
`mvn -B clean test`, usando JDK/Maven instalados localmente e o banco exclusivo
de testes. Não foram copiados arquivos compilados da raiz original.

Resultado concluído às 21h10: **104 execuções aprovadas, zero falhas/erros**,
com 175 casos BDD excluídos pelo filtro. Os XML `TEST-*.xml` e `maven.log`
desta pasta pertencem a essa execução. A propriedade `user.dir` dos XML
confirma a raiz da extração limpa, em vez da pasta de trabalho original.

Este ensaio verifica integridade, fontes/recursos presentes e capacidade de
compilar/executar testes na extração. Não representa instalação independente
em outro computador físico: JDK, Maven, cache de dependências e PostgreSQL
continuam sendo os desta máquina. A instalação das ferramentas e a criação
de bases em uma máquina nova precisam seguir o README principal.

O ZIP é uma revisão, anterior às complementações documentais e à gravação
dos testes. Atualizações posteriores exigem novo manifesto e uma nova
verificação do pacote final. Não houve publicação ou push.
