package br.ucs.dante.service;

import br.ucs.dante.model.ResultadoGeracao;
import br.ucs.dante.repository.MensalidadeRepository;
import java.sql.SQLException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;

public final class MensalidadeService {
    private final MensalidadeRepository repository;
    private final Clock clock;
    public MensalidadeService(MensalidadeRepository repository,Clock clock){this.repository=repository;this.clock=clock;}
    public ResultadoGeracao gerar(YearMonth competencia,boolean multas) throws SQLException {
        if(competencia==null||competencia.getYear()<1900||competencia.getYear()>9999)
            throw new IllegalArgumentException("Informe mês e ano válidos.");
        return repository.gerar(competencia,LocalDate.now(clock),multas);
    }
}
