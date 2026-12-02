package br.ucs.dante.repository;

import br.ucs.dante.model.Consumo;
import br.ucs.dante.service.RecebimentoService;
import br.ucs.dante.support.BancoTeste;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RecebimentoRepositoryTest {
    private Consumo divida(BancoTeste banco) throws Exception {
        Consumo consumo = new Consumo(banco.cliente().getCodigo(), LocalDate.of(2026, 11, 26), null,
            banco.produto().getCodigo(), 2, new java.math.BigDecimal("50.0"), false);
        return new ConsumoRepository(banco.database()).cadastrar(consumo);
    }

    private RecebimentoService service(BancoTeste banco) {
        return new RecebimentoService(new RecebimentoRepository(banco.database()));
    }

    @Test
    void deveRegistrarDescontoNegativoESaldoParcialSemAlterarValoresOriginais() throws Exception {
        try (BancoTeste banco = new BancoTeste()) {
            Consumo consumo = divida(banco);
            var resultado = service(banco).receberDentroDaDivida(consumo.getCodigoCliente(), consumo.getData(),
                new BigDecimal("40.00"), new BigDecimal("10.00"));
            assertEquals(new BigDecimal("50.00"), resultado.saldoDevedor());
            assertFalse(resultado.pagamento().getPagamentoTotal());
            var salvos = new ConsumoRepository(banco.database()).listar().stream()
                .filter(c -> c.getCodigoCliente().equals(consumo.getCodigoCliente())).toList();
            assertEquals(3, salvos.size());
            assertTrue(salvos.stream().anyMatch(c -> c.getCodigoProduto() == 0 && c.getValor().compareTo(new java.math.BigDecimal("-10.0")) == 0 && c.getPago() && c.getQuantidade() == 1));
            assertTrue(salvos.stream().anyMatch(c -> c.getCodigoProduto() == 0 && c.getValor().compareTo(new java.math.BigDecimal("50.0")) == 0 && !c.getPago() && c.getQuantidade() == 1));
            Consumo original = new ConsumoRepository(banco.database()).buscar(consumo.getCodigoCliente(), consumo.getData(), consumo.getSequencia());
            assertEquals(0, new java.math.BigDecimal("50.0").compareTo(original.getValor())); assertEquals(2, original.getQuantidade()); assertTrue(original.getPago());
        }
    }

    @Test
    void deveQuitarComDescontoSemGerarSaldoZero() throws Exception {
        try (BancoTeste banco = new BancoTeste()) {
            Consumo consumo = divida(banco);
            var resultado = service(banco).receberDentroDaDivida(consumo.getCodigoCliente(), consumo.getData(),
                new BigDecimal("90.00"), new BigDecimal("10.00"));
            assertTrue(resultado.pagamento().getPagamentoTotal());
            assertEquals(new BigDecimal("0.00"), resultado.saldoDevedor());
            var salvos = new ConsumoRepository(banco.database()).listar().stream()
                .filter(c -> c.getCodigoCliente().equals(consumo.getCodigoCliente())).toList();
            assertEquals(2, salvos.size());
            assertTrue(salvos.stream().allMatch(Consumo::getPago));
        }
    }

    @Test
    void deveReverterPagamentoQuitacaoDescontoESaldoQuandoCommitFalhar() throws Exception {
        try (BancoTeste banco = new BancoTeste()) {
            Consumo consumo = divida(banco);
            var service = new RecebimentoService(new RecebimentoRepository(banco.databaseComFalhaNoCommit()));
            var erro = assertThrows(java.sql.SQLException.class,
                () -> service.receberDentroDaDivida(consumo.getCodigoCliente(), consumo.getData(),
                    new BigDecimal("40.00"), new BigDecimal("10.00")));
            assertTrue(erro.getMessage().contains("Falha induzida no commit"));
            assertTrue(new PagamentoRepository(banco.database()).listar().stream()
                .noneMatch(p -> p.getCodigoCliente().equals(consumo.getCodigoCliente())));
            var salvos = new ConsumoRepository(banco.database()).listar().stream()
                .filter(c -> c.getCodigoCliente().equals(consumo.getCodigoCliente())).toList();
            assertEquals(1, salvos.size());
            assertFalse(salvos.get(0).getPago());
            assertEquals(0, new java.math.BigDecimal("50.0").compareTo(salvos.get(0).getValor())); assertEquals(2, salvos.get(0).getQuantidade());
        }
    }

    @Test
    void deveSerializarDoisRecebimentosSemPerderSaldoOuDuplicarSequencia() throws Exception {
        try (BancoTeste banco = new BancoTeste(); var executor = Executors.newFixedThreadPool(2)) {
            Consumo consumo = divida(banco);
            var recebimento = service(banco);
            CountDownLatch inicio = new CountDownLatch(1);
            var primeiro = executor.submit(() -> {
                inicio.await();
                return recebimento.receberDentroDaDivida(consumo.getCodigoCliente(), consumo.getData(),
                    new BigDecimal("40.00"), BigDecimal.ZERO);
            });
            var segundo = executor.submit(() -> {
                inicio.await();
                return recebimento.receberDentroDaDivida(consumo.getCodigoCliente(), consumo.getData(),
                    new BigDecimal("60.00"), BigDecimal.ZERO);
            });
            inicio.countDown();
            var a = primeiro.get(20, TimeUnit.SECONDS);
            var b = segundo.get(20, TimeUnit.SECONDS);
            assertNotEquals(a.pagamento().getSequencia(), b.pagamento().getSequencia());
            var pagamentos = new PagamentoRepository(banco.database()).listar().stream()
                .filter(p -> p.getCodigoCliente().equals(consumo.getCodigoCliente())).toList();
            assertEquals(2, pagamentos.size());
            assertEquals(0, new BigDecimal("100.0").compareTo(pagamentos.stream().map(p -> p.getValor()).reduce(BigDecimal.ZERO, BigDecimal::add)));
            assertTrue(new ConsumoRepository(banco.database()).listar().stream()
                .filter(c -> c.getCodigoCliente().equals(consumo.getCodigoCliente())).allMatch(Consumo::getPago));
        }
    }
}
