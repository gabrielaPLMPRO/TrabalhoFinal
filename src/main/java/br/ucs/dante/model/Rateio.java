package br.ucs.dante.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Distribui o resto de centavos aos primeiros participantes, em ordem de código. */
public final class Rateio {
    public BigDecimal parcela(BigDecimal total,int participantes,int posicao) {
        if(total==null||total.signum()<0||participantes<1||posicao<0||posicao>=participantes)
            throw new IllegalArgumentException("Rateio inválido.");
        BigDecimal centavos=total.movePointRight(2).setScale(0,RoundingMode.UNNECESSARY);
        BigDecimal[] divisao=centavos.divideAndRemainder(BigDecimal.valueOf(participantes));
        return divisao[0].add(posicao<divisao[1].intValueExact()?BigDecimal.ONE:BigDecimal.ZERO).movePointLeft(2);
    }
}
