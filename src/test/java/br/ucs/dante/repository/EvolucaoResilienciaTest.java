package br.ucs.dante.repository;

import br.ucs.dante.model.*;
import br.ucs.dante.service.*;
import br.ucs.dante.support.AmbienteEvolucao;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.nio.file.*;
import java.time.*;
import static org.junit.jupiter.api.Assertions.*;

class EvolucaoResilienciaTest {
    @Test void falhaDeCommitDesfazContaEEntradaDaSauna() throws Exception {
        try(var a=new AmbienteEvolucao()){
            a.configurar();var s=new SaunaService(new SaunaRepository(a.dbComFalhaNoCommit()),a.clock());
            assertThrows(java.sql.SQLException.class,()->s.abrir(LocalDate.of(2026,11,18),"Carlos"));
            assertEquals(0,a.contar("sauna_contas"));assertEquals(0,a.contar("consumos"));
        }
    }
    @Test void falhaDeCommitDoPagamentoSaunaNaoQuitaNemCriaPagamento() throws Exception {
        try(var a=new AmbienteEvolucao()){
            a.configurar();var normal=new SaunaService(new SaunaRepository(a.db()),a.clock());var c=normal.abrir(LocalDate.of(2026,11,18),"Carlos");
            var falha=new SaunaService(new SaunaRepository(a.dbComFalhaNoCommit()),a.clock());
            assertThrows(java.sql.SQLException.class,()->falha.receber(c,a.dinheiro("25"),a.dinheiro("5")));
            assertEquals(0,a.contar("pagamentos"));assertEquals(0,a.contar("recebimentos"));assertEquals(1,a.contar("consumos"));
            assertFalse(normal.listar(c.data()).getFirst().paga());
        }
    }
    @Test void geracaoMensalReverteConsumoEControleQuandoCommitFalha() throws Exception {
        try(var a=new AmbienteEvolucao()){
            a.configurar();int cliente=a.cliente("Ana").getCodigo();a.reserva(true,1,"18:00",1,cliente);
            var falha=new MensalidadeService(new MensalidadeRepository(a.dbComFalhaNoCommit()),a.clock());
            assertThrows(java.sql.SQLException.class,()->falha.gerar(YearMonth.of(2026,11),false));
            assertEquals(0,a.contar("consumos"));assertEquals(0,a.contar("mensalidades"));assertEquals(0,a.contar("mensalidade_cobrancas"));
        }
    }
    @Test void multasConcorrentesNaoDuplicamEExcluemAlunosEPagos() throws Exception {
        try(var a=new AmbienteEvolucao();var pool=java.util.concurrent.Executors.newFixedThreadPool(2)){
            a.configurar();int ana=a.cliente("Ana").getCodigo(),bruno=a.cliente("Bruno").getCodigo();
            a.reserva(true,1,"18:00",1,ana);a.reserva(false,2,"19:00",1,bruno);
            var s=new MensalidadeService(new MensalidadeRepository(a.db()),a.clock());s.gerar(YearMonth.of(2026,11),false);
            var f1=pool.submit(()->s.gerar(YearMonth.of(2026,11),true));var f2=pool.submit(()->s.gerar(YearMonth.of(2026,11),true));
            assertEquals(1,f1.get().primeirasMultas()+f2.get().primeirasMultas());
            assertEquals(1,new ConsumoRepository(a.db()).listar().stream().filter(c->c.getCodigoProduto()==-2).count());
            new RecebimentoService(new RecebimentoRepository(a.db())).receberDentroDaDivida(ana,LocalDate.of(2026,11,18),a.dinheiro("240"),BigDecimal.ZERO);
            var tardio=new MensalidadeService(new MensalidadeRepository(a.db()),Clock.fixed(Instant.parse("2026-11-25T15:00:00Z"),ZoneOffset.UTC));
            assertEquals(0,tardio.gerar(YearMonth.of(2026,11),true).segundasMultas());
        }
    }
    @Test void segundaMultaSegueDuasQuitacoesParciaisEEstornoReabreElegibilidade() throws Exception {
        try(var a=new AmbienteEvolucao()){
            a.configurar();int cliente=a.cliente("Ana").getCodigo();a.reserva(true,1,"18:00",1,cliente);
            var mensais=new MensalidadeService(new MensalidadeRepository(a.db()),a.clock());mensais.gerar(YearMonth.of(2026,11),false);
            var recebimentos=new RecebimentoService(new RecebimentoRepository(a.db()));
            recebimentos.receberDentroDaDivida(cliente,LocalDate.of(2026,11,11),a.dinheiro("50"),BigDecimal.ZERO);
            var ultimo=recebimentos.receberDentroDaDivida(cliente,LocalDate.of(2026,11,12),a.dinheiro("150"),BigDecimal.ZERO);
            assertEquals(0,mensais.gerar(YearMonth.of(2026,11),true).primeirasMultas());
            new EstornoService(new EstornoRepository(a.db())).estornar(cliente,ultimo.pagamento().getData(),ultimo.pagamento().getSequencia(),"Correção");
            assertEquals(1,mensais.gerar(YearMonth.of(2026,11),true).primeirasMultas());
        }
    }
    @Test void migracaoIdempotentePreservaContasEParticipantes() throws Exception {
        try(var a=new AmbienteEvolucao()){
            a.configurar();int cliente=a.cliente("Ana").getCodigo();a.reserva(true,1,"18:00",1,cliente);
            var conta=new SaunaRepository(a.db()).abrir(LocalDate.of(2026,11,18),"Carlos");
            for(int n=0;n<2;n++)try(var c=a.db().conectar();var s=c.createStatement()){s.execute(Files.readString(Path.of("database/migrations/003-modulos-complementares.sql")));}
            assertEquals(1,a.contar("sauna_contas"));assertEquals(conta,new SaunaRepository(a.db()).listar(conta.data()).getFirst());assertEquals(1,a.contar("horariossquash"));
        }
    }
    @Test void backupFalhoNaoSobrescreveArquivoExistenteNemRestauraSobreBaseAtual() throws Exception {
        try(var a=new AmbienteEvolucao()){
            Path pasta=Files.createTempDirectory(Path.of("target"),"backup-regressao-");Path arquivo=pasta.resolve("existente.dump");Files.writeString(arquivo,"preservar");
            var service=new BackupService(new BackupRepository(a.db()));var bin=Path.of(System.getenv().getOrDefault("DANTE_POSTGRES_BIN",".tools/pg-test-runtime/pgsql/bin"));
            assertThrows(IllegalArgumentException.class,()->service.criar(bin,arquivo));assertEquals("preservar",Files.readString(arquivo));
            assertThrows(IllegalArgumentException.class,()->service.restaurar(bin,arquivo,"dante_squash_test"));
            assertThrows(IllegalArgumentException.class,()->service.restaurar(bin,arquivo,"postgres"));
            assertThrows(IllegalArgumentException.class,()->service.restaurar(bin,arquivo,"nome;DROP DATABASE x"));
            Path incompleto=pasta.resolve("incompleto.dump");assertThrows(IllegalArgumentException.class,()->service.criar(pasta.resolve("bin-ausente"),incompleto));assertFalse(Files.exists(incompleto));
        }
    }
}
