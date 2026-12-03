package br.ucs.dante.bdd;

import br.ucs.dante.model.*;
import br.ucs.dante.repository.*;
import br.ucs.dante.service.*;
import br.ucs.dante.support.AmbienteEvolucao;
import io.cucumber.java.Before;
import io.cucumber.java.After;
import io.cucumber.java.pt.*;
import io.cucumber.datatable.DataTable;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

/** Aceitação dos módulos complementares contra PostgreSQL real e dados isolados. */
public final class EvolucaoSteps {
    private AmbienteEvolucao a;
    private ValoresService valores;
    private ReservaService reservas;
    private SaunaService sauna;
    private MensalidadeService mensalidades;
    private RelatorioService relatorios;
    private Exception falha;
    private Valores candidato;
    private ContaSauna conta,outra;
    private List<ContaSauna> contas;
    private List<Consumo> consumos;
    private LocalDate dia=LocalDate.of(2026,11,18);
    private Reserva reserva;
    private List<Reserva> grade;
    private Cliente ana,bruno;
    private FichaCliente ficha;
    private ResumoFinanceiro fluxo;
    private ResultadoGeracao geracao;
    private int antes;
    private Path backup,pasta;
    private String destino;
    private String restaurado;
    private DatabaseConnection bancoRestaurado;
    private final YearMonth competencia=YearMonth.of(2026,11);
    @FunctionalInterface private interface Acao {void executar() throws Exception;}
    @Before("@US06 or @US07 or @US08 or @US09 or @US10 or @US11")
    public void preparar() throws Exception {
        a=new AmbienteEvolucao();valores=new ValoresService(new ValoresRepository(a.db()));candidato=a.valores();
        reservas=new ReservaService(new ReservaRepository(a.db()));sauna=new SaunaService(new SaunaRepository(a.db()),a.clock());
        mensalidades=new MensalidadeService(new MensalidadeRepository(a.db()),a.clock());relatorios=new RelatorioService(new RelatorioRepository(a.db()));
    }
    @After("@US06 or @US07 or @US08 or @US09 or @US10 or @US11")
    public void encerrar() throws Exception {
        try {
            if(destino!=null){
                assertTrue(destino.matches("dante_restore_bdd_[a-f0-9]{32}"));
                try(var c=a.db().conectar();var s=c.createStatement()){s.execute("DROP DATABASE IF EXISTS "+destino);}
            }
        }finally{if(a!=null)a.close();}
    }
    private BigDecimal d(String valor){return a.dinheiro(valor);}
    private void tentar(Acao acao){falha=null;try{acao.executar();}catch(Exception e){falha=e;}}
    private void clientes() throws Exception {if(ana==null)ana=a.cliente("Ana");if(bruno==null)bruno=a.cliente("Bruno");}
    private List<Consumo> cobrancas(int tipo) throws Exception{return new ConsumoRepository(a.db()).listar().stream().filter(c->c.getCodigoProduto()==tipo).toList();}
    private void soma(BigDecimal esperado,BigDecimal real){assertEquals(0,esperado.compareTo(real));}

