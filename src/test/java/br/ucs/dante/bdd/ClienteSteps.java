package br.ucs.dante.bdd;

import br.ucs.dante.model.Cliente;
import br.ucs.dante.repository.ClienteRepository;
import br.ucs.dante.repository.DatabaseConnection;
import br.ucs.dante.service.ClienteService;
import io.cucumber.java.After;
import io.cucumber.java.pt.Dado;
import io.cucumber.java.pt.Quando;
import io.cucumber.java.pt.Então;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

public class ClienteSteps {
    private DatabaseConnection database;
    private ClienteService service;
    private ClienteRepository repository;
    private Cliente cliente;
    private Exception falha;
    private String vinculo;
    private Integer produto;
    private int quantidadeAntes;
    private List<String> registrosAntes;
    private final List<Integer> clientesCriados = new ArrayList<>();

    @Dado("que o sistema está pronto para manter cadastros")
    public void preparar() throws SQLException {
        String url = System.getenv("DANTE_TEST_DB_URL");
        assertEquals("jdbc:postgresql://localhost:5432/dante_squash_test", url,
            "BDD de persistência exige o banco exclusivo de testes.");
        database = new DatabaseConnection(url, System.getenv("DANTE_TEST_DB_USER"),
            System.getenv("DANTE_TEST_DB_PASSWORD"));
        try (var connection = database.conectar()) {
            assertTrue(connection.isValid(5));
        }
        repository = new ClienteRepository(database);
        service = new ClienteService(repository);
        quantidadeAntes = service.listar().size();
    }

    @Dado("que informei o nome {string} sem informar um código")
    public void informarNome(String nome) {
        cliente = new Cliente(null, nome, null, null, null);
    }

    @Dado("que os demais dados do cliente são válidos")
    public void dadosValidos() { informarNome("Cliente BDD"); }

    @Dado("que o nome informado corresponde a {string}")
    public void nomeDeFronteira(String nome) {
        cliente.setNome(switch (nome) {
            case "ausente" -> null;
            case "vazio" -> "";
            case "apenas espaços" -> "   ";
            case "1 caractere não branco" -> "A";
            case "50 caracteres válidos" -> "A".repeat(50);
            case "51 caracteres válidos" -> "A".repeat(51);
            default -> throw new IllegalArgumentException("Exemplo desconhecido: " + nome);
        });
    }

    @Quando("solicito o cadastro do cliente")
    public void cadastrar() throws SQLException {
        try {
            service.cadastrar(cliente);
            clientesCriados.add(cliente.getCodigo());
        } catch (IllegalArgumentException erro) {
            falha = erro;
        }
    }

    @Então("o cliente deve receber um código positivo disponível")
    public void codigoGerado() {
        assertNull(falha);
        assertNotNull(cliente.getCodigo());
        assertTrue(cliente.getCodigo() > 0);
    }

    @Então("deve aparecer na consulta de clientes com o nome informado")
    public void consultar() throws SQLException {
        assertEquals(cliente.getNome(), service.buscarPorCodigo(cliente.getCodigo()).getNome());
        assertTrue(service.listar().stream().anyMatch(c -> c.getCodigo().equals(cliente.getCodigo())));
    }

    @Então("seus dados opcionais podem permanecer ausentes")
    public void opcionais() throws SQLException {
        Cliente salvo = service.buscarPorCodigo(cliente.getCodigo());
        assertNull(salvo.getCpf());
        assertNull(salvo.getTelefone());
        assertNull(salvo.getDataAniversario());
    }

    @Então("o cadastro deve ser {string}")
    public void resultadoCadastro(String resultado) throws SQLException {
        if (resultado.equals("aceito")) {
            codigoGerado();
            consultar();
        } else {
            assertEquals("rejeitado", resultado);
            assertInstanceOf(IllegalArgumentException.class, falha);
            assertNull(cliente.getCodigo(), "Rejeição não deve gerar cadastro.");
            assertEquals(quantidadeAntes, service.listar().size());
        }
    }

    @Então("o motivo deve corresponder a {string}")
    public void motivo(String motivo) {
        switch (motivo) {
            case "dados válidos" -> assertNull(falha);
            case "nome obrigatório" -> assertTrue(falha.getMessage().contains("obrigatório"));
            case "nome acima de 50 caracteres" -> assertTrue(falha.getMessage().contains("50 caracteres"));
            default -> fail("Motivo não implementado: " + motivo);
        }
    }

