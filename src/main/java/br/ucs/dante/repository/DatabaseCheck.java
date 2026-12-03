
package br.ucs.dante.repository;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.SQLException;
import java.util.List;

public class DatabaseCheck {

    private final DatabaseConnection database;

    public DatabaseCheck(DatabaseConnection database) {
        this.database = database;
    }

    public String verificar() throws SQLException {

        String sql = "SELECT current_database()";

        try (
            Connection conexao = database.conectar();
            Statement statement = conexao.createStatement();
            ResultSet resultado = statement.executeQuery(sql)
        ) {
            if (resultado.next()) {
                String nome = resultado.getString(1);
                verificarEstrutura(conexao);
                return nome;
            }

            throw new IllegalStateException(
                "O banco não retornou um resultado."
            );
        }
    }

    private void verificarEstrutura(Connection conexao) throws SQLException {
        List<String> consultas = List.of(
            "SELECT codigo, nome, cpf, dataaniversario, telefone FROM clientes LIMIT 0",
            "SELECT codigo, descricao, preco, unidade FROM produtos LIMIT 0",
            "SELECT codigo_cliente, data, sequencia, codigo_produto, quantidade, valor, pago FROM consumos LIMIT 0",
            "SELECT codigo_cliente, data, sequencia, valor, pagto_total FROM pagamentos LIMIT 0",
            "SELECT codigo_cliente, data, sequencia, nome, conta_id FROM consumossauna LIMIT 0",
            "SELECT dia, horario, quadra, codigo_cliente, jogo, duracao FROM horariossquash LIMIT 0",
            "SELECT id,data,nome FROM sauna_contas LIMIT 0",
            "SELECT codigo_cliente,dia,horario,quadra,mes,ano,tipo,consumo_data,consumo_sequencia FROM mensalidade_cobrancas LIMIT 0",
            "SELECT codigo_cliente, dia, horario, quadra, mes, ano FROM mensalidades LIMIT 0",
            "SELECT codigo, valorsauna, valoraulasquash, vencimento1, valorsquashmensal1, vencimento2, valorsquashmensal2, vencimento3, valorsquashmensal3 FROM valores LIMIT 0",
            "SELECT codigo_cliente, data, sequencia, ordem, divida_anterior, valor_recebido, desconto, saldo_gerado, confirmado_em, estornado_em, motivo_estorno FROM recebimentos LIMIT 0",
            "SELECT pagamento_cliente, pagamento_data, pagamento_sequencia, consumo_cliente, consumo_data, consumo_sequencia, tipo, codigo_produto, quantidade, valor, pago_antes, pago_depois FROM recebimento_efeitos LIMIT 0");
        try (Statement statement = conexao.createStatement()) {
            for (String consulta : consultas) {
                try (ResultSet ignorado = statement.executeQuery(consulta)) { /* Valida tabelas e colunas. */ }
            }
            try (ResultSet tipos = statement.executeQuery("""
                SELECT count(*) FROM information_schema.columns
                WHERE table_schema=current_schema() AND data_type='numeric'
                  AND (table_name,column_name) IN (('produtos','preco'),('consumos','valor'),
                    ('pagamentos','valor'),('recebimento_efeitos','valor'),
                    ('recebimentos','divida_anterior'),('recebimentos','valor_recebido'),
                    ('recebimentos','desconto'),('recebimentos','saldo_gerado'),
                    ('valores','valorsauna'),('valores','valoraulasquash'),
                    ('valores','valorsquashmensal1'),('valores','valorsquashmensal2'),('valores','valorsquashmensal3'))
                """)) {
                tipos.next();
                if (tipos.getInt(1) != 13) {
                    throw new BancoIncompletoException("Aplique as migrações de database/migrations com scripts/atualizar-banco.ps1: dinheiro deve usar numeric.");
                }
            }
            try (ResultSet basicos = statement.executeQuery("""
                SELECT EXISTS(SELECT 1 FROM clientes WHERE codigo = 0)
                    AND (SELECT count(*) FROM produtos WHERE codigo IN (-3, -2, -1, 0, 1)) = 5
                """)) {
                basicos.next();
                if (!basicos.getBoolean(1)) {
                    throw new BancoIncompletoException("Dados internos básicos ausentes. Prepare o banco antes de iniciar.");
                }
            }
        } catch (SQLException erro) {
            if ("42P01".equals(erro.getSQLState()) || "42703".equals(erro.getSQLState())) {
                throw new BancoIncompletoException("Esquema incompleto. Confira as tabelas e colunas do banco.", erro);
            }
            throw erro;
        }
    }
}