    @Dado("que ainda não existe configuração de valores") public void semValores() throws Exception{assertNull(valores.consultar());}
    @Quando("informo os valores de sauna, aula e quadra com primeiro vencimento no dia {int}") public void informar(int dia){candidato=new Valores(d("30"),d("25"),dia,d("200"),null,null,null,null);tentar(()->valores.salvar(candidato));}
    @Então("a configuração deve ser gravada") public void gravada() throws Exception{assertNull(falha);assertEquals(1,a.contar("valores"));}
    @Então("deve ser apresentada quando eu consultar os valores novamente") public void reler() throws Exception{assertEquals(candidato,valores.consultar());}
    @Dado("que já existe uma configuração de valores") public void temValores() throws Exception{a.configurar();}
    @Quando("altero um dos valores e confirmo a atualização") public void atualizar(){candidato=new Valores(d("35"),d("25"),10,d("200"),20,d("240"),28,d("280"));tentar(()->valores.salvar(candidato));}
    @Então("a configuração existente deve ser atualizada") public void atualizada() throws Exception{assertNull(falha);assertEquals(candidato,valores.consultar());}
    @Então("deve continuar existindo apenas uma configuração de valores") public void unica() throws Exception{assertEquals(1,a.contar("valores"));}
    @Dado("que os demais valores e vencimentos informados são válidos") public void dadosValores(){candidato=a.valores();}
    @Quando("informo {string}") public void vencimentos(String descricao){
        candidato=switch(descricao){
            case "primeiro vencimento ausente"->new Valores(d("30"),d("25"),0,d("200"),null,null,null,null);
            case "primeiro vencimento no dia 28"->new Valores(d("30"),d("25"),28,d("200"),null,null,null,null);
            case "primeiro vencimento no dia 29"->new Valores(d("30"),d("25"),29,d("200"),null,null,null,null);
            case "dois vencimentos no mesmo dia"->new Valores(d("30"),d("25"),10,d("200"),10,d("240"),null,null);
            case "três vencimentos distintos até 28"->a.valores();default->throw new IllegalArgumentException(descricao);
        };tentar(()->valores.salvar(candidato));
    }
    @Então("a configuração deve ser {string}") public void resultadoValores(String resultado) throws Exception{if(resultado.equals("aceita")){assertNull(falha);assertEquals(1,a.contar("valores"));}else{assertInstanceOf(IllegalArgumentException.class,falha);assertEquals(0,a.contar("valores"));}}
    @Dado("que os demais dados de configuração são válidos") public void dadosConfig(){candidato=a.valores();}
    @Quando("tento salvar sem informar {string}") public void ausente(String campo){var v=candidato;candidato=new Valores(campo.equals("valor da sauna")?null:v.sauna(),campo.equals("valor da aula")?null:v.aula(),10,campo.equals("valor da quadra")?null:v.mensal1(),20,v.mensal2(),28,v.mensal3());tentar(()->valores.salvar(candidato));}
    @Então("a configuração deve ser rejeitada") public void rejeitada() throws Exception{assertNotNull(falha);assertEquals(0,a.contar("valores"));}
    @Então("a ausência desse campo deve ser indicada") public void ausenciaIndicada(){assertTrue(falha.getMessage().contains("Informe"));}

