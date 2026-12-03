package br.ucs.dante.service;

import br.ucs.dante.model.Reserva;
import br.ucs.dante.repository.ReservaRepository;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.List;

public final class ReservaService {
    private final ReservaRepository repository;
    public ReservaService(ReservaRepository repository){this.repository=repository;}
    public List<Reserva> listar(Integer dia) throws SQLException { return repository.listar(dia); }
    public void reservar(Reserva r) throws SQLException {
        if(r==null||r.dia()<1||r.dia()>7||r.quadra()<1||r.inicio()==null
                ||r.inicio().getSecond()!=0||r.inicio().getNano()!=0||r.duracao()<1
                ||r.duracao()>1440||r.inicio().toSecondOfDay()/60+r.duracao()>1440)
            throw new IllegalArgumentException("Informe dia 1–7, quadra positiva, início e duração dentro do mesmo dia.");
        if(r.clientes().isEmpty()||r.clientes().stream().anyMatch(c->c<=0)
                ||new HashSet<>(r.clientes()).size()!=r.clientes().size())
            throw new IllegalArgumentException("Selecione participantes distintos e cadastrados.");
        repository.reservar(r);
    }
    public void excluir(Reserva r) throws SQLException { if(r==null)throw new IllegalArgumentException("Selecione a reserva.");repository.excluir(r); }
}
