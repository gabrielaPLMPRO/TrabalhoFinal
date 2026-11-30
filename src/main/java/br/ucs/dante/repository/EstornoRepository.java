package br.ucs.dante.repository;

import br.ucs.dante.model.ResultadoEstorno;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Reverte somente o recebimento ativo mais recente, preservando sua trilha. */
public final class EstornoRepository {
    private final DatabaseConnection database;
    private final TransacaoFinanceira transacao = new TransacaoFinanceira();

    public EstornoRepository(DatabaseConnection database) { this.database = Objects.requireNonNull(database); }

    public ResultadoEstorno estornarMaisRecente(int cliente, LocalDate data, int sequencia, String motivo)
            throws SQLException {
        try (Connection connection = database.conectar()) {
            connection.setAutoCommit(false);
            try {
                transacao.bloquearCliente(connection, cliente);
                int dataNumero = transacao.dataNumero(data);
                long ordem = conferirRecebimento(connection, cliente, dataNumero, sequencia);
                try (var ps = connection.prepareStatement("""
                    SELECT ordem FROM recebimentos WHERE codigo_cliente = ? AND estornado_em IS NULL
                    ORDER BY ordem DESC LIMIT 1
                    """)) {
                    ps.setInt(1, cliente);
                    try (var rs = ps.executeQuery()) {
                        if (!rs.next() || rs.getLong(1) != ordem) {
                            throw new IllegalStateException("Estorne primeiro os recebimentos mais recentes deste cliente.");
                        }
                    }
                }
                List<Efeito> efeitos = carregarEfeitos(connection, cliente, dataNumero, sequencia);
                if (efeitos.isEmpty()) { throw new IllegalStateException("A trilha de efeitos do recebimento está incompleta."); }
                conferirTrilha(connection, cliente, dataNumero, sequencia, efeitos);
                int reabertos = 0, retirados = 0;
                for (Efeito efeito : efeitos) {
                    if (efeito.tipo().equals("QUITADO")) {
                        try (var ps = connection.prepareStatement("""
                            UPDATE consumos SET pago = ?
                            WHERE codigo_cliente = ? AND data = ? AND sequencia = ?
                              AND codigo_produto = ? AND quantidade = ? AND valor = ? AND pago = ?
                            """)) {
                            ps.setBoolean(1, efeito.pagoAntes());
                            preencherEfeito(ps, 2, efeito);
                            if (ps.executeUpdate() != 1) { throw divergencia(); }
                        }
                        reabertos++;
                    } else {
                        try (var ps = connection.prepareStatement("""
                            DELETE FROM consumos WHERE codigo_cliente = ? AND data = ? AND sequencia = ?
                              AND codigo_produto = ? AND quantidade = ? AND valor = ? AND pago = ?
                            """)) {
                            preencherEfeito(ps, 1, efeito);
                            if (ps.executeUpdate() != 1) { throw divergencia(); }
                        }
                        retirados++;
                    }
                }
                try (var ps = connection.prepareStatement("""
                    UPDATE recebimentos SET estornado_em = clock_timestamp(), motivo_estorno = ?
                    WHERE codigo_cliente = ? AND data = ? AND sequencia = ? AND estornado_em IS NULL
                    """)) {
                    ps.setString(1, motivo); ps.setInt(2, cliente); ps.setInt(3, dataNumero); ps.setInt(4, sequencia);
                    if (ps.executeUpdate() != 1) { throw divergencia(); }
                }
                BigDecimal divida = BigDecimal.ZERO;
                try (var ps = connection.prepareStatement("SELECT quantidade, valor FROM consumos WHERE codigo_cliente = ? AND pago = FALSE")) {
                    ps.setInt(1, cliente);
                    try (var rs = ps.executeQuery()) {
                        while (rs.next()) { divida = divida.add(rs.getBigDecimal("valor").multiply(BigDecimal.valueOf(rs.getInt("quantidade")))); }
                    }
                }
                connection.commit();
                return new ResultadoEstorno(cliente, data, sequencia, reabertos, retirados,
                    divida.setScale(2, RoundingMode.HALF_UP));
            } catch (SQLException | RuntimeException erro) {
                transacao.rollback(connection, erro);
                throw erro;
            }
        }
    }

