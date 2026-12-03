package br.ucs.dante.repository;

import br.ucs.dante.model.Reserva;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public final class ReservaRepository {
    private final DatabaseConnection database;
    public ReservaRepository(DatabaseConnection database){this.database=database;}
    public List<Reserva> listar(Integer dia) throws SQLException { try(var c=database.conectar()){return listar(c,dia);} }
    List<Reserva> listar(Connection c,Integer dia) throws SQLException {
        List<Reserva> lista=new ArrayList<>();
        try(var p=c.prepareStatement("""
            SELECT dia,horario,quadra,jogo,duracao,array_agg(codigo_cliente ORDER BY codigo_cliente) clientes
            FROM horariossquash WHERE (?::integer IS NULL OR dia=?)
            GROUP BY dia,horario,quadra,jogo,duracao ORDER BY dia,horario,quadra
            """)){
            p.setObject(1,dia);p.setObject(2,dia);
            try(var r=p.executeQuery()){
                while(r.next()){
                    var ids=new ArrayList<Integer>();
                    for(Object id:(Object[])r.getArray("clientes").getArray())ids.add(((Number)id).intValue());
                    lista.add(new Reserva(r.getInt("dia"),LocalTime.parse(r.getString("horario")),
                        r.getInt("duracao"),r.getInt("quadra"),r.getBoolean("jogo"),ids));
                }
            }
        }
        return lista;
    }
    public void reservar(Reserva r) throws SQLException {
        try(var c=database.conectar()) {
            c.setAutoCommit(false);
            try {
                new OperacoesServico().bloquear(c);
                try(var p=c.prepareStatement("LOCK TABLE horariossquash IN SHARE ROW EXCLUSIVE MODE")){p.execute();}
                int inicio=r.inicio().toSecondOfDay()/60,fim=inicio+r.duracao();
                for(Reserva existente:listar(c,r.dia())) {
                    int a=existente.inicio().toSecondOfDay()/60,b=a+existente.duracao();
                    if(existente.quadra()==r.quadra()&&inicio<b&&fim>a)
                        throw new IllegalArgumentException("Quadra ocupada: há sobreposição de horários.");
                }
                try(var p=c.prepareStatement("INSERT INTO horariossquash(dia,horario,quadra,codigo_cliente,jogo,duracao) VALUES(?,?,?,?,?,?)")) {
                    for(int cliente:r.clientes()) {
                        p.setInt(1,r.dia());p.setString(2,r.inicio().toString());p.setInt(3,r.quadra());
                        p.setInt(4,cliente);p.setBoolean(5,r.jogo());p.setInt(6,r.duracao());p.addBatch();
                    }
                    p.executeBatch();
                }
                c.commit();
            }catch(SQLException|RuntimeException e){new OperacoesServico().rollback(c,e);throw e;}
        }
    }
    public void excluir(Reserva r) throws SQLException {
        try(var c=database.conectar()) {
            c.setAutoCommit(false);
            try {
                new OperacoesServico().bloquear(c);
                try(var p=c.prepareStatement("DELETE FROM horariossquash WHERE dia=? AND horario=? AND quadra=?")){
                    p.setInt(1,r.dia());p.setString(2,r.inicio().toString());p.setInt(3,r.quadra());
                    if(p.executeUpdate()==0)throw new IllegalArgumentException("Reserva não encontrada.");
                }
                // Cobranças históricas são mantidas mesmo após retirar a reserva da grade.
                c.commit();
            }catch(SQLException|RuntimeException e){new OperacoesServico().rollback(c,e);throw e;}
        }
    }
}
