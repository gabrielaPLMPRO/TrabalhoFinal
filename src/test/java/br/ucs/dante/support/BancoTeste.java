package br.ucs.dante.support;

import br.ucs.dante.model.Cliente;
import br.ucs.dante.model.Consumo;
import br.ucs.dante.model.Produto;
import br.ucs.dante.repository.*;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.sql.Connection;

/** Fixtures com PostgreSQL real; nunca aceita a URL da aplicação. */
public final class BancoTeste implements AutoCloseable {
    private final DatabaseConnection database;
    private final List<Integer> clientes = new ArrayList<>();
    private final List<Integer> produtos = new ArrayList<>();

    public BancoTeste() {
        String url = System.getenv("DANTE_TEST_DB_URL");
        if (!"jdbc:postgresql://localhost:5432/dante_squash_test".equals(url)) {
            throw new IllegalStateException("Configure somente o banco exclusivo dante_squash_test.");
        }
        database = new DatabaseConnection(url, System.getenv("DANTE_TEST_DB_USER"),
            System.getenv("DANTE_TEST_DB_PASSWORD"));
    }

    public DatabaseConnection database() { return database; }
    public DatabaseConnection databaseComFalhaNoCommit() {
        return new DatabaseConnection(System.getenv("DANTE_TEST_DB_URL"),
            System.getenv("DANTE_TEST_DB_USER"), System.getenv("DANTE_TEST_DB_PASSWORD")) {
            @Override public Connection conectar() throws SQLException {
                Connection real = super.conectar();
                return (Connection) Proxy.newProxyInstance(Connection.class.getClassLoader(),
                    new Class<?>[]{Connection.class}, (proxy, metodo, argumentos) -> {
                        if (metodo.getName().equals("commit")) {
                            throw new SQLException("Falha induzida no commit para testar rollback.");
                        }
                        try { return metodo.invoke(real, argumentos); }
                        catch (InvocationTargetException erro) { throw erro.getCause(); }
                    });
            }
        };
    }
    public void acompanharCliente(int codigo) { clientes.add(codigo); }
    public void acompanharProduto(int codigo) { produtos.add(codigo); }

    public Cliente cliente() throws SQLException {
        Cliente cliente = new Cliente(null, "Cliente de validação", null, null, null);
        new ClienteRepository(database).cadastrar(cliente);
        clientes.add(cliente.getCodigo());
        return cliente;
    }

    public Produto produto() throws SQLException {
        Produto produto = new Produto(null, "Produto de validação", new java.math.BigDecimal("10.0"), "UN");
        return salvarProduto(produto);
    }

    public Produto salvarProduto(Produto produto) throws SQLException {
        new ProdutoRepository(database).cadastrar(produto);
        produtos.add(produto.getCodigo());
        return produto;
    }

    public Consumo consumo(int cliente, int produto, boolean pago) throws SQLException {
        Consumo consumo = new Consumo(cliente, LocalDate.of(2026, 11, 26), null,
            produto, 2, new java.math.BigDecimal("10.0"), pago);
        return new ConsumoRepository(database).cadastrar(consumo);
    }

    @Override
    public void close() throws SQLException {
        try (var connection = database.conectar()) {
            connection.setAutoCommit(false);
            try {
                for (Integer cliente : clientes) {
                    for (String tabela : List.of("recebimento_efeitos", "recebimentos", "mensalidade_cobrancas", "mensalidades", "consumossauna", "horariossquash", "pagamentos", "consumos", "clientes")) {
                        String coluna = tabela.equals("clientes") ? "codigo" : (tabela.equals("recebimento_efeitos") ? "pagamento_cliente" : "codigo_cliente");
                        try (var ps = connection.prepareStatement("DELETE FROM " + tabela + " WHERE " + coluna + " = ?")) {
                            ps.setInt(1, cliente); ps.executeUpdate();
                        }
                    }
                }
                for (Integer produto : produtos) {
                    try (var ps = connection.prepareStatement("DELETE FROM produtos WHERE codigo = ?")) {
                        ps.setInt(1, produto); ps.executeUpdate();
                    }
                }
                connection.commit();
            } catch (SQLException erro) { connection.rollback(); throw erro; }
        }
    }
}
