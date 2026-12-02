package br.ucs.dante.bdd;

import br.ucs.dante.model.*;
import br.ucs.dante.repository.*;
import br.ucs.dante.service.*;
import br.ucs.dante.support.BancoTeste;
import io.cucumber.java.After;
import io.cucumber.java.pt.*;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

public class EstornoSteps {
    private BancoTeste banco;
    private Consumo original;
    private RecebimentoService recebimentos;
    private EstornoService estornos;
    private Pagamento pagamento;
    private Pagamento posterior;
    private List<String> antes;
    private Exception falha;

    @Dado("que um cliente possui consumos em aberto no total de 100,00 reais")
    public void preparar() throws SQLException {
        banco = new BancoTeste();
        original = new Consumo(banco.cliente().getCodigo(), LocalDate.of(2026, 11, 26), null,
            banco.produto().getCodigo(), 2, new java.math.BigDecimal("50.0"), false);
        new ConsumoRepository(banco.database()).cadastrar(original);
        recebimentos = new RecebimentoService(new RecebimentoRepository(banco.database()));
        estornos = new EstornoService(new EstornoRepository(banco.database()));
        antes = retrato();
    }

    @Dado("que foi confirmado um recebimento de {int},00 reais com desconto de {int},00 reais")
    public void receber(int valor, int desconto) throws SQLException {
        pagamento = recebimentos.receberDentroDaDivida(original.getCodigoCliente(), original.getData(),
            BigDecimal.valueOf(valor), BigDecimal.valueOf(desconto)).pagamento();
        antes = retrato();
    }

    @Quando("solicito seu estorno com motivo {string}")
    public void estornar(String motivo) {
        try { estornos.estornar(pagamento.getCodigoCliente(), pagamento.getData(), pagamento.getSequencia(), motivo); }
        catch (SQLException | IllegalArgumentException | IllegalStateException erro) { falha = erro; }
    }

    @Então("a dívida do cliente deve voltar a {int},00 reais")
    public void divida(int valor) throws SQLException {
        assertNull(falha);
        assertEquals(0, BigDecimal.valueOf(valor).compareTo(recebimentos.consultarDivida(original.getCodigoCliente())));
    }

    @Então("o pagamento original deve permanecer no histórico como estornado")
    public void preservarPagamento() throws SQLException {
        Pagamento salvo = buscar(pagamento);
        assertNotNull(salvo); assertTrue(salvo.isEstornado());
        assertEquals(pagamento.getValor(), salvo.getValor());
        assertEquals(pagamento.getPagamentoTotal(), salvo.getPagamentoTotal());
    }

    @Então("o motivo {string} e o instante do estorno devem ficar registrados")
    public void motivo(String motivo) throws SQLException {
        assertEquals(motivo, buscar(pagamento).getMotivoEstorno());
        assertNotNull(buscar(pagamento).getEstornadoEm());
    }

    @Então("somente os consumos anteriores devem continuar na conta ativa")
    public void originais() throws SQLException {
        var consumos = new ConsumoRepository(banco.database()).listar().stream()
            .filter(c -> c.getCodigoCliente().equals(original.getCodigoCliente())).toList();
        assertEquals(1, consumos.size());
        assertEquals(original.getSequencia(), consumos.get(0).getSequencia());
        assertEquals(original.getValor(), consumos.get(0).getValor());
        assertEquals(original.getQuantidade(), consumos.get(0).getQuantidade());
        assertFalse(consumos.get(0).getPago());
    }

    @Então("os ajustes revertidos devem permanecer identificados no histórico")
    public void historicoAjustes() throws SQLException {
        preservarPagamento();
        try (var connection = banco.database().conectar(); var ps = connection.prepareStatement("""
            SELECT tipo, valor FROM recebimento_efeitos
            WHERE pagamento_cliente = ? AND tipo IN ('DESCONTO', 'SALDO') ORDER BY tipo
            """)) {
            ps.setInt(1, original.getCodigoCliente());
            try (var rs = ps.executeQuery()) {
                assertTrue(rs.next()); assertEquals("DESCONTO", rs.getString(1)); assertEquals(-10.0, rs.getDouble(2));
                assertTrue(rs.next()); assertEquals("SALDO", rs.getString(1)); assertEquals(50.0, rs.getDouble(2));
                assertFalse(rs.next());
            }
        }
    }

