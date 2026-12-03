package br.ucs.dante.repository;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashSet;

/** Segue a parcela de um consumo pelos saldos de recebimentos parciais (FIFO). */
final class DividaRastreada {
    BigDecimal restante(Connection c,int cliente,int data,int sequencia) throws SQLException {
        BigDecimal parcela=null,deslocamento=BigDecimal.ZERO;
        var visitados=new HashSet<String>();
        while(visitados.add(data+":"+sequencia)) {
            try(var p=c.prepareStatement("SELECT valor*quantidade,pago FROM consumos WHERE codigo_cliente=? AND data=? AND sequencia=?")){
                p.setInt(1,cliente);p.setInt(2,data);p.setInt(3,sequencia);
                try(var r=p.executeQuery()){
                    if(!r.next())return BigDecimal.ZERO;
                    if(parcela==null)parcela=r.getBigDecimal(1);
                    if(!r.getBoolean(2))return parcela;
                }
            }
            int pgData,pgSeq;BigDecimal abatimento;
            try(var p=c.prepareStatement("""
                SELECT e.pagamento_data,e.pagamento_sequencia,r.valor_recebido+r.desconto
                FROM recebimento_efeitos e JOIN recebimentos r ON
                (r.codigo_cliente,r.data,r.sequencia)=(e.pagamento_cliente,e.pagamento_data,e.pagamento_sequencia)
                WHERE e.consumo_cliente=? AND e.consumo_data=? AND e.consumo_sequencia=?
                AND e.tipo='QUITADO' AND r.estornado_em IS NULL ORDER BY r.ordem DESC LIMIT 1
                """)) {
                p.setInt(1,cliente);p.setInt(2,data);p.setInt(3,sequencia);
                try(var r=p.executeQuery()){
                    if(!r.next())return BigDecimal.ZERO;
                    pgData=r.getInt(1);pgSeq=r.getInt(2);abatimento=r.getBigDecimal(3);
                }
            }
            try(var p=c.prepareStatement("""
                SELECT coalesce(sum(valor*quantidade),0) FROM recebimento_efeitos
                WHERE pagamento_cliente=? AND pagamento_data=? AND pagamento_sequencia=?
                AND tipo='QUITADO' AND (consumo_data,consumo_sequencia)<(?,?)
                """)){
                p.setInt(1,cliente);p.setInt(2,pgData);p.setInt(3,pgSeq);p.setInt(4,data);p.setInt(5,sequencia);
                try(var r=p.executeQuery()){r.next();deslocamento=deslocamento.add(r.getBigDecimal(1));}
            }
            BigDecimal fim=deslocamento.add(parcela);
            parcela=fim.subtract(abatimento).max(BigDecimal.ZERO).min(parcela);
            if(parcela.signum()==0)return BigDecimal.ZERO;
            deslocamento=deslocamento.subtract(abatimento).max(BigDecimal.ZERO);
            try(var p=c.prepareStatement("""
                SELECT consumo_data,consumo_sequencia FROM recebimento_efeitos
                WHERE pagamento_cliente=? AND pagamento_data=? AND pagamento_sequencia=? AND tipo='SALDO'
                """)){
                p.setInt(1,cliente);p.setInt(2,pgData);p.setInt(3,pgSeq);
                try(var r=p.executeQuery()){
                    if(!r.next())throw new IllegalStateException("Trilha financeira sem saldo remanescente.");
                    data=r.getInt(1);sequencia=r.getInt(2);
                }
            }
        }
        throw new IllegalStateException("Ciclo inesperado na trilha financeira.");
    }
}
