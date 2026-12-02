package br.ucs.dante.service;

import br.ucs.dante.model.ResultadoRecebimento;
import br.ucs.dante.repository.RecebimentoRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Objects;

/** Casos já definidos no legado: recebimento integral/parcial, sem gerar crédito. */
public final class RecebimentoService {
    private final RecebimentoRepository repository;

    public RecebimentoService(RecebimentoRepository repository) {
        this.repository = Objects.requireNonNull(repository);
    }

    public ResultadoRecebimento receberDentroDaDivida(int cliente, LocalDate data,
            BigDecimal valor, BigDecimal desconto) throws SQLException {
        if (cliente <= 0) { throw new IllegalArgumentException("Informe um cliente comum válido."); }
        if (data == null) { throw new IllegalArgumentException("Informe a data do recebimento."); }
        if (valor == null || valor.signum() <= 0) {
            throw new IllegalArgumentException("O valor recebido deve ser maior que zero.");
        }
        if (desconto == null || desconto.signum() < 0) {
            throw new IllegalArgumentException("O desconto deve ser informado e não pode ser negativo.");
        }
        new br.ucs.dante.model.Dinheiro().validar(valor);
        new br.ucs.dante.model.Dinheiro().validar(desconto);
        BigDecimal recebido = valor.setScale(2, RoundingMode.HALF_UP);
        if (recebido.signum() == 0) { throw new IllegalArgumentException("Informe um recebimento de pelo menos um centavo."); }
        return repository.receberDentroDaDivida(cliente, data, recebido,
            desconto.setScale(2, RoundingMode.HALF_UP));
    }

    public BigDecimal consultarDivida(int cliente) throws SQLException {
        if (cliente <= 0) { throw new IllegalArgumentException("Informe um cliente comum válido."); }
        return repository.consultarDivida(cliente);
    }
}
