package br.ucs.dante.model;

import java.math.BigDecimal;

/** Limite de representação da entrada: 22 inteiros e 8 decimais, sem ponto flutuante. */
public final class Dinheiro {
    public void validar(BigDecimal valor) {
        if (valor == null || valor.scale() > 8 || valor.scale() < -22
                || valor.precision() - valor.scale() > 22) {
            throw new IllegalArgumentException("Informe um valor com até 22 dígitos inteiros e 8 decimais.");
        }
    }
}
