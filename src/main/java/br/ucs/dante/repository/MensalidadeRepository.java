package br.ucs.dante.repository;

import br.ucs.dante.model.*;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

public final class MensalidadeRepository {
    private final DatabaseConnection database;
    private final OperacoesServico op=new OperacoesServico();
    public MensalidadeRepository(DatabaseConnection database){this.database=database;}
    private record Cobranca(int cliente,Reserva reserva,int data,int sequencia,int posicao,int participantes,Valores valores){}
    public ResultadoGeracao gerar(YearMonth competencia,LocalDate hoje,boolean multas) throws SQLException {
        try(var c=database.conectar()){
            c.setAutoCommit(false);
            try{
                op.bloquear(c);int mensalidades=0,primeiras=0,segundas=0;
                if(!multas){
                    Valores valores=new ValoresRepository(database).consultar(c);
                    if(valores==null)throw new IllegalArgumentException("Configure os preços e vencimentos na tela Valores.");
                    for(Reserva reserva:new ReservaRepository(database).listar(c,null)){
                        for(int pos=0;pos<reserva.clientes().size();pos++){
                            int cliente=reserva.clientes().get(pos);
                            if(jaGerada(c,reserva,cliente,competencia,-1)||legado(c,reserva,cliente,competencia))continue;
                            BigDecimal valor=reserva.jogo()?new Rateio().parcela(valores.mensal1(),reserva.clientes().size(),pos)
                                :valores.aula().multiply(BigDecimal.valueOf(4));
                            int seq=op.consumo(c,cliente,competencia.atDay(1),-1,1,valor,false);
                            var cobranca=new Cobranca(cliente,reserva,op.data(competencia.atDay(1)),seq,pos,reserva.clientes().size(),valores);
                            registrar(c,cobranca,competencia,-1,cobranca.data(),seq);
                            try(var p=c.prepareStatement("INSERT INTO mensalidades VALUES(?,?,?,?,?,?)")){
                                p.setInt(1,cliente);p.setInt(2,reserva.dia());p.setString(3,reserva.inicio().toString());
                                p.setInt(4,reserva.quadra());p.setInt(5,competencia.getMonthValue());p.setInt(6,competencia.getYear());p.executeUpdate();
                            }
                            mensalidades++;
                        }
                    }
                }else{
                    for(Cobranca cobranca:cobrancas(c,competencia)){
                        if(!cobranca.reserva().jogo())continue;
                        if(new DividaRastreada().restante(c,cobranca.cliente(),cobranca.data(),cobranca.sequencia()).signum()<=0)continue;
                        Valores v=cobranca.valores();
                        if(v.mensal2()!=null&&hoje.isAfter(competencia.atDay(v.vencimento1())))
                            primeiras+=multa(c,cobranca,competencia,hoje,-2,v.mensal2().subtract(v.mensal1()));
                        if(v.mensal3()!=null&&v.vencimento2()!=null&&hoje.isAfter(competencia.atDay(v.vencimento2())))
                            segundas+=multa(c,cobranca,competencia,hoje,-3,v.mensal3().subtract(v.mensal2()));
                    }
                }
                c.commit();return new ResultadoGeracao(mensalidades,primeiras,segundas);
            }catch(SQLException|RuntimeException e){op.rollback(c,e);throw e;}
        }
    }
    private int multa(Connection c,Cobranca cobranca,YearMonth mes,LocalDate data,int tipo,BigDecimal total) throws SQLException {
        if(jaGerada(c,cobranca.reserva(),cobranca.cliente(),mes,tipo))return 0;
        BigDecimal valor=new Rateio().parcela(total,cobranca.participantes(),cobranca.posicao());
        int seq=op.consumo(c,cobranca.cliente(),data,tipo,1,valor,false);
        registrar(c,cobranca,mes,tipo,op.data(data),seq);return 1;
    }
    private void registrar(Connection c,Cobranca b,YearMonth mes,int tipo,int data,int seq) throws SQLException {
        try(var p=c.prepareStatement("""
            INSERT INTO mensalidade_cobrancas(codigo_cliente,dia,horario,quadra,mes,ano,tipo,
                consumo_data,consumo_sequencia,jogo,posicao,participantes,valor1,valor2,valor3,vencimento1,vencimento2)
            VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
            """)){
            p.setInt(1,b.cliente());p.setInt(2,b.reserva().dia());p.setString(3,b.reserva().inicio().toString());p.setInt(4,b.reserva().quadra());
            p.setInt(5,mes.getMonthValue());p.setInt(6,mes.getYear());p.setInt(7,tipo);p.setInt(8,data);p.setInt(9,seq);
            p.setBoolean(10,b.reserva().jogo());p.setInt(11,b.posicao());p.setInt(12,b.participantes());
            p.setBigDecimal(13,b.valores().mensal1());p.setBigDecimal(14,b.valores().mensal2());p.setBigDecimal(15,b.valores().mensal3());
            p.setInt(16,b.valores().vencimento1());p.setObject(17,b.valores().vencimento2());
            p.executeUpdate();
        }
    }
    private boolean jaGerada(Connection c,Reserva reserva,int cliente,YearMonth mes,int tipo) throws SQLException {
        return existe(c,"SELECT 1 FROM mensalidade_cobrancas WHERE codigo_cliente=? AND dia=? AND horario=? AND quadra=? AND mes=? AND ano=? AND tipo="+tipo,reserva,cliente,mes);
    }
    private boolean legado(Connection c,Reserva reserva,int cliente,YearMonth mes) throws SQLException {
        return existe(c,"SELECT 1 FROM mensalidades WHERE codigo_cliente=? AND dia=? AND horario=? AND quadra=? AND mes=? AND ano=?",reserva,cliente,mes);
    }
    private boolean existe(Connection c,String sql,Reserva r,int cliente,YearMonth mes) throws SQLException {
        try(var p=c.prepareStatement(sql)){
            p.setInt(1,cliente);p.setInt(2,r.dia());p.setString(3,r.inicio().toString());p.setInt(4,r.quadra());p.setInt(5,mes.getMonthValue());p.setInt(6,mes.getYear());
            try(var dados=p.executeQuery()){return dados.next();}
        }
    }
    private List<Cobranca> cobrancas(Connection c,YearMonth mes) throws SQLException {
        List<Cobranca> lista=new ArrayList<>();
        try(var p=c.prepareStatement("SELECT * FROM mensalidade_cobrancas WHERE mes=? AND ano=? AND tipo=-1 ORDER BY dia,horario,quadra,codigo_cliente")){
            p.setInt(1,mes.getMonthValue());p.setInt(2,mes.getYear());
            try(var r=p.executeQuery()){while(r.next()){
                int cliente=r.getInt("codigo_cliente");
                var reserva=new Reserva(r.getInt("dia"),LocalTime.parse(r.getString("horario")),60,r.getInt("quadra"),r.getBoolean("jogo"),List.of(cliente));
                var valores=new Valores(BigDecimal.ONE,BigDecimal.ONE,r.getInt("vencimento1"),r.getBigDecimal("valor1"),
                    (Integer)r.getObject("vencimento2"),r.getBigDecimal("valor2"),null,r.getBigDecimal("valor3"));
                lista.add(new Cobranca(cliente,reserva,r.getInt("consumo_data"),r.getInt("consumo_sequencia"),r.getInt("posicao"),r.getInt("participantes"),valores));
            }}
        }return lista;
    }
}