    @Dado("que os valores e os dados básicos da sauna estão configurados") public void saunaConfigurada() throws Exception{a.configurar();}
    @Dado("que a data de atendimento é 18\\/11\\/2026") public void dataAtendimento(){dia=LocalDate.of(2026,11,18);}
    @Quando("acesso o atendimento da sauna") public void abrirAtendimento() throws Exception{contas=sauna.listar(dia);}
    @Então("devo visualizar os clientes da sauna de 18\\/11\\/2026") public void diaCorreto() throws Exception{assertNotNull(contas);assertTrue(contas.stream().allMatch(c->c.data().equals(dia)));sauna.abrir(dia,"Presente");assertEquals(1,sauna.listar(dia).size());}
    @Dado("que o valor configurado da sauna é de 30,00 reais") public void precoSauna() throws Exception{soma(d("30"),valores.consultar().sauna());}
    @Quando("adiciono o cliente avulso {string} ao atendimento de hoje") public void avulso(String nome){tentar(()->conta=sauna.abrir(dia,nome));}
    @Então("sua conta deve ser criada com cobrança inicial de 30,00 reais") public void entrada() throws Exception{assertNull(falha);soma(d("30"),sauna.listar(dia).getFirst().total());assertEquals(1,sauna.consumos(conta.id()).size());}
    @Então("não deve ser exigido um cadastro comum para esse cliente avulso") public void interno() throws Exception{assertTrue(new ClienteRepository(a.db()).listar().isEmpty());assertEquals(0,sauna.consumos(conta.id()).getFirst().getCodigoCliente());}
    @Dado("que selecionei a conta de {string} do atendimento de hoje") public void selecionarSauna(String nome) throws Exception{conta=sauna.abrir(dia,nome);}
    @Dado("que seu total atual é de 30,00 reais") public void totalInicial(){soma(d("30"),conta.total());}
    @Quando("acrescento {int} unidades de um produto ao valor unitário de 5,00 reais") public void consumoSauna(int qtd) throws Exception{var p=a.produto("5");tentar(()->sauna.adicionar(conta,p.getCodigo(),qtd,p.getPreco()));}
    @Então("esse consumo deve aparecer na conta de {string}") public void consumoAparece(String nome) throws Exception{assertNull(falha);assertEquals(nome,conta.nome());consumos=sauna.consumos(conta.id());assertEquals(2,consumos.size());assertEquals(2,consumos.getLast().getQuantidade());}
    @Então("o total apresentado deve ser de 40,00 reais") public void totalSauna() throws Exception{soma(d("40"),sauna.listar(dia).getFirst().total());}
    @Então("o consumo deve integrar os registros de consumo do estabelecimento") public void integraConsumos() throws Exception{assertEquals(2,a.contar("consumos"));}
    @Dado("que existem duas contas avulsas na data de atendimento") public void duasContas() throws Exception{conta=sauna.abrir(dia,"Carlos");outra=sauna.abrir(dia,"Bruno");}
    @Quando("seleciono uma dessas contas") public void selecionarConta() throws Exception{consumos=sauna.consumos(conta.id());}
    @Então("devo visualizar somente os produtos e o total da conta selecionada") public void somenteConta() throws Exception{assertEquals(1,consumos.size());assertNotEquals(consumos.getFirst().getSequencia(),sauna.consumos(outra.id()).getFirst().getSequencia());soma(d("30"),conta.total());}
    @Dado("que existe uma conta da sauna de hoje ainda não paga") public void naoPaga() throws Exception{duasContas();}
    @Quando("confirmo a exclusão da conta da sauna")
    @Quando("confirmo a exclusão da reserva consultada")
    public void confirmarExclusao(){tentar(()->{if(conta!=null)sauna.excluir(conta);else reservas.excluir(reserva);});}
    @Então("a conta e seus consumos associados devem ser removidos") public void removida() throws Exception{assertNull(falha);assertTrue(sauna.consumos(conta.id()).isEmpty());assertEquals(1,sauna.listar(dia).size());}
    @Então("as demais contas devem permanecer inalteradas") public void restanteConta() throws Exception{assertEquals(outra,sauna.listar(dia).getFirst());}
    @Dado("que existe uma conta da sauna já paga") public void paga() throws Exception{conta=sauna.abrir(dia,"Carlos");sauna.receber(conta,d("30"),BigDecimal.ZERO);antes=a.contar("consumos");}
    @Quando("tento excluir essa conta") public void excluirPaga(){tentar(()->sauna.excluir(conta));}
    @Então("a exclusão deve ser rejeitada") public void exclusaoRejeitada(){assertInstanceOf(IllegalArgumentException.class,falha);}
    @Então("seus registros devem permanecer disponíveis para consulta") public void preservada() throws Exception{assertEquals(antes,a.contar("consumos"));assertTrue(sauna.listar(dia).getFirst().paga());}
    @Dado("que consultei o atendimento da sauna de 17\\/11\\/2026") public void dataAnterior() throws Exception{dia=dia.minusDays(1);conta=new SaunaRepository(a.db()).abrir(dia,"Antigo");antes=a.contar("consumos");}
    @Quando("tento {string}") public void alteracaoAntiga(String acao) throws Exception{
        var p=a.produto("5");tentar(()->{switch(acao){case "adicionar um cliente"->sauna.abrir(dia,"Novo");case "excluir um cliente"->sauna.excluir(conta);
            case "adicionar um consumo"->sauna.adicionar(conta,p.getCodigo(),1,p.getPreco());case "excluir um consumo"->sauna.excluirConsumo(conta,1);default->throw new AssertionError(acao);}});
    }
    @Então("a alteração deve ser rejeitada por atendimento fora da data atual") public void foraHoje(){assertNotNull(falha);assertTrue(falha.getMessage().contains("data atual"));}
    @Então("os registros anteriores devem ser preservados") public void anteriores() throws Exception{assertEquals(antes,a.contar("consumos"));}
    @Dado("que consultei uma conta não paga de 17\\/11\\/2026 no valor de 40,00 reais") public void contaAnterior() throws Exception{dataAnterior();var p=a.produto("10");new SaunaRepository(a.db()).adicionar(conta.id(),p.getCodigo(),1,p.getPreco());}
    @Quando("recebo o pagamento integral de 40,00 reais sem desconto") public void pagarAnterior(){tentar(()->sauna.receber(conta,d("40"),BigDecimal.ZERO));}
    @Então("o pagamento deve ser registrado") public void pagamentoRegistrado() throws Exception{assertNull(falha);assertEquals(1,a.contar("pagamentos"));}
    @Então("os consumos dessa conta devem ficar pagos") public void todosPagos() throws Exception{assertTrue(sauna.consumos(conta.id()).stream().allMatch(Consumo::getPago));}

