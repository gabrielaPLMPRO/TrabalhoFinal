package br.ucs.dante.repository;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;

/** Convenções compartilhadas de bloqueio e identificação financeira. */
final class TransacaoFinanceira {
    void bloquearCliente(Connection connection, int cliente) throws SQLException {
        try (var ps = connection.prepareStatement("SELECT pg_advisory_xact_lock(2026, ?)")) {
            ps.setInt(1, 3); ps.execute();
            ps.setInt(1, 4); ps.execute();
        }
        try (var ps = connection.prepareStatement("SELECT codigo FROM clientes WHERE codigo = ? AND codigo > 0 FOR UPDATE")) {
            ps.setInt(1, cliente);
            try (var rs = ps.executeQuery()) {
                if (!rs.next()) { throw new IllegalArgumentException("Cliente não encontrado."); }
            }
        }
    }

    int dataNumero(LocalDate data) {
        return data.getYear() * 10000 + data.getMonthValue() * 100 + data.getDayOfMonth();
    }

    void rollback(Connection connection, Exception erro) {
        try { connection.rollback(); }
        catch (SQLException falha) { erro.addSuppressed(falha); }
    }
}
