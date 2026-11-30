package br.ucs.dante.repository;

import br.ucs.dante.support.BancoTeste;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DatabaseCheckTest {
    @Test
    void deveAceitarEsquemaEDadosInternosCompletos() throws Exception {
        try (BancoTeste banco = new BancoTeste()) {
            assertEquals("dante_squash_test", new DatabaseCheck(banco.database()).verificar());
        }
    }

    @Test
    void deveRecusarEsquemaSemTabelasSemExporCredenciais() throws Exception {
        try (EsquemaIsolado esquema = new EsquemaIsolado(false)) {
            var erro = assertThrows(IllegalStateException.class,
                () -> new DatabaseCheck(esquema.database()).verificar());
            assertTrue(erro.getMessage().contains("Esquema incompleto"));
        }
    }

    @Test
    void deveRecusarColunaAusenteMesmoComTabelasPresentes() throws Exception {
        try (EsquemaIsolado esquema = new EsquemaIsolado(true)) {
            try (var connection = esquema.database().conectar(); var statement = connection.createStatement()) {
                statement.execute("ALTER TABLE produtos DROP COLUMN preco");
            }
            assertThrows(IllegalStateException.class, () -> new DatabaseCheck(esquema.database()).verificar());
        }
    }

    @Test
    void deveRecusarAusenciaDeProdutoInterno() throws Exception {
        try (EsquemaIsolado esquema = new EsquemaIsolado(true)) {
            try (var connection = esquema.database().conectar(); var statement = connection.createStatement()) {
                statement.execute("DELETE FROM produtos WHERE codigo = -3");
            }
            var erro = assertThrows(IllegalStateException.class,
                () -> new DatabaseCheck(esquema.database()).verificar());
            assertTrue(erro.getMessage().contains("Dados internos"));
        }
    }

    private class EsquemaIsolado implements AutoCloseable {
        private final BancoTeste banco = new BancoTeste();
        private final String nome = "validacao_" + UUID.randomUUID().toString().replace("-", "");
        private final DatabaseConnection database;

        EsquemaIsolado(boolean completo) throws Exception {
            try (var connection = banco.database().conectar(); var statement = connection.createStatement()) {
                statement.execute("CREATE SCHEMA " + nome);
            }
            database = new DatabaseConnection(System.getenv("DANTE_TEST_DB_URL"),
                System.getenv("DANTE_TEST_DB_USER"), System.getenv("DANTE_TEST_DB_PASSWORD")) {
                @Override public Connection conectar() throws SQLException {
                    Connection connection = super.conectar();
                    connection.setSchema(nome);
                    return connection;
                }
            };
            try {
                if (completo) {
                    try (var connection = database.conectar(); var statement = connection.createStatement()) {
                        statement.execute(Files.readString(Path.of("database/schema.sql")));
                    }
                }
            } catch (Exception erro) { close(); throw erro; }
        }

        DatabaseConnection database() { return database; }

        @Override public void close() throws SQLException {
            try (var connection = banco.database().conectar(); var statement = connection.createStatement()) {
                statement.execute("DROP SCHEMA " + nome + " CASCADE");
            }
        }
    }
}