    @Dado("que existem clientes cadastrados e uma grade de squash disponível") public void gradeDisponivel() throws Exception{clientes();}
    @Dado("que a quadra 1 está livre na segunda-feira às 18:00") public void quadraLivre() throws Exception{assertTrue(reservas.listar(1).isEmpty());}
    @Quando("reservo esse horário para os clientes {string} e {string} como jogo") public void reservarJogo(String n1,String n2){tentar(()->reserva=a.reserva(true,1,"18:00",1,ana.getCodigo(),bruno.getCodigo()));}
    @Então("os dois clientes devem integrar a mesma reserva") public void participantes() throws Exception{assertNull(falha);assertEquals(List.of(ana.getCodigo(),bruno.getCodigo()),reservas.listar(1).getFirst().clientes());}
    @Então("a ocupação deve aparecer na grade de segunda-feira") public void apareceSegunda() throws Exception{assertEquals(1,reservas.listar(1).size());}
    @Dado("que a quadra 1 está livre na terça-feira às 19:00") public void livreTerca() throws Exception{assertTrue(reservas.listar(2).isEmpty());}
    @Quando("reservo esse horário como aula para {string}") public void reservarAula(String nome){tentar(()->reserva=a.reserva(false,2,"19:00",1,ana.getCodigo()));}
    @Então("a reserva deve identificar {string} como aluna") public void aluna(String nome) throws Exception{assertNull(falha);assertFalse(reservas.listar(2).getFirst().jogo());assertEquals(List.of(ana.getCodigo()),reservas.listar(2).getFirst().clientes());}
    @Então("deve ser apresentada como aula na grade de terça-feira") public void aulaTerca() throws Exception{assertFalse(reservas.listar(2).getFirst().jogo());}
    @Dado("que a quadra 1 já está ocupada na segunda-feira às 18:00 por {string}") public void ocupada(String tipo) throws Exception{reserva=a.reserva(tipo.equals("jogo"),1,"18:00",1,ana.getCodigo());}
    @Quando("tento cadastrar outra reserva nesse mesmo dia, horário e quadra") public void conflito(){tentar(()->a.reserva(true,1,"18:00",1,bruno.getCodigo()));}
    @Então("a nova reserva deve ser rejeitada por conflito de ocupação") public void rejeitarConflito(){assertNotNull(falha);assertTrue(falha.getMessage().contains("sobreposição"));}
    @Então("a reserva anterior deve permanecer inalterada") public void preservarReserva() throws Exception{assertEquals(List.of(reserva),reservas.listar(1));}
    @Dado("que {string} já possui reserva na segunda-feira às 18:00") public void primeiraReserva(String nome) throws Exception{reserva=a.reserva(true,1,"18:00",1,ana.getCodigo());}
    @Dado("que a quadra 1 está livre na terça-feira às 18:00") public void tercaLivre() throws Exception{assertTrue(reservas.listar(2).isEmpty());}
    @Quando("cadastro uma reserva para {string} nesse horário livre") public void segundaReserva(String nome){tentar(()->a.reserva(true,2,"18:00",1,ana.getCodigo()));}
    @Então("ambas as reservas devem continuar registradas") public void ambasReservas() throws Exception{assertNull(falha);assertEquals(2,reservas.listar(null).size());}
    @Dado("que selecionei {string} e {string} para uma nova reserva de jogo") public void selecionarParticipantes(String n1,String n2){assertNotEquals(ana.getCodigo(),bruno.getCodigo());}
    @Quando("retiro {string} da seleção e confirmo a reserva em horário livre") public void retirarParticipante(String nome){tentar(()->reserva=a.reserva(true,1,"18:00",1,ana.getCodigo()));}
    @Então("somente {string} deve integrar a reserva criada") public void somenteAna(String nome) throws Exception{assertNull(falha);assertEquals(List.of(ana.getCodigo()),reservas.listar(1).getFirst().clientes());}
    @Dado("que existem reservas de segunda-feira e terça-feira") public void doisDias() throws Exception{primeiraReserva("Ana");a.reserva(false,2,"19:00",1,bruno.getCodigo());}
    @Quando("consulto a grade de segunda-feira") public void consultarSegunda() throws Exception{grade=reservas.listar(1);}
    @Então("devo visualizar apenas as reservas de segunda-feira") public void apenasSegunda(){assertEquals(List.of(reserva),grade);}
    @Dado("que existe uma reserva consultada") public void reservaConsultada() throws Exception{primeiraReserva("Ana");}
    @Então("ela deve deixar de aparecer na grade e nas consultas de reservas") public void naoAparece() throws Exception{assertNull(falha);assertTrue(reservas.listar(null).isEmpty());}
    @Quando("cancelo sua exclusão") public void cancelarReserva(){falha=null;}
    @Então("ela deve permanecer na grade e nas consultas de reservas") public void reservaMantida() throws Exception{assertEquals(List.of(reserva),reservas.listar(null));}

