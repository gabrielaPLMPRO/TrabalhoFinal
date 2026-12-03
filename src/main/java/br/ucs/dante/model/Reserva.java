package br.ucs.dante.model;

import java.time.LocalTime;
import java.util.List;

public record Reserva(int dia, LocalTime inicio, int duracao, int quadra, boolean jogo, List<Integer> clientes) {
    public Reserva { clientes = clientes == null ? List.of() : List.copyOf(clientes); }
    public LocalTime fim() { return inicio.plusMinutes(duracao); }
    @Override public String toString() {
        return "Dia " + dia + " | " + inicio + "–" + fim() + " | Quadra " + quadra
            + (jogo ? " | Jogo | " : " | Aula | ") + clientes;
    }
}
