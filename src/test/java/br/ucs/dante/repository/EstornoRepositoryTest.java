package br.ucs.dante.repository;

import br.ucs.dante.model.*;
import br.ucs.dante.service.*;
import br.ucs.dante.support.BancoTeste;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EstornoRepositoryTest {
    private Consumo divida(BancoTeste banco) throws SQLException {
        Consumo consumo = new Consumo(banco.cliente().getCodigo(), LocalDate.of(2026, 11, 26), null,
            banco.produto().getCodigo(), 2, new java.math.BigDecimal("50.0"), false);
        return new ConsumoRepository(banco.database()).cadastrar(consumo);
    }

    private ResultadoRecebimento receber(BancoTeste banco, Consumo consumo, String valor, String desconto) throws SQLException {
        return new RecebimentoService(new RecebimentoRepository(banco.database())).receberDentroDaDivida(
            consumo.getCodigoCliente(), consumo.getData(), new BigDecimal(valor), new BigDecimal(desconto));
    }

    private ResultadoEstorno estornar(BancoTeste banco, Pagamento pagamento) throws SQLException {
        return new EstornoService(new EstornoRepository(banco.database())).estornar(pagamento.getCodigoCliente(),
            pagamento.getData(), pagamento.getSequencia(), "Correção do recebimento");
    }

    private List<String> retrato(BancoTeste banco, int cliente) throws SQLException {
        List<String> linhas = new ArrayList<>();
        try (var connection = banco.database().conectar()) {
            for (String tabela : List.of("consumos", "pagamentos", "recebimentos", "recebimento_efeitos")) {
                String coluna = tabela.equals("recebimento_efeitos") ? "pagamento_cliente" : "codigo_cliente";
                try (var ps = connection.prepareStatement("SELECT row_to_json(t)::text FROM " + tabela + " t WHERE " + coluna + " = ? ORDER BY 1")) {
                    ps.setInt(1, cliente);
                    try (var rs = ps.executeQuery()) { while (rs.next()) { linhas.add(tabela + ":" + rs.getString(1)); } }
                }
            }
        }
        return linhas;
    }

    @Test
    void deveEstornarIntegralPreservandoHistoricoOutrosClientesENovosConsumos() throws Exception {
        try (BancoTeste banco = new BancoTeste()) {
            Consumo original = divida(banco);
            Pagamento pagamento = receber(banco, original, "100", "0").pagamento();
            Consumo novo = banco.consumo(original.getCodigoCliente(), original.getCodigoProduto(), false);
            Consumo outro = banco.consumo(banco.cliente().getCodigo(), original.getCodigoProduto(), false);
            var resultado = estornar(banco, pagamento);
            assertEquals(new BigDecimal("120.00"), resultado.dividaAtual());
            assertEquals(1, resultado.consumosReabertos()); assertEquals(0, resultado.ajustesRetirados());
            Pagamento historico = new PagamentoRepository(banco.database()).buscar(pagamento.getCodigoCliente(), pagamento.getData(), pagamento.getSequencia());
            assertTrue(historico.isEstornado()); assertTrue(historico.isRastreado());
            assertNotNull(historico.getEstornadoEm()); assertNotNull(historico.getConfirmadoEm());
            assertEquals("Correção do recebimento", historico.getMotivoEstorno());
            assertEquals(0, new java.math.BigDecimal("100.0").compareTo(historico.getValor()));
            Consumo novoSalvo = new ConsumoRepository(banco.database()).buscar(novo.getCodigoCliente(), novo.getData(), novo.getSequencia());
            assertFalse(novoSalvo.getPago()); assertEquals(novo.getValor(), novoSalvo.getValor());
            assertFalse(new ConsumoRepository(banco.database()).buscar(outro.getCodigoCliente(), outro.getData(), outro.getSequencia()).getPago());
            var antes = retrato(banco, original.getCodigoCliente());
            assertThrows(IllegalStateException.class, () -> estornar(banco, pagamento));
            assertEquals(antes, retrato(banco, original.getCodigoCliente()));
        }
    }

    @Test
    void deveRetirarDescontoESaldoAtivosMasPreservarSeusSnapshots() throws Exception {
        try (BancoTeste banco = new BancoTeste()) {
            Consumo original = divida(banco);
            Pagamento pagamento = receber(banco, original, "40", "10").pagamento();
            var resultado = estornar(banco, pagamento);
            assertEquals(new BigDecimal("100.00"), resultado.dividaAtual());
            assertEquals(1, resultado.consumosReabertos()); assertEquals(2, resultado.ajustesRetirados());
            var ativos = new ConsumoRepository(banco.database()).listar().stream()
                .filter(c -> c.getCodigoCliente().equals(original.getCodigoCliente())).toList();
            assertEquals(1, ativos.size()); assertFalse(ativos.get(0).getPago());
            assertEquals(0, new java.math.BigDecimal("50.0").compareTo(ativos.get(0).getValor())); assertEquals(2, ativos.get(0).getQuantidade());
            try (var connection = banco.database().conectar(); var ps = connection.prepareStatement(
                    "SELECT count(*) FROM recebimento_efeitos WHERE pagamento_cliente = ?")) {
                ps.setInt(1, original.getCodigoCliente());
                try (var rs = ps.executeQuery()) { rs.next(); assertEquals(3, rs.getInt(1)); }
            }
            var novo = banco.consumo(original.getCodigoCliente(), original.getCodigoProduto(), false);
            assertTrue(novo.getSequencia() > original.getSequencia() + 2, "Sequências históricas não devem ser reutilizadas.");
        }
    }

    @Test
    void deveExigirOrdemInversaDeConfirmacaoMesmoComDataRetroativa() throws Exception {
        try (BancoTeste banco = new BancoTeste()) {
            Consumo original = divida(banco);
            Pagamento primeiro = receber(banco, original, "40", "0").pagamento();
            Pagamento segundo = new RecebimentoService(new RecebimentoRepository(banco.database())).receberDentroDaDivida(
                original.getCodigoCliente(), original.getData().minusDays(1), new BigDecimal("60"), BigDecimal.ZERO).pagamento();
            var antes = retrato(banco, original.getCodigoCliente());
            var erro = assertThrows(IllegalStateException.class, () -> estornar(banco, primeiro));
            assertTrue(erro.getMessage().contains("mais recentes"));
            assertEquals(antes, retrato(banco, original.getCodigoCliente()));
            assertEquals(new BigDecimal("60.00"), estornar(banco, segundo).dividaAtual());
            assertEquals(new BigDecimal("100.00"), estornar(banco, primeiro).dividaAtual());
        }
    }

    @Test
    void deveReverterTodaTentativaDeEstornoSeCommitFalhar() throws Exception {
        try (BancoTeste banco = new BancoTeste()) {
            Consumo original = divida(banco);
            Pagamento pagamento = receber(banco, original, "40", "10").pagamento();
            var antes = retrato(banco, original.getCodigoCliente());
            var estorno = new EstornoService(new EstornoRepository(banco.databaseComFalhaNoCommit()));
            var erro = assertThrows(SQLException.class, () -> estorno.estornar(pagamento.getCodigoCliente(),
                pagamento.getData(), pagamento.getSequencia(), "Teste de rollback"));
            assertTrue(erro.getMessage().contains("Falha induzida no commit"));
            assertEquals(antes, retrato(banco, original.getCodigoCliente()));
        }
    }

    @Test
    void deveRejeitarDivergenciaNaTrilhaSemConfirmarAlteracoesParciais() throws Exception {
        try (BancoTeste banco = new BancoTeste()) {
            Consumo original = divida(banco);
            Pagamento pagamento = receber(banco, original, "40", "10").pagamento();
            try (var connection = banco.database().conectar(); var ps = connection.prepareStatement(
                    "UPDATE consumos SET quantidade = 2 WHERE codigo_cliente = ? AND codigo_produto = 0 AND pago = FALSE")) {
                ps.setInt(1, original.getCodigoCliente()); assertEquals(1, ps.executeUpdate());
            }
            var antes = retrato(banco, original.getCodigoCliente());
            assertThrows(IllegalStateException.class, () -> estornar(banco, pagamento));
            assertEquals(antes, retrato(banco, original.getCodigoCliente()));
        }
    }

    @Test
    void deveImpedirExclusaoManualDeSaldoGeradoPorRecebimentoAtivo() throws Exception {
        try (BancoTeste banco = new BancoTeste()) {
            Consumo original = divida(banco);
            receber(banco, original, "40", "0");
            Consumo saldo = new ConsumoRepository(banco.database()).listar().stream()
                .filter(c -> c.getCodigoCliente().equals(original.getCodigoCliente()) && !c.getPago()).findFirst().orElseThrow();
            var antes = retrato(banco, original.getCodigoCliente());
            assertThrows(IllegalStateException.class, () -> new ConsumoRepository(banco.database()).excluir(
                saldo.getCodigoCliente(), saldo.getData(), saldo.getSequencia()));
            assertEquals(antes, retrato(banco, original.getCodigoCliente()));
        }
    }

    @Test
    void deveRejeitarExcedenteInclusiveDescontoSemAlterarDados() throws Exception {
        try (BancoTeste banco = new BancoTeste()) {
            Consumo original = divida(banco);
            var antes = retrato(banco, original.getCodigoCliente());
            assertThrows(IllegalArgumentException.class, () -> receber(banco, original, "101", "0"));
            assertEquals(antes, retrato(banco, original.getCodigoCliente()));
            assertThrows(IllegalArgumentException.class, () -> receber(banco, original, "95", "10"));
            assertEquals(antes, retrato(banco, original.getCodigoCliente()));
            var estorno = new EstornoService(new EstornoRepository(banco.database()));
            assertThrows(IllegalArgumentException.class, () -> estorno.estornar(original.getCodigoCliente(), original.getData(), 1, "   "));
            assertEquals(antes, retrato(banco, original.getCodigoCliente()));
        }
    }

    @Test
    void devePermitirSomenteUmEstornoEmDuasTentativasConcorrentes() throws Exception {
        try (BancoTeste banco = new BancoTeste(); var executor = Executors.newFixedThreadPool(2)) {
            Consumo original = divida(banco);
            Pagamento pagamento = receber(banco, original, "100", "0").pagamento();
            CountDownLatch inicio = new CountDownLatch(1);
            java.util.concurrent.Callable<Boolean> tarefa = () -> {
                inicio.await();
                try { estornar(banco, pagamento); return true; }
                catch (IllegalStateException erro) {
                    assertTrue(erro.getMessage().contains("já foi estornado")); return false;
                }
            };
            var a = executor.submit(tarefa); var b = executor.submit(tarefa); inicio.countDown();
            assertNotEquals(a.get(20, TimeUnit.SECONDS), b.get(20, TimeUnit.SECONDS));
            assertEquals(new BigDecimal("100.00"), new RecebimentoRepository(banco.database()).consultarDivida(original.getCodigoCliente()));
        }
    }

    @Test
    void deveRejeitarTrilhaQueApontaConsumoDeOutroCliente() throws Exception {
        try (BancoTeste banco = new BancoTeste()) {
            Consumo original = divida(banco);
            Consumo outro = banco.consumo(banco.cliente().getCodigo(), original.getCodigoProduto(), true);
            Pagamento pagamento = receber(banco, original, "100", "0").pagamento();
            try (var connection = banco.database().conectar(); var ps = connection.prepareStatement("""
                UPDATE recebimento_efeitos SET consumo_cliente = ?, consumo_data = ?, consumo_sequencia = ?
                WHERE pagamento_cliente = ?
                """)) {
                ps.setInt(1, outro.getCodigoCliente()); ps.setInt(2, 20261126); ps.setInt(3, outro.getSequencia());
                ps.setInt(4, original.getCodigoCliente()); assertEquals(1, ps.executeUpdate());
            }
            var antes = retrato(banco, original.getCodigoCliente());
            var antesOutro = retrato(banco, outro.getCodigoCliente());
            assertThrows(IllegalStateException.class, () -> estornar(banco, pagamento));
            assertEquals(antes, retrato(banco, original.getCodigoCliente()));
            assertEquals(antesOutro, retrato(banco, outro.getCodigoCliente()));
        }
    }

    @Test
    void deveRejeitarTrilhaSemUmEfeitoMesmoQuandoOutrosAindaExistem() throws Exception {
        try (BancoTeste banco = new BancoTeste()) {
            Consumo original = divida(banco);
            Pagamento pagamento = receber(banco, original, "40", "10").pagamento();
            try (var connection = banco.database().conectar(); var ps = connection.prepareStatement(
                    "DELETE FROM recebimento_efeitos WHERE pagamento_cliente = ? AND tipo = 'QUITADO'")) {
                ps.setInt(1, original.getCodigoCliente()); assertEquals(1, ps.executeUpdate());
            }
            var antes = retrato(banco, original.getCodigoCliente());
            assertThrows(IllegalStateException.class, () -> estornar(banco, pagamento));
            assertEquals(antes, retrato(banco, original.getCodigoCliente()));
        }
    }
}