    @Dado("que foram confirmados recebimentos de 40,00 e 60,00 reais nessa ordem")
    public void dois() throws SQLException {
        receber(40, 0);
        posterior = recebimentos.receberDentroDaDivida(original.getCodigoCliente(), original.getData(),
            new BigDecimal("60"), BigDecimal.ZERO).pagamento();
        antes = retrato();
    }

    @Quando("tento estornar o primeiro recebimento")
    public void foraDaOrdem() { estornar("Correção do primeiro recebimento"); }

    @Então("devo ser orientado a estornar primeiro o mais recente")
    public void orientarOrdem() {
        assertInstanceOf(IllegalStateException.class, falha);
        assertTrue(falha.getMessage().contains("mais recentes"));
    }

    @Quando("estorno os recebimentos na ordem inversa de confirmação")
    public void ordemInversa() throws SQLException {
        estornos.estornar(posterior.getCodigoCliente(), posterior.getData(), posterior.getSequencia(), "Correção do segundo");
        estornar("Correção do primeiro");
    }

    @Então("os dois pagamentos devem permanecer no histórico como estornados")
    public void doisEstornados() throws SQLException { preservarPagamento(); assertTrue(buscar(posterior).isEstornado()); }

    @Dado("que um recebimento integral já foi estornado")
    public void jaEstornado() throws SQLException {
        receber(100, 0); estornar("Primeira correção"); assertNull(falha); antes = retrato();
    }

    @Quando("solicito novamente seu estorno")
    public void repetir() { estornar("Segunda tentativa"); }

    @Então("o novo estorno deve ser rejeitado por já ter sido realizado")
    public void rejeitarDuplicado() {
        assertInstanceOf(IllegalStateException.class, falha);
        assertTrue(falha.getMessage().contains("já foi estornado"));
    }

    @Dado("que ocorre uma falha na confirmação do estorno")
    public void falhaCommit() { estornos = new EstornoService(new EstornoRepository(banco.databaseComFalhaNoCommit())); }

    @Então("o estorno não deve ser confirmado")
    public void naoConfirmado() {
        assertInstanceOf(SQLException.class, falha);
        assertTrue(falha.getMessage().contains("Falha induzida no commit"));
    }

    @Quando("tento receber {int},00 reais com desconto de {int},00 reais")
    public void excedente(int valor, int desconto) {
        try { receber(valor, desconto); }
        catch (IllegalArgumentException erro) { falha = erro; }
        catch (SQLException erro) { throw new AssertionError(erro); }
    }

    @Então("o recebimento deve ser rejeitado por exceder a dívida")
    public void rejeitarExcedente() {
        assertInstanceOf(IllegalArgumentException.class, falha);
        assertTrue(falha.getMessage().contains("ultrapassar a dívida"));
    }

    @Então("o estorno deve ser rejeitado por falta de motivo")
    public void rejeitarMotivo() {
        assertInstanceOf(IllegalArgumentException.class, falha);
        assertTrue(falha.getMessage().contains("motivo"));
    }

    @Então("a conta e os históricos devem permanecer inalterados")
    public void inalterados() throws SQLException { assertEquals(antes, retrato()); }

    private Pagamento buscar(Pagamento alvo) throws SQLException {
        return new PagamentoRepository(banco.database()).buscar(alvo.getCodigoCliente(), alvo.getData(), alvo.getSequencia());
    }

    private List<String> retrato() throws SQLException {
        List<String> linhas = new ArrayList<>();
        try (var connection = banco.database().conectar()) {
            for (String tabela : List.of("consumos", "pagamentos", "recebimentos", "recebimento_efeitos")) {
                String coluna = tabela.equals("recebimento_efeitos") ? "pagamento_cliente" : "codigo_cliente";
                try (var ps = connection.prepareStatement("SELECT row_to_json(t)::text FROM " + tabela + " t WHERE " + coluna + " = ? ORDER BY 1")) {
                    ps.setInt(1, original.getCodigoCliente());
                    try (var rs = ps.executeQuery()) { while (rs.next()) { linhas.add(tabela + ':' + rs.getString(1)); } }
                }
            }
        }
        return linhas;
    }

    @After("@estornos")
    public void limpar() throws SQLException { if (banco != null) { banco.close(); } }
}