    @Dado("que os valores e vencimentos estão configurados") public void configuracaoMensal() throws Exception{a.configurar();clientes();}
    @Dado("que existe uma reserva de jogo com {int} participantes") public void mensalJogo(int n) throws Exception{assertEquals(2,n);reserva=a.reserva(true,1,"18:00",1,ana.getCodigo(),bruno.getCodigo());}
    @Dado("que a mensalidade da reserva é de 200,00 reais") public void mensal200() throws Exception{soma(d("200"),valores.consultar().mensal1());}
    @Dado("que a cobrança dessa reserva ainda não foi gerada para novembro de 2026") public void naoGerada() throws Exception{assertEquals(0,a.contar("mensalidades"));}
    @Quando("gero as mensalidades de novembro de 2026") public void gerarMensais(){tentar(()->geracao=mensalidades.gerar(competencia,false));}
    @Então("cada participante deve receber um consumo de mensalidade de 100,00 reais") public void mensalParticipantes() throws Exception{assertNull(falha);var lista=cobrancas(-1);assertEquals(2,lista.size());lista.forEach(c->soma(d("100"),c.getValor()));}
    @Dado("que existe uma reserva de aula para {string}") public void mensalAula(String nome) throws Exception{reserva=a.reserva(false,2,"19:00",1,ana.getCodigo());}
    @Dado("que cada aula custa 25,00 reais") public void aula25() throws Exception{soma(d("25"),valores.consultar().aula());}
    @Então("{string} deve receber um consumo de mensalidade de 100,00 reais") public void aula100(String nome) throws Exception{assertNull(falha);assertEquals(1,cobrancas(-1).size());soma(d("100"),cobrancas(-1).getFirst().getValor());}
    @Dado("que as mensalidades de novembro de 2026 já foram geradas") public void jaGeradas() throws Exception{mensalJogo(2);mensalidades.gerar(competencia,false);antes=a.contar("consumos");}
    @Quando("solicito novamente a geração para novembro de 2026") public void gerarNovamente(){gerarMensais();}
    @Então("nenhum consumo de mensalidade deve ser duplicado") public void semDuplicar() throws Exception{assertNull(falha);assertEquals(antes,a.contar("consumos"));assertEquals(0,geracao.mensalidades());}
    @Dado("que uma mensalidade de jogo com {int} participantes permanece não paga após o primeiro vencimento") public void atraso1(int qtd) throws Exception{mensalJogo(qtd);mensalidades.gerar(competencia,false);}
    @Dado("que os valores do primeiro e segundo vencimentos são 200,00 e 240,00 reais") public void faixas1() throws Exception{soma(d("240"),valores.consultar().mensal2());}
    @Dado("que nenhuma multa dessa reserva foi gerada para o mês selecionado") public void nenhumaMulta() throws Exception{assertTrue(cobrancas(-2).isEmpty());}
    @Dado("que ainda não chegou o vencimento da segunda multa") public void antesSegunda(){assertTrue(dia.getDayOfMonth()<20);}
    @Quando("gero a primeira multa do mês selecionado") public void gerarPrimeira(){tentar(()->geracao=mensalidades.gerar(competencia,true));}
    @Então("cada participante devedor deve receber um consumo de multa de 20,00 reais") public void multa20() throws Exception{assertNull(falha);assertEquals(2,cobrancas(-2).size());cobrancas(-2).forEach(c->soma(d("20"),c.getValor()));}
    @Dado("que a cobrança corresponde a {string}") public void naoElegivel(String situacao) throws Exception{
        boolean aula=situacao.contains("aula");reserva=a.reserva(!aula,1,"18:00",1,ana.getCodigo());mensalidades.gerar(competencia,false);
        if(situacao.contains("já paga"))new RecebimentoService(new RecebimentoRepository(a.db())).receberDentroDaDivida(ana.getCodigo(),dia,d("200"),BigDecimal.ZERO);
        if(situacao.contains("não vencida"))mensalidades=new MensalidadeService(new MensalidadeRepository(a.db()),Clock.fixed(Instant.parse("2026-11-09T15:00:00Z"),ZoneOffset.UTC));
    }
    @Quando("solicito a geração de multas") public void gerarMultas(){gerarPrimeira();}
    @Então("nenhum consumo de multa deve ser criado para essa cobrança") public void semMulta() throws Exception{assertNull(falha);assertTrue(cobrancas(-2).isEmpty());assertTrue(cobrancas(-3).isEmpty());}
    @Dado("que os valores do segundo e terceiro vencimentos são 240,00 e 280,00 reais") public void faixas2() throws Exception{soma(d("280"),valores.consultar().mensal3());}
    @Dado("que existe reserva de jogo com {int} participantes devedores após o segundo vencimento") public void atraso2(int qtd) throws Exception{mensalJogo(qtd);mensalidades.gerar(competencia,false);mensalidades=new MensalidadeService(new MensalidadeRepository(a.db()),Clock.fixed(Instant.parse("2026-11-25T15:00:00Z"),ZoneOffset.UTC));}
    @Dado("que essa cobrança atende à política acordada de geração de multas") public void politicaMultas() throws Exception{assertEquals(2,cobrancas(-1).size());}
    @Quando("gero a segunda multa do mês selecionado") public void gerarSegunda(){gerarPrimeira();}
    @Então("cada participante devedor deve receber um consumo adicional de 20,00 reais") public void segunda20() throws Exception{assertNull(falha);assertEquals(2,cobrancas(-3).size());cobrancas(-3).forEach(c->soma(d("20"),c.getValor()));}