    @Dado("que existe um cliente com {string} associado")
    public void associar(String tipo) throws SQLException {
        vinculo = tipo;
        dadosValidos();
        cadastrar();
        try (var connection = database.conectar()) {
            if (tipo.equals("consumo") || tipo.equals("participação na sauna")) {
                try (var ps = connection.prepareStatement("""
                    INSERT INTO produtos(codigo, descricao, preco, unidade)
                    SELECT COALESCE(MAX(codigo), 0) + 1, 'Produto BDD', 10, 'UN'
                    FROM produtos RETURNING codigo
                    """)) {
                    try (var rs = ps.executeQuery()) { rs.next(); produto = rs.getInt(1); }
                }
                try (var ps = connection.prepareStatement("""
                    INSERT INTO consumos VALUES (?, 20261126, 1, ?, 1, 10, false)
                    """)) {
                    ps.setInt(1, cliente.getCodigo()); ps.setInt(2, produto); ps.executeUpdate();
                }
            }
            String sql = switch (tipo) {
                case "consumo" -> null;
                case "pagamento" -> "INSERT INTO pagamentos VALUES (?, 20261126, 1, 10, false)";
                case "participação na sauna" -> "INSERT INTO consumossauna VALUES (?, 20261126, 1, 'Cliente BDD')";
                case "reserva de squash" -> "INSERT INTO horariossquash VALUES (1, '08:00', 1, ?, true)";
                default -> throw new IllegalArgumentException("Vínculo desconhecido: " + tipo);
            };
            if (sql != null) {
                try (var ps = connection.prepareStatement(sql)) {
                    ps.setInt(1, cliente.getCodigo()); ps.executeUpdate();
                }
            }
        }
        registrosAntes = consultarVinculos();
    }

    @Quando("confirmo sua exclusão")
    public void excluir() throws SQLException {
        try { service.excluir(cliente.getCodigo()); }
        catch (IllegalStateException erro) { falha = erro; }
    }

    @Então("a exclusão deve ser rejeitada por existência de vínculo")
    public void rejeitarExclusao() {
        assertInstanceOf(IllegalStateException.class, falha);
        assertTrue(falha.getMessage().contains("vinculados"));
    }

    @Então("o cliente e seus registros associados devem permanecer inalterados")
    public void preservar() throws SQLException {
        Cliente preservado = service.buscarPorCodigo(cliente.getCodigo());
        assertEquals(cliente.getNome(), preservado.getNome());
        assertEquals(cliente.getCpf(), preservado.getCpf());
        assertEquals(cliente.getTelefone(), preservado.getTelefone());
        assertEquals(cliente.getDataAniversario(), preservado.getDataAniversario());
        assertEquals(registrosAntes, consultarVinculos());
    }

    private List<String> consultarVinculos() throws SQLException {
        String tabela = switch (vinculo) {
            case "consumo" -> "consumos";
            case "pagamento" -> "pagamentos";
            case "participação na sauna" -> "consumossauna";
            case "reserva de squash" -> "horariossquash";
            default -> throw new IllegalStateException(vinculo);
        };
        try (var connection = database.conectar();
             var ps = connection.prepareStatement("SELECT row_to_json(t)::text FROM " + tabela + " t WHERE codigo_cliente = ? ORDER BY 1")) {
            ps.setInt(1, cliente.getCodigo());
            try (var rs = ps.executeQuery()) {
                List<String> registros = new ArrayList<>();
                while (rs.next()) { registros.add(rs.getString(1)); }
                assertEquals(1, registros.size());
                return registros;
            }
        }
    }

    @After("@automatizado")
    public void limpar() throws SQLException {
        if (clientesCriados.isEmpty()) { return; }
        try (Connection connection = database.conectar()) {
            connection.setAutoCommit(false);
            try {
                for (Integer codigo : clientesCriados) {
                    for (String tabela : List.of("consumossauna", "horariossquash", "pagamentos", "consumos", "clientes")) {
                        String coluna = tabela.equals("clientes") ? "codigo" : "codigo_cliente";
                        try (var ps = connection.prepareStatement("DELETE FROM " + tabela + " WHERE " + coluna + " = ?")) {
                            ps.setInt(1, codigo); ps.executeUpdate();
                        }
                    }
                }
                if (produto != null) {
                    try (var ps = connection.prepareStatement("DELETE FROM produtos WHERE codigo = ?")) {
                        ps.setInt(1, produto); ps.executeUpdate();
                    }
                }
                connection.commit();
            } catch (SQLException erro) {
                connection.rollback(); throw erro;
            }
        }
    }
}
