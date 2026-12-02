package br.ucs.dante.bdd;

import br.ucs.dante.model.*;
import br.ucs.dante.repository.ConsumoRepository;
import br.ucs.dante.support.BancoTeste;
import io.cucumber.java.After;
import io.cucumber.java.pt.*;
import java.sql.SQLException;
import static org.junit.jupiter.api.Assertions.*;

public class ConsumoSteps {
    private BancoTeste banco;
    private Cliente cliente;
    private Produto produto;
    private Consumo original;
    private Consumo tentativa;
    private ConsumoRepository consumos;
    private Exception falha;

    @Dado("que o sistema está pronto para registrar consumos")
    public void preparar() {
        banco = new BancoTeste();
        consumos = new ConsumoRepository(banco.database());
    }

    @Dado("que existe um cliente comum e um produto comum cadastrados")
    public void cadastrarVinculos() throws SQLException {
        cliente = banco.cliente(); produto = banco.produto();
    }

    @Dado("que existe um consumo registrado como {string}")
    public void consumoRegistrado(String situacao) throws SQLException {
        assertTrue(situacao.equals("pago") || situacao.equals("não pago"));
        original = banco.consumo(cliente.getCodigo(), produto.getCodigo(), situacao.equals("pago"));
    }

    @Quando("tento alterar manualmente seu {string}")
    public void alterar(String dado) throws SQLException {
        tentativa = new Consumo(original.getCodigoCliente(), original.getData(), original.getSequencia(),
            original.getCodigoProduto(), original.getQuantidade(), original.getValor(), original.getPago());
        switch (dado) {
            case "produto" -> tentativa.setCodigoProduto(banco.produto().getCodigo());
            case "quantidade" -> tentativa.setQuantidade(3);
            case "valor" -> tentativa.setValor(new java.math.BigDecimal("50.0"));
            case "cliente" -> tentativa.setCodigoCliente(banco.cliente().getCodigo());
            case "data" -> tentativa.setData(original.getData().plusDays(1));
            case "sequência" -> tentativa.setSequencia(original.getSequencia() + 1);
            case "situação" -> tentativa.setPago(!original.getPago());
            default -> fail("Dado não implementado: " + dado);
        }
        try { consumos.atualizar(tentativa); }
        catch (IllegalStateException erro) { falha = erro; }
    }

    @Então("a alteração deve ser rejeitada")
    public void rejeitarAlteracao() { assertInstanceOf(IllegalStateException.class, falha); }

    @Então("o consumo deve conservar todos os dados anteriores")
    public void preservar() throws SQLException {
        Consumo salvo = buscar();
        assertNotNull(salvo);
        assertEquals(original.getCodigoCliente(), salvo.getCodigoCliente());
        assertEquals(original.getData(), salvo.getData());
        assertEquals(original.getSequencia(), salvo.getSequencia());
        assertEquals(original.getCodigoProduto(), salvo.getCodigoProduto());
        assertEquals(original.getQuantidade(), salvo.getQuantidade());
        assertEquals(original.getValor(), salvo.getValor());
        assertEquals(original.getPago(), salvo.getPago());
    }

    @Dado("que existe um consumo pago")
    public void pago() throws SQLException { consumoRegistrado("pago"); }

    @Dado("que existe um consumo não pago sem vínculos de sauna")
    public void naoPago() throws SQLException { consumoRegistrado("não pago"); }

    @Quando("confirmo a exclusão desse consumo")
    public void excluir() throws SQLException {
        try { assertTrue(consumos.excluir(original.getCodigoCliente(), original.getData(), original.getSequencia())); }
        catch (IllegalStateException erro) { falha = erro; }
    }

    @Então("a exclusão deve ser rejeitada por consumo já pago")
    public void rejeitarExclusao() {
        assertInstanceOf(IllegalStateException.class, falha);
        assertTrue(falha.getMessage().contains("pago"));
    }

    @Então("o consumo deve permanecer registrado como pago")
    public void preservarPago() throws SQLException { preservar(); assertTrue(buscar().getPago()); }

    @Então("ele não deve mais ser encontrado na consulta")
    public void removido() throws SQLException { assertNull(falha); assertNull(buscar()); }

    private Consumo buscar() throws SQLException {
        return consumos.buscar(original.getCodigoCliente(), original.getData(), original.getSequencia());
    }

    @After("@consumos and @automatizado")
    public void limpar() throws SQLException { if (banco != null) { banco.close(); } }
}
