# Verificação do pacote final

O ZIP identificado em `resultado.json` foi extraído em pasta nova e compilado
do zero. Os XML confirmam `user.dir` na raiz extraída e 130 execuções aprovadas,
incluindo 57 BDD, com 172 casos fora do filtro e zero falhas/erros.

Todos os 439 arquivos do manifesto foram comparados entre ZIP, extração e
workspace. A integridade CRC também foi conferida. O ZIP contém fontes,
testes, Gherkin/passos, SQL/migração, instruções de dependências, relatório e
vídeo. Não contém .tools, .git, target ou credenciais locais.

Este registro permanece fora do ZIP para evitar circularidade de hashes.
Foi utilizada a mesma máquina física e o mesmo servidor PostgreSQL de testes,
com JDK/Maven e cache de dependências externos à extração. Portanto não é
evidência de instalação offline ou teste em outro computador físico.

O núcleo entregue inclui Clientes, Produtos, Consumos e Pagamentos com
recebimento e estorno. Demais módulos estão explicitamente descritos como
continuidade no relatório. A revisão de autoria pelos integrantes permanece
necessária. Nada foi enviado ou publicado.
