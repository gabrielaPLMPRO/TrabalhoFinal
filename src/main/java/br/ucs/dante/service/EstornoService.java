package br.ucs.dante.service;

import br.ucs.dante.model.ResultadoEstorno;
import br.ucs.dante.repository.EstornoRepository;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Objects;

public final class EstornoService {
    private final EstornoRepository repository;

    public EstornoService(EstornoRepository repository) { this.repository = Objects.requireNonNull(repository); }

    public ResultadoEstorno estornar(int cliente, LocalDate data, int sequencia, String motivo) throws SQLException {
        if (cliente <= 0 || sequencia <= 0 || data == null) {
            throw new IllegalArgumentException("Informe a identificação completa do recebimento.");
        }
        if (motivo == null || motivo.isBlank() || motivo.trim().length() > 500) {
            throw new IllegalArgumentException("Informe um motivo de estorno com até 500 caracteres.");
        }
        return repository.estornarMaisRecente(cliente, data, sequencia, motivo.trim());
    }
}
