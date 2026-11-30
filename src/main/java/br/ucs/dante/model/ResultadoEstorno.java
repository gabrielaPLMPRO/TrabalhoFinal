package br.ucs.dante.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ResultadoEstorno(int codigoCliente, LocalDate data, int sequencia,
        int consumosReabertos, int ajustesRetirados, BigDecimal dividaAtual) {
}
