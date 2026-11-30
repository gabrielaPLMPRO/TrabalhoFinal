package br.ucs.dante.model;

import java.math.BigDecimal;

/** Resultado do recebimento, com valores monetários calculados em decimal. */
public record ResultadoRecebimento(Pagamento pagamento, BigDecimal dividaAnterior,
        BigDecimal desconto, BigDecimal saldoDevedor) {
}
