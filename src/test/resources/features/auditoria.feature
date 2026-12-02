# language: pt
@auditoria @automatizado
Funcionalidade: Preservar integridade após as correções da auditoria
  Como responsável pelo atendimento
  Eu quero preservar cadastros e valores confirmados
  Para manter o sistema disponível e permitir correções financeiras exatas

  @US02
  Cenário: Preservar o produto interno necessário à inicialização
    Dado que o produto interno Sauna está disponível e sem consumos
    Quando solicito excluir o produto interno Sauna
    Então a exclusão deve ser recusada e o atendimento deve continuar disponível

  @US01
  Cenário: Preservar o primeiro cadastro quando dois atendentes escolhem o mesmo código
    Dado que dois atendentes iniciaram um cadastro de cliente com o mesmo código livre
    Quando os dois confirmam os novos cadastros
    Então o segundo cadastro deve ser recusado sem sobrescrever o primeiro cliente

  @US04
  Cenário: Estornar recebimento de valor alto preservando um centavo de saldo
    Dado que a dívida decimal do cliente é de 100000000000000,00 reais
    Quando confirmo um recebimento decimal de 99999999999999,99 reais sem desconto
    Então o saldo decimal deve ser de 0,01 real e o pagamento deve manter todos os centavos
    E o estorno desse recebimento deve restaurar a dívida decimal original
