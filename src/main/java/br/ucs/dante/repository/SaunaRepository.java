package br.ucs.dante.repository;

import br.ucs.dante.model.ContaSauna;
import br.ucs.dante.model.Consumo;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public final class SaunaRepository {
    private final DatabaseConnection database;
    private final OperacoesServico op=new OperacoesServico();
    public SaunaRepository(DatabaseConnection database){this.database=database;}
    public List<ContaSauna> listar(LocalDate data) throws SQLException {
        try(var c=database.conectar()){return contas(c,data,null);}
    }
    public ContaSauna buscar(long id) throws SQLException {
        try(var c=database.conectar()){
            var lista=contas(c,null,id);
            if(lista.isEmpty())throw new IllegalArgumentException("Conta não encontrada.");
            return lista.getFirst();
        }
    }
    private List<ContaSauna> contas(Connection c,LocalDate data,Long id) throws SQLException {
        List<ContaSauna> lista=new ArrayList<>();
        try(var p=c.prepareStatement("""
            SELECT a.id,a.data,a.nome,coalesce(sum(c.valor*c.quantidade),0) total,
                coalesce(bool_and(c.pago),false) paga FROM sauna_contas a
            LEFT JOIN consumossauna s ON s.conta_id=a.id
            LEFT JOIN consumos c ON (c.codigo_cliente,c.data,c.sequencia)=(s.codigo_cliente,s.data,s.sequencia)
            WHERE (?::integer IS NULL OR a.data=?) AND (?::bigint IS NULL OR a.id=?)
            GROUP BY a.id ORDER BY a.nome,a.id
            """)){
            p.setObject(1,data==null?null:op.data(data));p.setObject(2,data==null?null:op.data(data));p.setObject(3,id);p.setObject(4,id);
            try(var r=p.executeQuery()){while(r.next())lista.add(new ContaSauna(r.getLong("id"),op.data(r.getInt("data")),r.getString("nome"),r.getBigDecimal("total"),r.getBoolean("paga")));}
        }
        return lista;
    }
    private ContaSauna aberta(Connection c,long id) throws SQLException {
        try(var p=c.prepareStatement("SELECT id FROM sauna_contas WHERE id=? FOR UPDATE")){
            p.setLong(1,id);try(var r=p.executeQuery()){if(!r.next())throw new IllegalArgumentException("Conta não encontrada.");}
        }
        ContaSauna conta=contas(c,null,id).getFirst();
        if(conta.paga())throw new IllegalArgumentException("Conta paga: seus registros devem ser preservados.");
        return conta;
    }
    private void vincular(Connection c,ContaSauna conta,int sequencia) throws SQLException {
        try(var p=c.prepareStatement("INSERT INTO consumossauna(codigo_cliente,data,sequencia,nome,conta_id) VALUES(0,?,?,?,?)")){
            p.setInt(1,op.data(conta.data()));p.setInt(2,sequencia);p.setString(3,conta.nome());p.setLong(4,conta.id());p.executeUpdate();
        }
    }
    public ContaSauna abrir(LocalDate data,String nome) throws SQLException {
        try(var c=database.conectar()) {
            c.setAutoCommit(false);
            try{
                op.bloquear(c);var valores=new ValoresRepository(database).consultar(c);
                if(valores==null)throw new IllegalArgumentException("Configure os preços na tela Valores antes do atendimento.");
                long id;
                try(var p=c.prepareStatement("INSERT INTO sauna_contas(data,nome) VALUES(?,?) RETURNING id")){
                    p.setInt(1,op.data(data));p.setString(2,nome);
                    try(var r=p.executeQuery()){r.next();id=r.getLong(1);}
                }catch(SQLException e){if("23505".equals(e.getSQLState()))throw new IllegalArgumentException("Já existe uma conta com esse nome nesta data.");throw e;}
                ContaSauna conta=new ContaSauna(id,data,nome,valores.sauna(),false);
                vincular(c,conta,op.consumo(c,0,data,1,1,valores.sauna(),false));
                c.commit();return conta;
            }catch(SQLException|RuntimeException e){op.rollback(c,e);throw e;}
        }
    }
    public List<Consumo> consumos(long conta) throws SQLException {
        var lista=new ArrayList<Consumo>();
        try(var c=database.conectar();var p=c.prepareStatement("""
            SELECT c.* FROM consumos c JOIN consumossauna s ON
            (s.codigo_cliente,s.data,s.sequencia)=(c.codigo_cliente,c.data,c.sequencia)
            WHERE s.conta_id=? ORDER BY c.sequencia
            """)){
            p.setLong(1,conta);try(var r=p.executeQuery()){while(r.next())lista.add(new Consumo(0,op.data(r.getInt("data")),r.getInt("sequencia"),r.getInt("codigo_produto"),r.getInt("quantidade"),r.getBigDecimal("valor"),r.getBoolean("pago")));}
        }return lista;
    }
    public void adicionar(long id,int produto,int quantidade,BigDecimal valor) throws SQLException {
        try(var c=database.conectar()){
            c.setAutoCommit(false);
            try{op.bloquear(c);ContaSauna conta=aberta(c,id);vincular(c,conta,op.consumo(c,0,conta.data(),produto,quantidade,valor,false));c.commit();}
            catch(SQLException|RuntimeException e){op.rollback(c,e);throw e;}
        }
    }
    public void excluir(long id) throws SQLException { remover(id,null); }
    public void excluirConsumo(long id,int sequencia) throws SQLException { remover(id,sequencia); }
    private void remover(long id,Integer seq) throws SQLException {
        try(var c=database.conectar()) {
            c.setAutoCommit(false);
            try{
                op.bloquear(c);aberta(c,id);
                var chaves=new ArrayList<int[]>();
                try(var p=c.prepareStatement("""
                    SELECT s.data,s.sequencia,c.codigo_produto FROM consumossauna s JOIN consumos c ON
                    (s.codigo_cliente,s.data,s.sequencia)=(c.codigo_cliente,c.data,c.sequencia)
                    WHERE s.conta_id=? AND (?::integer IS NULL OR s.sequencia=?)
                    """)){
                    p.setLong(1,id);p.setObject(2,seq);p.setObject(3,seq);
                    try(var r=p.executeQuery()){while(r.next()){
                        if(seq!=null&&r.getInt(3)==1)throw new IllegalArgumentException("A entrada da sauna só é removida junto com a conta.");
                        chaves.add(new int[]{r.getInt(1),r.getInt(2)});
                    }}
                }
                if(seq!=null&&chaves.isEmpty())throw new IllegalArgumentException("Consumo não encontrado nesta conta.");
                for(int[] k:chaves){
                    try(var p=c.prepareStatement("DELETE FROM consumossauna WHERE conta_id=? AND data=? AND sequencia=?")){p.setLong(1,id);p.setInt(2,k[0]);p.setInt(3,k[1]);p.executeUpdate();}
                    try(var p=c.prepareStatement("DELETE FROM consumos WHERE codigo_cliente=0 AND data=? AND sequencia=?")){p.setInt(1,k[0]);p.setInt(2,k[1]);p.executeUpdate();}
                }
                if(seq==null)try(var p=c.prepareStatement("DELETE FROM sauna_contas WHERE id=?")){p.setLong(1,id);p.executeUpdate();}
                c.commit();
            }catch(SQLException|RuntimeException e){op.rollback(c,e);throw e;}
        }
    }
    public void receber(long id,LocalDate data,BigDecimal recebido,BigDecimal desconto) throws SQLException {
        try(var c=database.conectar()){
            c.setAutoCommit(false);
            try{
                op.bloquear(c);ContaSauna conta=aberta(c,id);
                if(recebido.add(desconto).compareTo(conta.total())!=0)
                    throw new IllegalArgumentException("Recebimento mais desconto deve corresponder ao total da conta.");
                int dia=op.data(data),seq;
                try(var p=c.prepareStatement("SELECT coalesce(max(sequencia),0)+1 FROM pagamentos WHERE codigo_cliente=0 AND data=?")){
                    p.setInt(1,dia);try(var r=p.executeQuery()){r.next();seq=r.getInt(1);}
                }
                try(var p=c.prepareStatement("INSERT INTO pagamentos VALUES(0,?,?,?,true)")){
                    p.setInt(1,dia);p.setInt(2,seq);p.setBigDecimal(3,recebido);p.executeUpdate();
                }
                try(var p=c.prepareStatement("INSERT INTO recebimentos(codigo_cliente,data,sequencia,divida_anterior,valor_recebido,desconto,saldo_gerado) VALUES(0,?,?,?,?,?,0)")){
                    p.setInt(1,dia);p.setInt(2,seq);p.setBigDecimal(3,conta.total());p.setBigDecimal(4,recebido);p.setBigDecimal(5,desconto);p.executeUpdate();
                }
                try(var p=c.prepareStatement("""
                    INSERT INTO recebimento_efeitos SELECT 0,?,?,c.codigo_cliente,c.data,c.sequencia,
                    'QUITADO',c.codigo_produto,c.quantidade,c.valor,c.pago,true
                    FROM consumos c JOIN consumossauna s ON
                    (s.codigo_cliente,s.data,s.sequencia)=(c.codigo_cliente,c.data,c.sequencia) WHERE s.conta_id=?
                    """)){
                    p.setInt(1,dia);p.setInt(2,seq);p.setLong(3,id);p.executeUpdate();
                }
                try(var p=c.prepareStatement("UPDATE consumos c SET pago=true FROM consumossauna s WHERE s.conta_id=? AND (s.codigo_cliente,s.data,s.sequencia)=(c.codigo_cliente,c.data,c.sequencia)")){
                    p.setLong(1,id);p.executeUpdate();
                }
                if(desconto.signum()>0){
                    int ajuste=op.consumo(c,0,conta.data(),0,1,desconto.negate(),true);vincular(c,conta,ajuste);
                    try(var p=c.prepareStatement("INSERT INTO recebimento_efeitos VALUES(0,?,?,0,?,?,'DESCONTO',0,1,?,null,true)")){
                        p.setInt(1,dia);p.setInt(2,seq);p.setInt(3,op.data(conta.data()));p.setInt(4,ajuste);p.setBigDecimal(5,desconto.negate());p.executeUpdate();
                    }
                }
                c.commit();
            }catch(SQLException|RuntimeException e){op.rollback(c,e);throw e;}
        }
    }
}
