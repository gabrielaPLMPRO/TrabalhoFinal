package br.ucs.dante.repository;

import br.ucs.dante.service.EstornoService;
import br.ucs.dante.support.BancoTeste;
import java.math.BigDecimal;
import java.nio.file.*;
import java.sql.*;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MigracaoDecimalTest {
    @Test void reconciliaSomentePerdaBinariaEPermiteEstornoDaProvaOriginal() throws Exception {
        try(var esquema=new Legado()) {
            esquema.fixture(false);
            esquema.migrar(); esquema.migrar(); // reaplicação deve preservar o resultado.
            assertEquals("numeric",esquema.tipoPagamento());
            assertEquals(0,new BigDecimal("99999999999999.99").compareTo(
                new PagamentoRepository(esquema.database).buscar(2,LocalDate.of(2026,12,2),1).getValor()));
            var resultado=new EstornoService(new EstornoRepository(esquema.database))
                .estornar(2,LocalDate.of(2026,12,2),1,"Regressão da migração decimal");
            assertEquals(new BigDecimal("100000000000000.00"),resultado.dividaAtual());
        }
    }

    @Test void divergenciaRealAbortaMigracaoSemRepararOuConverterParcialmente() throws Exception {
        try(var esquema=new Legado()) {
            esquema.fixture(true);
            var erro=assertThrows(SQLException.class,esquema::migrar);
            assertTrue(erro.getMessage().contains("Reconciliação manual necessária"));
            assertEquals("double precision",esquema.tipoPagamento());
            try(var c=esquema.database.conectar();var r=c.createStatement().executeQuery("SELECT valor FROM pagamentos WHERE codigo_cliente=2")) {
                assertTrue(r.next()); assertEquals(0,BigDecimal.TEN.compareTo(r.getBigDecimal(1)));
            }
        }
    }

    @Test void prontidaoRecusaEsquemaQueAindaUsaPontoFlutuante() throws Exception {
        try(var esquema=new Legado()) {
            var erro=assertThrows(BancoIncompletoException.class,()->new DatabaseCheck(esquema.database).verificar());
            assertTrue(erro.getMessage().contains("numeric"));
        }
    }

    @Test void falhaNaConferenciaFinalReverteInclusiveAsConversoesDeColuna() throws Exception {
        try(var esquema=new Legado()) {
            esquema.fixture(false);
            try(var c=esquema.database.conectar()) {
                c.createStatement().execute("UPDATE recebimento_efeitos SET valor=4 WHERE tipo='QUITADO'");
            }
            var erro=assertThrows(SQLException.class,esquema::migrar);
            assertTrue(erro.getMessage().contains("Totais históricos divergem"));
            assertEquals("double precision",esquema.tipoPagamento());
        }
    }

    private class Legado implements AutoCloseable {
        final BancoTeste banco=new BancoTeste();
        final String nome="migracao_"+UUID.randomUUID().toString().replace("-","");
        final DatabaseConnection database;
        Legado() throws Exception {
            try(var c=banco.database().conectar()) { c.createStatement().execute("CREATE SCHEMA "+nome); }
            database=new DatabaseConnection(System.getenv("DANTE_TEST_DB_URL"),System.getenv("DANTE_TEST_DB_USER"),System.getenv("DANTE_TEST_DB_PASSWORD")) {
                @Override public Connection conectar() throws SQLException {
                    var c=super.conectar(); c.setSchema(nome); return c;
                }
            };
            try {
                String sql=Files.readString(Path.of("database/schema.sql"))
                    .replace("preco numeric","preco double precision").replace("valor numeric","valor double precision");
                for(String coluna:new String[]{"valorsauna","valoraulasquash","valorsquashmensal1","valorsquashmensal2","valorsquashmensal3"})
                    sql=sql.replace(coluna+" numeric",coluna+" double precision");
                try(var c=database.conectar()) { c.createStatement().execute(sql); }
            } catch(Exception erro) { close(); throw erro; }
        }
        void fixture(boolean adulterado) throws SQLException {
            try(var c=database.conectar()) {
                c.createStatement().execute("""
                    INSERT INTO clientes(codigo,nome) VALUES (2,'Cliente de migração');
                    INSERT INTO produtos VALUES (2,'Produto',1,'UN');
                    INSERT INTO consumos VALUES (2,20261202,1,2,1,100000000000000.00,true),
                                                (2,20261202,2,0,1,0.01,false);
                    INSERT INTO pagamentos VALUES (2,20261202,1,99999999999999.99,false);
                    INSERT INTO recebimentos(codigo_cliente,data,sequencia,divida_anterior,valor_recebido,desconto,saldo_gerado)
                        VALUES (2,20261202,1,100000000000000.00,99999999999999.99,0,0.01);
                    INSERT INTO recebimento_efeitos VALUES
                        (2,20261202,1,2,20261202,1,'QUITADO',2,1,100000000000000.00,false,true),
                        (2,20261202,1,2,20261202,2,'SALDO',0,1,0.01,null,false);
                    """);
                if(adulterado) c.createStatement().execute("UPDATE pagamentos SET valor=10 WHERE codigo_cliente=2");
            }
        }
        void migrar() throws Exception {
            try(var c=database.conectar()) { c.createStatement().execute(Files.readString(Path.of("database/migrations/002-dinheiro-decimal.sql"))); }
        }
        String tipoPagamento() throws SQLException {
            try(var c=database.conectar();var p=c.prepareStatement("SELECT data_type FROM information_schema.columns WHERE table_schema=? AND table_name='pagamentos' AND column_name='valor'")) {
                p.setString(1,nome);try(var r=p.executeQuery()) { r.next();return r.getString(1); }
            }
        }
        @Override public void close() throws SQLException {
            try(var c=banco.database().conectar()) { c.createStatement().execute("DROP SCHEMA "+nome+" CASCADE"); }
        }
    }
}
