package br.ucs.dante.repository;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;

/** Primitivas JDBC compartilhadas; não abre transações aninhadas. */
final class OperacoesServico {
    int data(LocalDate data) { return data.getYear()*10000 + data.getMonthValue()*100 + data.getDayOfMonth(); }
    LocalDate data(int data) { return LocalDate.of(data/10000,data/100%100,data%100); }
    void bloquear(Connection c) throws SQLException {
        try (var p=c.prepareStatement("SELECT pg_advisory_xact_lock(2026,?)")) {
            // Mesma ordem de aquisição usada por recebimentos e estornos.
            for (int chave : new int[]{3,4,20}) { p.setInt(1,chave);p.execute(); }
        }
    }
    int consumo(Connection c,int cliente,LocalDate data,int produto,int quantidade,BigDecimal valor,boolean pago) throws SQLException {
        int dia=data(data),sequencia;
        try(var p=c.prepareStatement("""
            SELECT GREATEST(COALESCE((SELECT max(sequencia) FROM consumos WHERE codigo_cliente=? AND data=?),0),
              COALESCE((SELECT max(consumo_sequencia) FROM recebimento_efeitos WHERE consumo_cliente=? AND consumo_data=?),0))+1
            """)) {
            p.setInt(1,cliente);p.setInt(2,dia);p.setInt(3,cliente);p.setInt(4,dia);
            try(var r=p.executeQuery()){r.next();sequencia=r.getInt(1);}
        }
        try(var p=c.prepareStatement("INSERT INTO consumos VALUES(?,?,?,?,?,?,?)")) {
            p.setInt(1,cliente);p.setInt(2,dia);p.setInt(3,sequencia);p.setInt(4,produto);
            p.setInt(5,quantidade);p.setBigDecimal(6,valor);p.setBoolean(7,pago);p.executeUpdate();
        }
        return sequencia;
    }
    void rollback(Connection c,Exception erro) { new TransacaoFinanceira().rollback(c,erro); }
}
