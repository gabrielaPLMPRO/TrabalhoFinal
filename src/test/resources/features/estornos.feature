# language: pt
@US04 @estornos @automatizado
Funcionalidade: Corrigir recebimentos por estorno com histórico
  Como atendente
  Eu quero estornar um recebimento incorreto sem apagar seu histórico
  Para restaurar a conta do cliente de forma consistente

  # Regras confirmadas pelo usuário em 26/11/2026, decisão D-06.
  Contexto:
    Dado que um cliente possui consumos em aberto no total de 100,00 reais

  Cenário: Estornar recebimento integral preservando o histórico
    Dado que foi confirmado um recebimento de 100,00 reais com desconto de 0,00 reais
    Quando solicito seu estorno com motivo "Lançamento incorreto"
    Então a dívida do cliente deve voltar a 100,00 reais
    E o pagamento original deve permanecer no histórico como estornado
    E o motivo "Lançamento incorreto" e o instante do estorno devem ficar registrados

  Cenário: Estornar recebimento parcial com desconto e saldo
    Dado que foi confirmado um recebimento de 40,00 reais com desconto de 10,00 reais
    Quando solicito seu estorno com motivo "Valor informado incorretamente"
    Então a dívida do cliente deve voltar a 100,00 reais
    E somente os consumos anteriores devem continuar na conta ativa
    E os ajustes revertidos devem permanecer identificados no histórico

  Cenário: Impedir estorno de recebimento anterior a outro ainda ativo
    Dado que foram confirmados recebimentos de 40,00 e 60,00 reais nessa ordem
    Quando tento estornar o primeiro recebimento
    Então devo ser orientado a estornar primeiro o mais recente
    E a conta e os históricos devem permanecer inalterados

  Cenário: Estornar sucessivamente do mais recente para o mais antigo
    Dado que foram confirmados recebimentos de 40,00 e 60,00 reais nessa ordem
    Quando estorno os recebimentos na ordem inversa de confirmação
    Então a dívida do cliente deve voltar a 100,00 reais
    E os dois pagamentos devem permanecer no histórico como estornados

  Cenário: Impedir novo estorno de um recebimento já estornado
    Dado que um recebimento integral já foi estornado
    Quando solicito novamente seu estorno
    Então o novo estorno deve ser rejeitado por já ter sido realizado
    E a conta e os históricos devem permanecer inalterados

  Cenário: Preservar toda a situação anterior quando o estorno falha
    Dado que foi confirmado um recebimento de 40,00 reais com desconto de 10,00 reais
    E que ocorre uma falha na confirmação do estorno
    Quando solicito seu estorno com motivo "Correção do recebimento"
    Então o estorno não deve ser confirmado
    E a conta e os históricos devem permanecer inalterados

  Esquema do Cenário: Rejeitar excedente sem gerar crédito nem alterar dados
    Quando tento receber <valor>,00 reais com desconto de <desconto>,00 reais
    Então o recebimento deve ser rejeitado por exceder a dívida
    E a conta e os históricos devem permanecer inalterados

    Exemplos:
      | valor | desconto |
      | 101   | 0        |
      | 95    | 10       |

  Cenário: Exigir motivo válido para o estorno
    Dado que foi confirmado um recebimento de 100,00 reais com desconto de 0,00 reais
    Quando solicito seu estorno com motivo ""
    Então o estorno deve ser rejeitado por falta de motivo
    E a conta e os históricos devem permanecer inalterados
