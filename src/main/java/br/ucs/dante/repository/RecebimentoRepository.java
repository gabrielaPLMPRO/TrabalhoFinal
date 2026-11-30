package br.ucs.dante.repository;

import br.ucs.dante.model.Pagamento;
import br.ucs.dante.model.ResultadoRecebimento;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Objects;

/** Pagamento, quitação, desconto e eventual saldo são uma única transação. */
public final class RecebimentoRepository {
    private final DatabaseConnection database;
    private final TransacaoFinanceira transacao = new TransacaoFinanceira();

    public RecebimentoRepository(DatabaseConnection database) {
        this.database = Objects.requireNonNull(database);
    }

    public ResultadoRecebimento receberDentroDaDivida(int cliente, LocalDate data,
            BigDecimal valor, BigDecimal desconto) throws SQLException {
        try (Connection connection = database.conectar()) {
            connection.setAutoCommit(false);
            try {
                // Mesma ordem dos cadastros existentes, antes de bloquear o cliente.
                // Evita o ciclo entre advisory locks e a verificação de FK dos inserts.
                transacao.bloquearCliente(connection, cliente);
                BigDecimal divida = BigDecimal.ZERO;
                try (var ps = connection.prepareStatement("""
                    SELECT quantidade, valor FROM consumos
                    WHERE codigo_cliente = ? AND pago = FALSE FOR UPDATE
                    """)) {
                    ps.setInt(1, cliente);
                    try (var rs = ps.executeQuery()) {
                        while (rs.next()) {
                            divida = divida.add(rs.getBigDecimal("valor")
                                .multiply(BigDecimal.valueOf(rs.getInt("quantidade"))));
                        }
                    }
                }
                divida = divida.setScale(2, RoundingMode.HALF_UP);
                if (divida.signum() <= 0) { throw new IllegalArgumentException("O cliente não possui dívida em aberto."); }
                if (valor.add(desconto).compareTo(divida) > 0) {
                    throw new IllegalArgumentException("O valor recebido somado ao desconto não pode ultrapassar a dívida.");
                }
                BigDecimal saldo = divida.subtract(valor).subtract(desconto);
                int dataNumero = transacao.dataNumero(data);
                int sequenciaPagamento = proximaSequencia(connection, "pagamentos", cliente, dataNumero);
                try (var ps = connection.prepareStatement("""
                    INSERT INTO pagamentos(codigo_cliente, data, sequencia, valor, pagto_total)
                    VALUES (?, ?, ?, ?, ?)
                    """)) {
                    ps.setInt(1, cliente); ps.setInt(2, dataNumero); ps.setInt(3, sequenciaPagamento);
                    ps.setBigDecimal(4, valor); ps.setBoolean(5, saldo.signum() == 0); ps.executeUpdate();
                }
                try (var ps = connection.prepareStatement("""
                    INSERT INTO recebimentos(codigo_cliente, data, sequencia,
                        divida_anterior, valor_recebido, desconto, saldo_gerado)
                    VALUES (?, ?, ?, ?, ?, ?, ?)
                    """)) {
                    ps.setInt(1, cliente); ps.setInt(2, dataNumero); ps.setInt(3, sequenciaPagamento);
                    ps.setBigDecimal(4, divida); ps.setBigDecimal(5, valor);
                    ps.setBigDecimal(6, desconto); ps.setBigDecimal(7, saldo); ps.executeUpdate();
                }
                try (var ps = connection.prepareStatement("""
                    INSERT INTO recebimento_efeitos(pagamento_cliente, pagamento_data, pagamento_sequencia,
                        consumo_cliente, consumo_data, consumo_sequencia, tipo, codigo_produto,
                        quantidade, valor, pago_antes, pago_depois)
                    SELECT ?, ?, ?, codigo_cliente, data, sequencia, 'QUITADO', codigo_produto,
                           quantidade, valor, pago, TRUE
                    FROM consumos WHERE codigo_cliente = ? AND pago = FALSE
                    """)) {
                    ps.setInt(1, cliente); ps.setInt(2, dataNumero); ps.setInt(3, sequenciaPagamento);
                    ps.setInt(4, cliente); ps.executeUpdate();
                }
                try (var ps = connection.prepareStatement("UPDATE consumos SET pago = TRUE WHERE codigo_cliente = ? AND pago = FALSE")) {
                    ps.setInt(1, cliente); ps.executeUpdate();
                }
                if (desconto.signum() > 0) { inserirAjuste(connection, cliente, dataNumero, sequenciaPagamento, desconto.negate(), true, "DESCONTO"); }
                if (saldo.signum() > 0) { inserirAjuste(connection, cliente, dataNumero, sequenciaPagamento, saldo, false, "SALDO"); }
                connection.commit();
                Pagamento pagamento = new Pagamento(cliente, data, sequenciaPagamento,
                    valor.doubleValue(), saldo.signum() == 0);
                pagamento.setRastreado(true);
                pagamento.setDesconto(desconto.doubleValue());
                return new ResultadoRecebimento(pagamento, divida, desconto, saldo);
            } catch (SQLException | RuntimeException erro) {
                transacao.rollback(connection, erro);
                throw erro;
            }
        }
    }

