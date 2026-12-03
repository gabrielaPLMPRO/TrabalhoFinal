package br.ucs.dante.model;

import java.math.BigDecimal;
import java.util.List;

public record FichaCliente(int codigo,String nome,List<Reserva> reservas,List<Consumo> consumos,BigDecimal divida) {
    public FichaCliente { reservas=List.copyOf(reservas);consumos=List.copyOf(consumos); }
}
