package br.ucs.dante.model;

import java.math.BigDecimal;

public record Valores(BigDecimal sauna, BigDecimal aula, int vencimento1, BigDecimal mensal1,
        Integer vencimento2, BigDecimal mensal2, Integer vencimento3, BigDecimal mensal3) {
}
