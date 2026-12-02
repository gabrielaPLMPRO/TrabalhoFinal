package br.ucs.dante.bdd;

import br.ucs.dante.model.*;
import br.ucs.dante.repository.*;
import br.ucs.dante.service.RecebimentoService;
import br.ucs.dante.support.BancoTeste;
import io.cucumber.java.After;
import io.cucumber.java.pt.*;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

public class RecebimentoSteps {
    private BancoTeste banco;
    private Cliente cliente;
    private Consumo original;
    private Consumo outroCliente;
    private RecebimentoService recebimento;
    private ResultadoRecebimento resultado;
    private SQLException falha;

    @Dado("que o sistema está pronto para receber pagamentos")
    public void preparar() {
        banco = new BancoTeste();
        recebimento = new RecebimentoService(new RecebimentoRepository(banco.database()));
    }

    @Dado("que existe um cliente comum cadastrado")
    public void cliente() throws SQLException { cliente = banco.cliente(); }

    @Dado("que o cliente possui consumos em aberto que totalizam 100,00 reais")
    @Dado("que o cliente possui consumos não pagos que totalizam 100,00 reais")
    public void divida() throws SQLException {
        Produto produto = banco.produto();
        original = new Consumo(cliente.getCodigo(), LocalDate.of(2026, 11, 26), null,
            produto.getCodigo(), 2, new java.math.BigDecimal("50.0"), false);
        new ConsumoRepository(banco.database()).cadastrar(original);
        outroCliente = banco.consumo(banco.cliente().getCodigo(), produto.getCodigo(), false);
    }

    @Dado("que não há desconto nem novos consumos durante o recebimento")
    public void semDesconto() { assertNotNull(original); }

    @Quando("recebo {int},00 reais desse cliente")
    public void receber(int valor) throws SQLException {
        resultado = recebimento.receberDentroDaDivida(cliente.getCodigo(), original.getData(),
            BigDecimal.valueOf(valor), BigDecimal.ZERO);
    }

    @Então("deve ser registrado um pagamento {word} de {int},00 reais")
    public void pagamento(String tipo, int valor) throws SQLException {
        assertNotNull(resultado);
        Pagamento salvo = new PagamentoRepository(banco.database()).buscar(cliente.getCodigo(),
            original.getData(), resultado.pagamento().getSequencia());
        assertNotNull(salvo);
        assertEquals(0, BigDecimal.valueOf(valor).compareTo(salvo.getValor()));
        assertEquals(tipo.equals("total"), salvo.getPagamentoTotal());
    }

    @Então("os consumos que compõem essa dívida devem ficar pagos")
    @Então("os consumos anteriores que compõem essa dívida devem ficar pagos")
    public void quitado() throws SQLException {
        assertTrue(buscarOriginal().getPago());
        assertEquals(original.getValor(), buscarOriginal().getValor());
        assertEquals(original.getQuantidade(), buscarOriginal().getQuantidade());
    }

    @Então("o saldo devido desses consumos deve ser de {int},00 reais")
    @Então("o saldo devido deve ser de {int},00 reais")
    public void saldo(int esperado) throws SQLException {
        BigDecimal total = BigDecimal.ZERO;
        for (Consumo consumo : new ConsumoRepository(banco.database()).listar()) {
            if (consumo.getCodigoCliente().equals(cliente.getCodigo()) && !consumo.getPago()) {
                total = total.add(consumo.getValor()
                    .multiply(BigDecimal.valueOf(consumo.getQuantidade())));
            }
        }
        assertEquals(0, BigDecimal.valueOf(esperado).compareTo(total));
        assertEquals(0, BigDecimal.valueOf(esperado).compareTo(resultado.saldoDevedor()));
    }

    @Então("os consumos de outros clientes devem permanecer inalterados")
    public void preservarOutroCliente() throws SQLException {
        Consumo salvo = new ConsumoRepository(banco.database()).buscar(outroCliente.getCodigoCliente(),
            outroCliente.getData(), outroCliente.getSequencia());
        assertEquals(outroCliente.getCodigoProduto(), salvo.getCodigoProduto());
        assertEquals(outroCliente.getQuantidade(), salvo.getQuantidade());
        assertEquals(outroCliente.getValor(), salvo.getValor());
        assertEquals(outroCliente.getPago(), salvo.getPago());
    }

    @Então("deve ser gerado um novo consumo não pago de saldo devedor de {int},00 reais")
    public void consumoSaldo(int valor) throws SQLException {
        var saldos = new ConsumoRepository(banco.database()).listar().stream()
            .filter(c -> c.getCodigoCliente().equals(cliente.getCodigo()) && !c.getPago()).toList();
        assertEquals(1, saldos.size());
        assertEquals(0, saldos.get(0).getCodigoProduto());
        assertEquals(1, saldos.get(0).getQuantidade());
        assertEquals(0, BigDecimal.valueOf(valor).compareTo(saldos.get(0).getValor()));
        assertEquals(original.getData(), saldos.get(0).getData());
        assertNotEquals(original.getSequencia(), saldos.get(0).getSequencia());
    }

    @Dado("que ocorre uma falha antes da conclusão da quitação")
    public void induzirFalha() {
        recebimento = new RecebimentoService(new RecebimentoRepository(banco.databaseComFalhaNoCommit()));
    }

    @Quando("tento receber 100,00 reais para esses consumos")
    public void receberComFalha() {
        try { receber(100); }
        catch (SQLException erro) { falha = erro; }
    }

    @Então("o pagamento não deve ser confirmado")
    public void naoConfirmado() {
        assertNotNull(falha);
        assertTrue(falha.getMessage().contains("Falha induzida no commit"));
        assertNull(resultado);
    }

    @Então("nenhum pagamento dessa tentativa deve permanecer registrado")
    public void semPagamento() throws SQLException {
        assertTrue(new PagamentoRepository(banco.database()).listar().stream()
            .noneMatch(p -> p.getCodigoCliente().equals(cliente.getCodigo())));
    }

    @Então("os consumos devem continuar não pagos")
    public void naoQuitado() throws SQLException {
        assertFalse(buscarOriginal().getPago());
        assertEquals(original.getQuantidade(), buscarOriginal().getQuantidade());
        assertEquals(original.getValor(), buscarOriginal().getValor());
        preservarOutroCliente();
    }

    private Consumo buscarOriginal() throws SQLException {
        return new ConsumoRepository(banco.database()).buscar(cliente.getCodigo(),
            original.getData(), original.getSequencia());
    }

    @After("@pagamentos and @automatizado")
    public void limpar() throws SQLException { if (banco != null) { banco.close(); } }
}
