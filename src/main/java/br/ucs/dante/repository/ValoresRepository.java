package br.ucs.dante.repository;

import br.ucs.dante.model.Valores;
import java.sql.Connection;
import java.sql.SQLException;

public final class ValoresRepository {
    private final DatabaseConnection database;
    public ValoresRepository(DatabaseConnection database) { this.database=database; }
    public Valores consultar() throws SQLException { try(var c=database.conectar()){return consultar(c);} }
    Valores consultar(Connection c) throws SQLException {
        try(var p=c.prepareStatement("SELECT * FROM valores ORDER BY codigo");var r=p.executeQuery()) {
            if(!r.next())return null;
            Valores v=new Valores(r.getBigDecimal("valorsauna"),r.getBigDecimal("valoraulasquash"),
                r.getInt("vencimento1"),r.getBigDecimal("valorsquashmensal1"),(Integer)r.getObject("vencimento2"),
                r.getBigDecimal("valorsquashmensal2"),(Integer)r.getObject("vencimento3"),r.getBigDecimal("valorsquashmensal3"));
            if(r.next())throw new IllegalStateException("Há mais de uma configuração de valores; revise os dados existentes.");
            return v;
        }
    }
    public void salvar(Valores v) throws SQLException {
        try(var c=database.conectar()) {
            c.setAutoCommit(false);
            try {
                new OperacoesServico().bloquear(c);
                try(var p=c.prepareStatement("LOCK TABLE valores IN EXCLUSIVE MODE")){p.execute();}
                consultar(c);
                int codigo=1;
                try(var p=c.prepareStatement("SELECT codigo FROM valores");var r=p.executeQuery()){if(r.next())codigo=r.getInt(1);}
                try(var p=c.prepareStatement("""
                    INSERT INTO valores VALUES(?,?,?,?,?,?,?,?,?) ON CONFLICT(codigo) DO UPDATE SET
                    valorsauna=excluded.valorsauna,valoraulasquash=excluded.valoraulasquash,
                    vencimento1=excluded.vencimento1,valorsquashmensal1=excluded.valorsquashmensal1,
                    vencimento2=excluded.vencimento2,valorsquashmensal2=excluded.valorsquashmensal2,
                    vencimento3=excluded.vencimento3,valorsquashmensal3=excluded.valorsquashmensal3
                    """)) {
                    p.setInt(1,codigo);p.setBigDecimal(2,v.sauna());p.setBigDecimal(3,v.aula());p.setInt(4,v.vencimento1());
                    p.setBigDecimal(5,v.mensal1());p.setObject(6,v.vencimento2());p.setBigDecimal(7,v.mensal2());
                    p.setObject(8,v.vencimento3());p.setBigDecimal(9,v.mensal3());p.executeUpdate();
                }
                c.commit();
            } catch(SQLException|RuntimeException e){new OperacoesServico().rollback(c,e);throw e;}
        }
    }
}
