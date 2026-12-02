package br.ucs.dante.repository;

import br.ucs.dante.model.Pagamento;
import br.ucs.dante.service.PagamentoService;
import br.ucs.dante.support.BancoTeste;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

class PagamentoRepositoryTest {
    @Test
    void devePreservarRegistroDePagamentoSemPermitirSobrescritaOuExclusao() throws Exception {
        try (BancoTeste banco = new BancoTeste()) {
            var cliente = banco.cliente();
            var repository = new PagamentoRepository(banco.database());
            Pagamento pagamento = new Pagamento(cliente.getCodigo(), LocalDate.of(2026, 11, 26), null, new java.math.BigDecimal("50.0"), false);
            new PagamentoService().validar(pagamento);
            repository.cadastrar(pagamento);
            assertTrue(pagamento.getSequencia() > 0);
            Pagamento salvo = repository.buscar(cliente.getCodigo(), pagamento.getData(), pagamento.getSequencia());
            assertEquals(0, new java.math.BigDecimal("50.0").compareTo(salvo.getValor()));
            assertFalse(salvo.isRastreado()); // Cadastro histórico não permite inferir efeitos.
            assertFalse(salvo.isEstornado());
            assertTrue(repository.listar().stream().anyMatch(p -> p.getCodigoCliente().equals(cliente.getCodigo())));
            pagamento.setValor(new java.math.BigDecimal("80.0"));
            assertThrows(IllegalStateException.class, () -> repository.atualizar(pagamento));
            assertThrows(IllegalStateException.class, () -> repository.excluir(cliente.getCodigo(), pagamento.getData(), pagamento.getSequencia()));
            assertEquals(0, new java.math.BigDecimal("50.0").compareTo(repository.buscar(cliente.getCodigo(), pagamento.getData(), pagamento.getSequencia()).getValor()));
            assertThrows(IllegalStateException.class, () -> new ClienteRepository(banco.database()).excluir(cliente.getCodigo()));
        }
    }
}
