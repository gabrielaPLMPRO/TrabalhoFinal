package br.ucs.dante.model;

import java.math.BigDecimal;
import java.util.List;

public record ResumoFinanceiro(List<Linha> categorias,BigDecimal recebido,BigDecimal descontos) {
    public ResumoFinanceiro { categorias=List.copyOf(categorias); }
    public record Linha(String categoria,BigDecimal quitado,BigDecimal aberto) {}
}
