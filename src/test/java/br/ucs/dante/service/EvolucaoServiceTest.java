package br.ucs.dante.service;

import br.ucs.dante.model.*;
import br.ucs.dante.repository.*;
import br.ucs.dante.support.AmbienteEvolucao;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import java.util.concurrent.Executors;
import static org.junit.jupiter.api.Assertions.*;

class EvolucaoServiceTest {
    @Test void valoresRejeitamFaixasIncompletasNegativasEOrdemInvertida() throws Exception {
        try(var a=new AmbienteEvolucao()){
            var s=new ValoresService(new ValoresRepository(a.db()));var v=a.valores();
            for(Valores invalido:List.of(
                new Valores(null,v.aula(),10,v.mensal1(),null,null,null,null),
                new Valores(v.sauna(),v.aula(),29,v.mensal1(),null,null,null,null),
                new Valores(v.sauna(),v.aula(),10,v.mensal1(),9,v.mensal2(),null,null),
                new Valores(v.sauna(),v.aula(),10,v.mensal1(),20,null,null,null),
                new Valores(v.sauna(),v.aula(),10,v.mensal1(),null,null,28,v.mensal3()),
                new Valores(a.dinheiro("30.001"),v.aula(),10,v.mensal1(),null,null,null,null)))
                assertThrows(IllegalArgumentException.class,()->s.salvar(invalido));
            assertEquals(0,a.contar("valores"));s.salvar(v);s.salvar(v);assertEquals(1,a.contar("valores"));
        }
    }
    @Test void reservasConcorrentesNaoSeSobrepoemEHorarioAdjacenteEPermitido() throws Exception {
        try(var a=new AmbienteEvolucao();var pool=Executors.newFixedThreadPool(2)){
            int cliente=a.cliente("Ana").getCodigo();var servico=new ReservaService(new ReservaRepository(a.db()));
            var r=new Reserva(1,LocalTime.of(18,0),60,1,true,List.of(cliente));
            var inicio=new java.util.concurrent.CountDownLatch(1);
            java.util.concurrent.Callable<Boolean> tarefa=()->{inicio.await();try{servico.reservar(r);return true;}catch(IllegalArgumentException e){return false;}};
            var f1=pool.submit(tarefa);var f2=pool.submit(tarefa);inicio.countDown();assertNotEquals(f1.get(),f2.get());
            assertThrows(IllegalArgumentException.class,()->servico.reservar(new Reserva(1,LocalTime.of(18,30),60,1,false,List.of(cliente))));
            servico.reservar(new Reserva(1,LocalTime.of(19,0),60,1,false,List.of(cliente)));
            assertEquals(2,servico.listar(1).size());
            assertThrows(IllegalArgumentException.class,()->servico.reservar(new Reserva(1,LocalTime.of(23,30),60,1,false,List.of(cliente))));
        }
    }
    @Test void saunaIsolaContasPermitePagamentoAnteriorEPreservaPagos() throws Exception {
        try(var a=new AmbienteEvolucao()){
            a.configurar();var repo=new SaunaRepository(a.db());var s=new SaunaService(repo,a.clock());var hoje=LocalDate.of(2026,11,18);
            var ana=s.abrir(hoje,"Ana");var bruno=s.abrir(hoje,"Bruno");
            assertThrows(IllegalArgumentException.class,()->s.abrir(hoje," ana "));
            var p=a.produto("5");s.adicionar(ana,p.getCodigo(),2,p.getPreco());assertEquals(2,s.consumos(ana.id()).size());
            assertEquals(1,s.consumos(bruno.id()).size());
            var antiga=repo.abrir(hoje.minusDays(1),"Ontem");
            assertThrows(IllegalArgumentException.class,()->s.adicionar(antiga,p.getCodigo(),1,p.getPreco()));
            s.receber(antiga,a.dinheiro("25"),a.dinheiro("5"));
            assertTrue(repo.listar(hoje.minusDays(1)).getFirst().paga());
            assertThrows(IllegalArgumentException.class,()->s.excluir(antiga));
            assertThrows(IllegalArgumentException.class,()->s.receber(ana,a.dinheiro("41"),BigDecimal.ZERO));
            assertFalse(repo.listar(hoje).getFirst().paga());s.receber(ana,a.dinheiro("40"),BigDecimal.ZERO);
            assertTrue(s.consumos(ana.id()).stream().allMatch(Consumo::getPago));
            assertFalse(s.consumos(bruno.id()).getFirst().getPago());
        }
    }
    @Test void mensalidadeRateiaCentavosCongelaValoresENaoDuplica() throws Exception {
        try(var a=new AmbienteEvolucao()){
            var v=a.valores();new ValoresService(new ValoresRepository(a.db())).salvar(new Valores(v.sauna(),v.aula(),10,a.dinheiro("100"),20,a.dinheiro("120"),28,a.dinheiro("140")));
            int[] clientes={a.cliente("A").getCodigo(),a.cliente("B").getCodigo(),a.cliente("C").getCodigo()};
            a.reserva(true,1,"18:00",1,clientes);var s=new MensalidadeService(new MensalidadeRepository(a.db()),a.clock());
            assertEquals(3,s.gerar(YearMonth.of(2026,11),false).mensalidades());assertEquals(0,s.gerar(YearMonth.of(2026,11),false).mensalidades());
            var valores=new ConsumoRepository(a.db()).listar().stream().map(Consumo::getValor).sorted().toList();
            assertEquals(List.of(a.dinheiro("33.33"),a.dinheiro("33.33"),a.dinheiro("33.34")),valores);
            a.configurar();assertEquals(3,s.gerar(YearMonth.of(2026,11),true).primeirasMultas());
            var multas=new ConsumoRepository(a.db()).listar().stream().filter(c->c.getCodigoProduto()==-2).map(Consumo::getValor).reduce(BigDecimal.ZERO,BigDecimal::add);
            assertEquals(0,a.dinheiro("20").compareTo(multas));assertEquals(0,s.gerar(YearMonth.of(2026,11),true).primeirasMultas());
        }
    }
    @Test void multaSegueSaldoParcialENaoPenalizaMensalidadeJaPagaComOutraDivida() throws Exception {
        try(var a=new AmbienteEvolucao()){
            a.configurar();int cliente=a.cliente("Ana").getCodigo();a.reserva(true,1,"18:00",1,cliente);
            var s=new MensalidadeService(new MensalidadeRepository(a.db()),a.clock());s.gerar(YearMonth.of(2026,11),false);
            new RecebimentoService(new RecebimentoRepository(a.db())).receberDentroDaDivida(cliente,LocalDate.of(2026,11,12),a.dinheiro("50"),BigDecimal.ZERO);
            assertEquals(1,s.gerar(YearMonth.of(2026,11),true).primeirasMultas());
            assertEquals(0,s.gerar(YearMonth.of(2026,11),true).primeirasMultas());
        }
        try(var a=new AmbienteEvolucao()){
            a.configurar();int cliente=a.cliente("Ana").getCodigo();a.reserva(true,1,"18:00",1,cliente);
            var s=new MensalidadeService(new MensalidadeRepository(a.db()),a.clock());s.gerar(YearMonth.of(2026,11),false);
            var p=a.produto("100");new ConsumoRepository(a.db()).cadastrar(new Consumo(cliente,LocalDate.of(2026,11,2),null,p.getCodigo(),1,p.getPreco(),false));
            new RecebimentoService(new RecebimentoRepository(a.db())).receberDentroDaDivida(cliente,LocalDate.of(2026,11,12),a.dinheiro("200"),BigDecimal.ZERO);
            assertEquals(0,s.gerar(YearMonth.of(2026,11),true).primeirasMultas());
        }
    }
    @Test void relatorioNaoConfundeConsumoQuitadoComCaixaENaoMisturaClientes() throws Exception {
        try(var a=new AmbienteEvolucao()){
            int ana=a.cliente("Ana").getCodigo(),bruno=a.cliente("Bruno").getCodigo();var p=a.produto("100");
            new ConsumoRepository(a.db()).cadastrar(new Consumo(ana,LocalDate.of(2026,11,18),null,p.getCodigo(),1,p.getPreco(),false));
            new ConsumoRepository(a.db()).cadastrar(new Consumo(bruno,LocalDate.of(2026,11,18),null,p.getCodigo(),2,p.getPreco(),false));
            var s=new RelatorioService(new RelatorioRepository(a.db()));assertEquals(1,s.ficha(ana).consumos().size());
            assertEquals(0,a.dinheiro("100").compareTo(s.ficha(ana).divida()));
            var recebimento=new RecebimentoService(new RecebimentoRepository(a.db())).receberDentroDaDivida(ana,LocalDate.of(2026,11,18),a.dinheiro("20"),a.dinheiro("5"));
            var caixa=s.fluxo(LocalDate.of(2026,11,18),LocalDate.of(2026,11,18));
            assertEquals(0,a.dinheiro("20").compareTo(caixa.recebido()));assertEquals(0,a.dinheiro("75").compareTo(s.ficha(ana).divida()));
            new EstornoService(new EstornoRepository(a.db())).estornar(ana,recebimento.pagamento().getData(),recebimento.pagamento().getSequencia(),"Correção");
            assertEquals(0,s.fluxo(LocalDate.of(2026,11,18),LocalDate.of(2026,11,18)).recebido().signum());
            assertThrows(IllegalArgumentException.class,()->s.ficha(Integer.MAX_VALUE));
            assertTrue(s.csv("\t=2+2").contains("'\t=2+2"));
            assertTrue(s.csv("\uFEFF@SOMA(1)").contains("'\uFEFF@SOMA(1)"));
        }
    }
}
