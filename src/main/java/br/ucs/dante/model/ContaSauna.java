package br.ucs.dante.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ContaSauna(long id, LocalDate data, String nome, BigDecimal total, boolean paga) {
    @Override public String toString() { return nome + " | R$ " + total.toPlainString() + (paga ? " | Paga" : " | Em aberto"); }
}