    @Dado("que {string} possui reservas de quadra, aulas e consumos registrados") public void fichaPreparada(String nome) throws Exception{clientes();a.reserva(true,1,"18:00",1,ana.getCodigo());a.reserva(false,2,"19:00",1,ana.getCodigo());var p=a.produto("100");new ConsumoRepository(a.db()).cadastrar(new Consumo(ana.getCodigo(),dia,null,p.getCodigo(),1,p.getPreco(),false));}
    @Dado("que seu saldo devido é de 100,00 reais") public void saldo100() throws Exception{soma(d("100"),relatorios.ficha(ana.getCodigo()).divida());}
    @Quando("consulto a ficha de {string}") public void consultarFicha(String nome){tentar(()->ficha=relatorios.ficha(ana.getCodigo()));}
    @Então("devo visualizar suas reservas de quadra e aulas") public void reservasFicha(){assertNull(falha);assertEquals(2,ficha.reservas().size());assertTrue(ficha.reservas().stream().anyMatch(Reserva::jogo));assertTrue(ficha.reservas().stream().anyMatch(r->!r.jogo()));}
    @Então("devo visualizar todos os seus consumos") public void consumosFicha(){assertEquals(1,ficha.consumos().size());}
    @Então("o total devido apresentado deve ser de 100,00 reais") public void dividaFicha(){soma(d("100"),ficha.divida());}
    @Dado("que {string} e {string} possuem consumos distintos") public void distintos(String n1,String n2) throws Exception{clientes();var p=a.produto("10");new ConsumoRepository(a.db()).cadastrar(new Consumo(ana.getCodigo(),dia,null,p.getCodigo(),1,p.getPreco(),false));new ConsumoRepository(a.db()).cadastrar(new Consumo(bruno.getCodigo(),dia,null,p.getCodigo(),2,p.getPreco(),false));}
    @Então("os consumos exclusivos de {string} não devem aparecer na ficha de {string}") public void naoMistura(String n1,String n2){assertNull(falha);assertEquals(1,ficha.consumos().size());assertTrue(ficha.consumos().stream().allMatch(c->c.getCodigoCliente().equals(ana.getCodigo())));}
    @Dado("que não existe cliente com o código informado") public void clienteInexistente(){ana=new Cliente(Integer.MAX_VALUE,"Inexistente",null,null,null);}
    @Quando("solicito sua ficha") public void fichaInexistente(){ficha=null;consultarFicha("Inexistente");}
    @Então("devo receber indicação de cliente não encontrado") public void naoEncontrado(){assertNotNull(falha);assertTrue(falha.getMessage().contains("não encontrado"));}
    @Então("nenhuma ficha de outro cliente deve ser apresentada") public void fichaVazia(){assertNull(ficha);}
    @Dado("que na data 18\\/11\\/2026 existem os seguintes totais conhecidos") public void totais(DataTable tabela) throws Exception{
        clientes();var produto=a.produto("1");
        for(var linha:tabela.asMaps()){
            int codigo=switch(linha.get("categoria")){case "sauna"->1;case "mensalidades e multas"->-1;default->produto.getCodigo();};
            for(boolean pago:new boolean[]{true,false})new ConsumoRepository(a.db()).cadastrar(new Consumo(ana.getCodigo(),dia,null,codigo,1,d(linha.get(pago?"pago":"não pago")),pago));
        }
    }
    @Dado("que não há descontos nem saldos de pagamentos parciais nesses dados") public void semAjustes() throws Exception{assertTrue(cobrancas(0).isEmpty());}
    @Dado("que existem outros consumos em uma data diferente") public void outraData() throws Exception{var p=a.produto("999");new ConsumoRepository(a.db()).cadastrar(new Consumo(ana.getCodigo(),dia.minusDays(1),null,p.getCodigo(),1,p.getPreco(),false));}
    @Quando("consulto o fluxo de caixa de 18\\/11\\/2026") public void consultarCaixa() throws Exception{fluxo=relatorios.fluxo(dia,dia);}
    @Então("cada categoria deve apresentar seus totais pagos e não pagos conhecidos") public void totaisCorretos(){var linhas=fluxo.categorias();soma(d("30"),linhas.get(0).quitado());soma(d("40"),linhas.get(0).aberto());soma(d("100"),linhas.get(1).quitado());soma(d("120"),linhas.get(1).aberto());soma(d("20"),linhas.get(2).quitado());soma(d("10"),linhas.get(2).aberto());}
    @Então("os consumos de outras datas não devem compor esses totais") public void excluiOutraData(){soma(d("10"),fluxo.categorias().get(2).aberto());}
    @Dado("que não existem movimentos na data selecionada") public void diaVazio() throws Exception{assertEquals(0,a.contar("consumos"));}
    @Quando("consulto seu fluxo de caixa") public void fluxoVazio() throws Exception{consultarCaixa();}
    @Então("os totais pagos e não pagos de cada categoria devem ser zero") public void zeros(){fluxo.categorias().forEach(l->{assertEquals(0,l.aberto().signum());assertEquals(0,l.quitado().signum());});}