    private long conferirRecebimento(Connection connection, int cliente, int data, int sequencia) throws SQLException {
        try (var ps = connection.prepareStatement("""
            SELECT r.ordem, r.estornado_em, r.valor_recebido, r.saldo_gerado, p.valor, p.pagto_total
            FROM recebimentos r JOIN pagamentos p USING (codigo_cliente, data, sequencia)
            WHERE r.codigo_cliente = ? AND r.data = ? AND r.sequencia = ? FOR UPDATE OF r, p
            """)) {
            ps.setInt(1, cliente); ps.setInt(2, data); ps.setInt(3, sequencia);
            try (var rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalStateException("Recebimento sem trilha de quitação. Não é possível inferir um estorno automático.");
                }
                if (rs.getObject("estornado_em") != null) { throw new IllegalStateException("Este recebimento já foi estornado."); }
                if (rs.getBigDecimal("valor_recebido").compareTo(rs.getBigDecimal("valor")) != 0
                        || (rs.getBigDecimal("saldo_gerado").signum() == 0) != rs.getBoolean("pagto_total")) {
                    throw divergencia();
                }
                return rs.getLong("ordem");
            }
        }
    }

    private List<Efeito> carregarEfeitos(Connection connection, int cliente, int data, int sequencia) throws SQLException {
        List<Efeito> efeitos = new ArrayList<>();
        try (var ps = connection.prepareStatement("""
            SELECT * FROM recebimento_efeitos WHERE pagamento_cliente = ?
              AND pagamento_data = ? AND pagamento_sequencia = ?
            ORDER BY consumo_data, consumo_sequencia
            """)) {
            ps.setInt(1, cliente); ps.setInt(2, data); ps.setInt(3, sequencia);
            try (var rs = ps.executeQuery()) {
                while (rs.next()) {
                    if (rs.getInt("consumo_cliente") != cliente) { throw divergencia(); }
                    efeitos.add(new Efeito(rs.getInt("consumo_cliente"), rs.getInt("consumo_data"),
                        rs.getInt("consumo_sequencia"), rs.getString("tipo"), rs.getInt("codigo_produto"),
                        rs.getInt("quantidade"), rs.getDouble("valor"),
                        rs.getBoolean("pago_antes"), rs.getBoolean("pago_depois")));
                }
            }
        }
        return efeitos;
    }

    private void conferirTrilha(Connection connection, int cliente, int data, int sequencia, List<Efeito> efeitos)
            throws SQLException {
        BigDecimal quitado = BigDecimal.ZERO, desconto = BigDecimal.ZERO, saldo = BigDecimal.ZERO;
        int descontos = 0, saldos = 0;
        for (Efeito efeito : efeitos) {
            if (efeito.quantidade() <= 0 || !Double.isFinite(efeito.valor())) { throw divergencia(); }
            BigDecimal valor = BigDecimal.valueOf(efeito.valor());
            switch (efeito.tipo()) {
                case "QUITADO" -> {
                    if (efeito.pagoAntes() || !efeito.pagoDepois()) { throw divergencia(); }
                    quitado = quitado.add(valor.multiply(BigDecimal.valueOf(efeito.quantidade())));
                }
                case "DESCONTO" -> {
                    if (efeito.produto() != 0 || efeito.quantidade() != 1 || !efeito.pagoDepois() || valor.signum() >= 0) { throw divergencia(); }
                    desconto = desconto.add(valor.negate()); descontos++;
                }
                case "SALDO" -> {
                    if (efeito.produto() != 0 || efeito.quantidade() != 1 || efeito.pagoDepois() || valor.signum() <= 0) { throw divergencia(); }
                    saldo = saldo.add(valor); saldos++;
                }
                default -> throw divergencia();
            }
        }
        try (var ps = connection.prepareStatement("""
            SELECT divida_anterior, desconto, saldo_gerado FROM recebimentos
            WHERE codigo_cliente = ? AND data = ? AND sequencia = ?
            """)) {
            ps.setInt(1, cliente); ps.setInt(2, data); ps.setInt(3, sequencia);
            try (var rs = ps.executeQuery()) {
                if (!rs.next() || descontos > 1 || saldos > 1
                        || quitado.setScale(2, RoundingMode.HALF_UP).compareTo(rs.getBigDecimal("divida_anterior")) != 0
                        || desconto.compareTo(rs.getBigDecimal("desconto")) != 0
                        || saldo.compareTo(rs.getBigDecimal("saldo_gerado")) != 0) {
                    throw divergencia();
                }
            }
        }
    }

    private void preencherEfeito(java.sql.PreparedStatement ps, int indice, Efeito efeito) throws SQLException {
        ps.setInt(indice, efeito.cliente()); ps.setInt(indice+1, efeito.data()); ps.setInt(indice+2, efeito.sequencia());
        ps.setInt(indice+3, efeito.produto()); ps.setInt(indice+4, efeito.quantidade());
        ps.setDouble(indice+5, efeito.valor()); ps.setBoolean(indice+6, efeito.pagoDepois());
    }

    private IllegalStateException divergencia() {
        return new IllegalStateException("Os registros divergem da trilha do recebimento. Nenhum estorno foi confirmado.");
    }

    private record Efeito(int cliente, int data, int sequencia, String tipo, int produto,
            int quantidade, double valor, boolean pagoAntes, boolean pagoDepois) { }
}
