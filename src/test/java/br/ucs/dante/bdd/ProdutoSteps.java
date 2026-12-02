package br.ucs.dante.bdd;

import br.ucs.dante.model.*;
import br.ucs.dante.repository.*;
import br.ucs.dante.service.ProdutoService;
import br.ucs.dante.support.BancoTeste;
import br.ucs.dante.ui.EntradaNumerica;
import io.cucumber.java.Before;
import io.cucumber.java.After;
import io.cucumber.java.pt.*;
import java.sql.SQLException;
import static org.junit.jupiter.api.Assertions.*;

public class ProdutoSteps {
    private BancoTeste banco;
    private ProdutoRepository produtos;
    private Produto produto;
    private Exception falha;
    private int quantidadeAntes;
    private Consumo consumo;

    @Before("@produtos and @automatizado")
    public void preparar() throws SQLException {
        banco = new BancoTeste(); produtos = new ProdutoRepository(banco.database());
        quantidadeAntes = produtos.listar().size();
    }

    @Dado("que informei descrição {string}, unidade {string} e preço de 5,00 reais")
    public void informar(String descricao, String unidade) {
        produto = new Produto(null, descricao, new java.math.BigDecimal("5.0"), unidade);
    }

    @Dado("que não informei um código de produto")
    public void codigoAutomatico() { produto.setCodigo(null); }

    @Dado("que informei um produto com os demais dados válidos")
    public void valido() { produto = new Produto(null, "Água", new java.math.BigDecimal("5.0"), "UN"); }

    @Dado("que o campo do produto {string} contém {string}")
    public void campo(String campo, String valor) {
        switch (campo) {
            case "código" -> {
                try { produto.setCodigo(new EntradaNumerica().codigo(valor)); }
                catch (IllegalArgumentException erro) { falha = erro; }
            }
            case "descrição" -> produto.setDescricao(texto(valor));
            case "unidade" -> produto.setUnidade(texto(valor));
            case "preço" -> {
                if (valor.equals("ausente")) { produto.setPreco(null); }
                else if (valor.equals("valor não finito")) {
                    try { produto.setPreco(new EntradaNumerica().monetario("NaN")); }
                    catch (IllegalArgumentException erro) { falha = erro; }
                }
                else {
                    try { produto.setPreco(new EntradaNumerica().ler(valor)); }
                    catch (IllegalArgumentException erro) { falha = erro; }
                }
            }
            default -> fail(campo);
        }
    }

    private String texto(String valor) {
        return switch (valor) {
            case "ausente" -> null;
            case "vazio" -> "";
            case "apenas espaços" -> "   ";
            case "100 caracteres válidos" -> "A".repeat(100);
            case "101 caracteres válidos" -> "A".repeat(101);
            default -> throw new IllegalArgumentException(valor);
        };
    }

    @Quando("solicito o cadastro do produto")
    public void cadastrar() throws SQLException {
        if (falha != null) { return; }
        try { new ProdutoService().validar(produto); banco.salvarProduto(produto); }
        catch (IllegalArgumentException erro) { falha = erro; }
    }

    @Então("o produto deve receber um código positivo disponível")
    public void codigo() {
        assertNull(falha); assertNotNull(produto.getCodigo()); assertTrue(produto.getCodigo() > 0);
    }

    @Então("deve aparecer nas consultas com os dados informados")
    public void consultar() throws SQLException {
        Produto salvo = produtos.buscarPorCodigo(produto.getCodigo());
        assertNotNull(salvo);
        assertEquals(produto.getDescricao(), salvo.getDescricao());
        assertEquals(produto.getUnidade(), salvo.getUnidade());
        assertEquals(produto.getPreco(), salvo.getPreco());
        assertTrue(produtos.listar().stream().anyMatch(p -> p.getCodigo().equals(produto.getCodigo())));
    }

    @Então("o cadastro do produto deve ser {string}")
    public void resultado(String resultado) throws SQLException {
        if (resultado.equals("aceito")) { codigo(); consultar(); }
        else {
            assertEquals("rejeitado", resultado);
            assertInstanceOf(IllegalArgumentException.class, falha);
            assertEquals(quantidadeAntes, produtos.listar().size());
        }
    }

    @Então("o motivo do produto deve corresponder a {string}")
    public void motivo(String motivo) {
        if (motivo.equals("dados válidos")) { assertNull(falha); return; }
        assertNotNull(falha);
        String mensagem = falha.getMessage();
        if (motivo.contains("100 caracteres")) { assertTrue(mensagem.contains("100 caracteres")); }
        else if (motivo.contains("descrição")) { assertTrue(mensagem.contains("descrição")); }
        else if (motivo.contains("unidade")) { assertTrue(mensagem.contains("unidade")); }
        else if (motivo.contains("código")) { assertTrue(mensagem.contains("positivo")); }
        else if (motivo.contains("preço")) { assertTrue(mensagem.contains("preço") || mensagem.contains("numérico") || mensagem.contains("monetário")); }
        else { fail(motivo); }
    }

    @Quando("solicito o cadastro sem fornecer dados de produto")
    public void semDados() throws SQLException { produto = null; cadastrar(); }

    @Então("o cadastro deve ser rejeitado por ausência de dados de produto")
    public void rejeitarAusencia() { assertInstanceOf(IllegalArgumentException.class, falha); }

    @Então("nenhum produto deve ser criado")
    public void nenhumProduto() throws SQLException { assertEquals(quantidadeAntes, produtos.listar().size()); }

    @Dado("que informei um produto válido com preço escrito como {string}")
    public void separador(String valor) { valido(); produto.setPreco(new EntradaNumerica().ler(valor)); }

    @Então("o preço registrado deve ser de 12,50 reais")
    public void precoConsultado() throws SQLException { consultar(); assertEquals(0, new java.math.BigDecimal("12.5").compareTo(produtos.buscarPorCodigo(produto.getCodigo()).getPreco())); }

    @Dado("que existe um consumo associado ao produto 50")
    public void vinculo() throws SQLException {
        assertFalse(produtos.existe(50), "O código de fixture deve estar disponível.");
        produto = banco.salvarProduto(new Produto(50, "Água BDD", new java.math.BigDecimal("5.0"), "UN"));
        consumo = banco.consumo(banco.cliente().getCodigo(), 50, false);
    }

    @Quando("confirmo a exclusão do produto 50")
    public void excluir() throws SQLException {
        try { produtos.excluir(50); }
        catch (IllegalStateException erro) { falha = erro; }
    }

    @Então("a exclusão deve ser rejeitada por existência de consumo")
    public void rejeitarExclusao() { assertInstanceOf(IllegalStateException.class, falha); }

    @Então("o produto e o consumo devem permanecer registrados")
    public void preservar() throws SQLException {
        consultar();
        assertNotNull(new ConsumoRepository(banco.database()).buscar(consumo.getCodigoCliente(), consumo.getData(), consumo.getSequencia()));
    }

    @After("@produtos and @automatizado")
    public void limpar() throws SQLException { if (banco != null) { banco.close(); } }
}