    private int proximaSequencia(Connection connection, String tabela, int cliente, int data) throws SQLException {
        if (tabela.equals("consumos")) {
            try (var ps = connection.prepareStatement("""
                SELECT GREATEST(
                    COALESCE((SELECT MAX(sequencia) FROM consumos WHERE codigo_cliente = ? AND data = ?), 0),
                    COALESCE((SELECT MAX(consumo_sequencia) FROM recebimento_efeitos WHERE consumo_cliente = ? AND consumo_data = ?), 0)
                ) + 1
                """)) {
                ps.setInt(1, cliente); ps.setInt(2, data); ps.setInt(3, cliente); ps.setInt(4, data);
                try (var rs = ps.executeQuery()) { rs.next(); return rs.getInt(1); }
            }
        }
        // Identificador fornecido somente pelos dois pontos fixos desta classe.
        try (var ps = connection.prepareStatement("SELECT COALESCE(MAX(sequencia), 0) + 1 FROM " + tabela
                + " WHERE codigo_cliente = ? AND data = ?")) {
            ps.setInt(1, cliente); ps.setInt(2, data);
            try (var rs = ps.executeQuery()) { rs.next(); return rs.getInt(1); }
        }
    }

    private void inserirAjuste(Connection connection, int cliente, int data, int pagamento,
            BigDecimal valor, boolean pago, String tipo)
            throws SQLException {
        int sequencia = proximaSequencia(connection, "consumos", cliente, data);
        try (var ps = connection.prepareStatement("""
            INSERT INTO consumos(codigo_cliente, data, sequencia, codigo_produto, quantidade, valor, pago)
            VALUES (?, ?, ?, 0, 1, ?, ?)
            """)) {
            ps.setInt(1, cliente); ps.setInt(2, data); ps.setInt(3, sequencia);
            ps.setBigDecimal(4, valor); ps.setBoolean(5, pago); ps.executeUpdate();
        }
        try (var ps = connection.prepareStatement("""
            INSERT INTO recebimento_efeitos(pagamento_cliente, pagamento_data, pagamento_sequencia,
                consumo_cliente, consumo_data, consumo_sequencia, tipo, codigo_produto,
                quantidade, valor, pago_antes, pago_depois)
            VALUES (?, ?, ?, ?, ?, ?, ?, 0, 1, ?, NULL, ?)
            """)) {
            ps.setInt(1, cliente); ps.setInt(2, data); ps.setInt(3, pagamento);
            ps.setInt(4, cliente); ps.setInt(5, data); ps.setInt(6, sequencia);
            ps.setString(7, tipo); ps.setBigDecimal(8, valor); ps.setBoolean(9, pago); ps.executeUpdate();
        }
    }

    public BigDecimal consultarDivida(int cliente) throws SQLException {
        BigDecimal total = BigDecimal.ZERO;
        try (var connection = database.conectar();
             var ps = connection.prepareStatement("SELECT quantidade, valor FROM consumos WHERE codigo_cliente = ? AND pago = FALSE")) {
            ps.setInt(1, cliente);
            try (var rs = ps.executeQuery()) {
                while (rs.next()) {
                    total = total.add(rs.getBigDecimal("valor").multiply(BigDecimal.valueOf(rs.getInt("quantidade"))));
                }
            }
        }
        return total.setScale(2, RoundingMode.HALF_UP);
    }
}
