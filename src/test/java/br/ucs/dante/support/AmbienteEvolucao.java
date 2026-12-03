package br.ucs.dante.support;

import br.ucs.dante.model.*;
import br.ucs.dante.repository.*;
import br.ucs.dante.service.*;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.*;
import java.util.UUID;

/** Cada cenário recebe esquema próprio dentro da base estritamente de testes. */
public final class AmbienteEvolucao implements AutoCloseable {
    private final BancoTeste guarda=new BancoTeste();
    private final String schema="evolucao_"+UUID.randomUUID().toString().replace("-","");
    private final DatabaseConnection db;
    public AmbienteEvolucao() throws Exception {
        try(var c=guarda.database().conectar();var s=c.createStatement()){s.execute("CREATE SCHEMA "+schema);}
        db=new DatabaseConnection(System.getenv("DANTE_TEST_DB_URL"),System.getenv("DANTE_TEST_DB_USER"),System.getenv("DANTE_TEST_DB_PASSWORD")){
            @Override public Connection conectar() throws SQLException {Connection c=super.conectar();c.setSchema(schema);return c;}
        };
        try(var c=db.conectar();var s=c.createStatement()){s.execute(Files.readString(Path.of("database/schema.sql")));}
        catch(Exception e){close();throw e;}
    }
    public DatabaseConnection db(){return db;}
    public DatabaseConnection dbComFalhaNoCommit(){
        return new DatabaseConnection(System.getenv("DANTE_TEST_DB_URL"),System.getenv("DANTE_TEST_DB_USER"),System.getenv("DANTE_TEST_DB_PASSWORD")){
            @Override public Connection conectar() throws SQLException {
                Connection real=db.conectar();
                return (Connection)java.lang.reflect.Proxy.newProxyInstance(Connection.class.getClassLoader(),new Class<?>[]{Connection.class},(proxy,metodo,args)->{
                    if(metodo.getName().equals("commit"))throw new SQLException("Falha de commit induzida.");
                    try{return metodo.invoke(real,args);}catch(java.lang.reflect.InvocationTargetException e){throw e.getCause();}
                });
            }
        };
    }
    public String schema(){return schema;}
    public BigDecimal dinheiro(String v){return new BigDecimal(v.replace(',','.'));}
    public Clock clock(){return Clock.fixed(Instant.parse("2026-11-18T15:00:00Z"),ZoneId.of("America/Sao_Paulo"));}
    public Valores valores(){return new Valores(dinheiro("30"),dinheiro("25"),10,dinheiro("200"),20,dinheiro("240"),28,dinheiro("280"));}
    public void configurar() throws Exception {new ValoresService(new ValoresRepository(db)).salvar(valores());}
    public Cliente cliente(String nome) throws SQLException {Cliente c=new Cliente(null,nome,null,null,null);return new ClienteRepository(db).cadastrar(c);}
    public Produto produto(String preco) throws SQLException {Produto p=new Produto(null,"Produto de integração",dinheiro(preco),"UN");return new ProdutoRepository(db).cadastrar(p);}
    public Reserva reserva(boolean jogo,int dia,String hora,int quadra,int...clientes) throws Exception {
        var ids=java.util.Arrays.stream(clientes).boxed().toList();var r=new Reserva(dia,LocalTime.parse(hora),60,quadra,jogo,ids);
        new ReservaService(new ReservaRepository(db)).reservar(r);return r;
    }
    public int contar(String tabela) throws SQLException {
        if(!java.util.Set.of("valores","consumos","pagamentos","recebimentos","mensalidade_cobrancas","mensalidades","horariossquash","sauna_contas").contains(tabela))throw new IllegalArgumentException();
        try(var c=db.conectar();var s=c.createStatement();var r=s.executeQuery("SELECT count(*) FROM "+tabela)){r.next();return r.getInt(1);}
    }
    @Override public void close() throws SQLException {
        if(!schema.matches("evolucao_[a-f0-9]{32}"))throw new IllegalStateException("Esquema de teste inválido.");
        try(var c=guarda.database().conectar();var s=c.createStatement()){s.execute("DROP SCHEMA "+schema+" CASCADE");}
        guarda.close();
    }
}
