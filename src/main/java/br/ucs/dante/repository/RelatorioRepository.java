package br.ucs.dante.repository;

import br.ucs.dante.model.*;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public final class RelatorioRepository {
    private final DatabaseConnection database;
    public RelatorioRepository(DatabaseConnection database){this.database=database;}
    public FichaCliente ficha(int cliente) throws SQLException {
        try(var c=database.conectar()){
            c.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);c.setReadOnly(true);c.setAutoCommit(false);
            String nome;
            try(var p=c.prepareStatement("SELECT nome FROM clientes WHERE codigo=? AND codigo>0")){
                p.setInt(1,cliente);try(var r=p.executeQuery()){if(!r.next())throw new IllegalArgumentException("Cliente não encontrado.");nome=r.getString(1);}
            }
            List<Reserva> reservas=new ReservaRepository(database).listar(c,null).stream().filter(r->r.clientes().contains(cliente)).toList();
            List<Consumo> consumos=new ArrayList<>();BigDecimal divida=BigDecimal.ZERO;
            try(var p=c.prepareStatement("SELECT * FROM consumos WHERE codigo_cliente=? ORDER BY data,sequencia")){
                p.setInt(1,cliente);try(var r=p.executeQuery()){while(r.next()){
                    var consumo=new Consumo(cliente,new OperacoesServico().data(r.getInt("data")),r.getInt("sequencia"),
                        r.getInt("codigo_produto"),r.getInt("quantidade"),r.getBigDecimal("valor"),r.getBoolean("pago"));
                    consumos.add(consumo);
                    if(!consumo.getPago())divida=divida.add(consumo.getValor().multiply(BigDecimal.valueOf(consumo.getQuantidade())));
                }}
            }
            c.commit();return new FichaCliente(cliente,nome,reservas,consumos,divida);
        }
    }
    public ResumoFinanceiro fluxo(LocalDate inicio,LocalDate fim) throws SQLException {
        if(inicio==null||fim==null||fim.isBefore(inicio))throw new IllegalArgumentException("Informe período válido.");
        var categorias=new ArrayList<ResumoFinanceiro.Linha>();var op=new OperacoesServico();
        try(var c=database.conectar()){
            c.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);c.setReadOnly(true);c.setAutoCommit(false);
            for(String categoria:List.of("Sauna","Mensalidades e multas","Produtos","Ajustes de desconto/saldo")){
                String filtro=switch(categoria){case "Sauna"->"codigo_produto=1";case "Mensalidades e multas"->"codigo_produto<0";
                    case "Produtos"->"codigo_produto>1";default->"codigo_produto=0";};
                try(var p=c.prepareStatement("SELECT coalesce(sum(valor*quantidade) FILTER(WHERE pago),0),coalesce(sum(valor*quantidade) FILTER(WHERE NOT pago),0) FROM consumos WHERE data BETWEEN ? AND ? AND "+filtro)){
                    p.setInt(1,op.data(inicio));p.setInt(2,op.data(fim));
                    try(var r=p.executeQuery()){r.next();categorias.add(new ResumoFinanceiro.Linha(categoria,r.getBigDecimal(1),r.getBigDecimal(2)));}
                }
            }
            BigDecimal recebido,descontos;
            try(var p=c.prepareStatement("SELECT coalesce(sum(valor_recebido),0),coalesce(sum(desconto),0) FROM recebimentos WHERE data BETWEEN ? AND ? AND estornado_em IS NULL")){
                p.setInt(1,op.data(inicio));p.setInt(2,op.data(fim));try(var r=p.executeQuery()){r.next();recebido=r.getBigDecimal(1);descontos=r.getBigDecimal(2);}
            }
            c.commit();return new ResumoFinanceiro(categorias,recebido,descontos);
        }
    }
}