    private Path bin(){return Path.of(System.getenv().getOrDefault("DANTE_POSTGRES_BIN",".tools/pg-test-runtime/pgsql/bin"));}
    private BackupService backupService(){return new BackupService(new BackupRepository(a.db()));}
    @Dado("que existem dados consistentes no ambiente selecionado") public void dadosBackup() throws Exception{
        clientes();a.configurar();var p=a.produto("10");
        new ConsumoRepository(a.db()).cadastrar(new Consumo(ana.getCodigo(),dia,null,p.getCodigo(),1,p.getPreco(),false));
        a.reserva(true,1,"18:00",1,ana.getCodigo(),bruno.getCodigo());
    }
    @Dado("que o formato e o escopo da cópia foram definidos pela equipe") public void formato() throws Exception{pasta=Files.createTempDirectory(Path.of("target"),"backup-bdd-");backup=pasta.resolve("copia.dump");}
    @Quando("solicito uma cópia de segurança") public void criarBackup(){tentar(()->backupService().criar(bin(),backup));}
    @Então("devo obter uma cópia identificável dos dados desse escopo") public void backupExiste() throws Exception{assertNull(falha);assertTrue(Files.size(backup)>0);assertEquals("PGDMP",new String(Files.readAllBytes(backup),0,5,java.nio.charset.StandardCharsets.US_ASCII));}
    @Então("devo receber confirmação somente após sua conclusão") public void confirmacaoBackup(){assertNull(falha);assertTrue(Files.isRegularFile(backup));}
    @Dado("que existe uma cópia de segurança válida com dados conhecidos") public void backupValido() throws Exception{dadosBackup();formato();backupService().criar(bin(),backup);}
    @Dado("que o destino e os efeitos da restauração foram explicitamente definidos") public void destinoNovo(){destino="dante_restore_bdd_"+UUID.randomUUID().toString().replace("-","");}
    @Quando("restauro essa cópia no ambiente de verificação") public void restaurar(){tentar(()->restaurado=backupService().restaurar(bin(),backup,destino));}
    @Então("os dados restaurados devem corresponder à cópia") public void dadosRestaurados() throws Exception{
        assertNull(falha);assertEquals(destino,restaurado);
        bancoRestaurado=new DatabaseConnection(System.getenv("DANTE_TEST_DB_URL").replace("/dante_squash_test","/"+destino),System.getenv("DANTE_TEST_DB_USER"),System.getenv("DANTE_TEST_DB_PASSWORD")){
            @Override public java.sql.Connection conectar() throws java.sql.SQLException {var c=super.conectar();c.setSchema(a.schema());return c;}
        };
        assertEquals("Ana",new ClienteRepository(bancoRestaurado).buscarPorCodigo(ana.getCodigo()).getNome());
    }
    @Então("seus relacionamentos devem permanecer íntegros") public void integridadeBackup() throws Exception{
        assertEquals(destino,new DatabaseCheck(bancoRestaurado).verificar());
        try(var c=bancoRestaurado.conectar();var s=c.createStatement();var r=s.executeQuery("SELECT count(*) FROM consumos c JOIN clientes cl ON cl.codigo=c.codigo_cliente JOIN produtos p ON p.codigo=c.codigo_produto")){assertTrue(r.next());assertEquals(1,r.getInt(1));}
        assertEquals(1,new ReservaRepository(bancoRestaurado).listar(1).size());
        assertEquals("dante_squash_test",new DatabaseCheck(a.db()).verificar());
        assertEquals(ana.getNome(),new ClienteRepository(a.db()).buscarPorCodigo(ana.getCodigo()).getNome());
    }
    @Dado("que a cópia selecionada não pode ser restaurada") public void backupInvalido() throws Exception{formato();Files.writeString(backup,"arquivo inválido");destinoNovo();}
    @Quando("solicito sua restauração no ambiente de verificação") public void restauraInvalido(){restaurar();}
    @Então("devo receber indicação de falha") public void falhou(){assertNotNull(falha);}
    @Então("não deve ser apresentada confirmação de restauração concluída") public void naoConfirmado(){assertNull(restaurado);}
}
