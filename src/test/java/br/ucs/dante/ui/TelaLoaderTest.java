package br.ucs.dante.ui;

import br.ucs.dante.Inicializacao;
import br.ucs.dante.repository.DatabaseConnection;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.TableView;
import javafx.scene.layout.VBox;
import javafx.scene.Scene;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DialogPane;
import javafx.stage.Window;
import br.ucs.dante.support.BancoTeste;
import br.ucs.dante.support.CapturaInterface;
import br.ucs.dante.support.GravacaoRevisao;
import javafx.stage.Stage;
import br.ucs.dante.model.Cliente;
import br.ucs.dante.model.Produto;
import br.ucs.dante.repository.ConsumoRepository;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

/** Exercita FXML e navegação reais; a consulta JDBC devolve listas vazias. */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class TelaLoaderTest {
    private GravacaoRevisao gravacao;
    @BeforeAll
    void iniciarJavafx() throws Exception {
        CountDownLatch pronto = new CountDownLatch(1);
        Platform.startup(pronto::countDown);
        assertTrue(pronto.await(15, TimeUnit.SECONDS));
        Platform.setImplicitExit(false);
    }

    @AfterAll
    void encerrarJavafx() { Platform.exit(); }

    private void naInterface(Runnable tarefa) throws Exception {
        FutureTask<Void> futuro = new FutureTask<>(tarefa, null);
        Platform.runLater(futuro);
        futuro.get(180, TimeUnit.SECONDS);
    }

    private TelaLoader semBanco() {
        return new TelaLoader(new Inicializacao.Resultado(null, "Banco não configurado."));
    }

    @Test
    void deveDetectarRecursoAusenteComErroDescritivo() {
        IOException erro = assertThrows(IOException.class,
            () -> semBanco().recurso("/fxml/inexistente.fxml"));
        assertTrue(erro.getMessage().contains("Recurso ausente"));
    }

    @Test
    void deveBloquearCrudSemConexaoAntesDeCriarControladores() {
        for (String modulo : List.of("clientes", "produtos", "consumos", "pagamentos")) {
            assertThrows(IllegalStateException.class, () -> semBanco().carregar(modulo));
        }
    }

    @Test
    void deveRejeitarTelaDesconhecida() {
        assertThrows(IOException.class, () -> semBanco().carregar("../clientes"));
    }

    @Test
    void deveCarregarInicioENavegarSemBancoSemAbrirTelasInvalidas() throws Exception {
        naInterface(() -> {
            try {
                Parent raiz = semBanco().carregar("principal");
                Label status = (Label) raiz.lookup("#statusConexao");
                assertEquals("Banco não configurado.", status.getText());
                botao(raiz, "Clientes").fire();
                assertEquals("Conexão indisponível", ((Label) raiz.lookup("#tituloPagina")).getText());
                botao(raiz, "Configurações").fire();
                assertTrue(((Label) raiz.lookup("#descricaoConteudo")).getText().contains("DANTE_DB_PASSWORD"));
                botao(raiz, "Início").fire();
                assertEquals("Visão Geral", ((Label) raiz.lookup("#tituloPagina")).getText());
                assertEquals(2, ((VBox) raiz.lookup("#conteudoCentral")).getChildren().size());
            } catch (IOException erro) { throw new AssertionError(erro); }
        });
    }

    @Test
    void deveCarregarOsQuatroFxmlComDependenciasInjetadas() throws Exception {
        naInterface(() -> {
            DatabaseConnection database = new DatabaseConnection("jdbc:postgresql://localhost/falso", "teste", "") {
                @Override public Connection conectar() { return vazio(Connection.class); }
            };
            TelaLoader telas = new TelaLoader(new Inicializacao.Resultado(database, "Conectado"));
            try {
                Parent raiz = telas.carregar("principal");
                new Scene(raiz, 1100, 900);
                for (String modulo : List.of("Clientes", "Produtos", "Consumos", "Pagamentos")) {
                    botao(raiz, modulo).fire();
                    raiz.applyCss(); raiz.layout();
                    assertEquals(modulo, ((Label) raiz.lookup("#tituloPagina")).getText());
                    assertEquals(1, ((VBox) raiz.lookup("#conteudoCentral")).getChildren().size());
                    if (modulo.equals("Consumos")) {
                        TextField quantidade = (TextField) raiz.lookup("#campoQuantidade");
                        TextField valor = (TextField) raiz.lookup("#campoValor");
                        quantidade.setText("2"); valor.setText("10,00");
                        assertEquals("20,00", ((Label) raiz.lookup("#totalParcial")).getText());
                        valor.setText("0");
                        assertEquals("0,00", ((Label) raiz.lookup("#totalParcial")).getText());
                        valor.setText("texto");
                        assertEquals("—", ((Label) raiz.lookup("#totalParcial")).getText());
                        @SuppressWarnings("unchecked")
                        TableView<br.ucs.dante.model.Consumo> tabela =
                            (TableView<br.ucs.dante.model.Consumo>) raiz.lookup("#tabelaConsumos");
                        var consumo = new br.ucs.dante.model.Consumo(1, java.time.LocalDate.of(2026, 11, 26),
                            1, 2, 2, new java.math.BigDecimal("10.0"), true);
                        tabela.getItems().add(consumo);
                        tabela.getSelectionModel().select(consumo);
                        assertTrue(quantidade.isDisabled());
                        assertTrue(valor.isDisabled());
                        assertTrue(raiz.lookup("#campoPago").isDisabled());
                        botao(raiz, "Limpar").fire();
                        assertFalse(quantidade.isDisabled());
                        assertFalse(valor.isDisabled());
                        assertTrue(quantidade.getText().isEmpty());
                    }
                }
                botao(raiz, "Início").fire();
                assertEquals(2, ((VBox) raiz.lookup("#conteudoCentral")).getChildren().size());
            } catch (IOException erro) { throw new AssertionError(erro); }
        });
    }

    private Button botao(Parent raiz, String texto) {
        if(raiz.getScene()==null)new Scene(raiz,1100,900);
        raiz.applyCss();raiz.layout();
        return raiz.lookupAll(".button").stream().filter(Button.class::isInstance)
            .map(Button.class::cast).filter(b -> texto.equals(b.getText())).findFirst().orElseThrow();
    }

    @Test
    @Tag("postgresql")
    void deveExecutarOsModulosComplementaresPelaInterface() throws Exception {
        try(var ambiente=new br.ucs.dante.support.AmbienteEvolucao()){
            Cliente ana=ambiente.cliente("Ana da interface"),bruno=ambiente.cliente("Bruno da interface");
            ambiente.produto("5");
            naInterface(()->{
                String pastaAnterior=System.getProperty("dante.evidenciasInterface");
                Stage janela=new Stage();
                try{
                    System.setProperty("dante.evidenciasInterface",(pastaAnterior==null?"target/validacao-interface":pastaAnterior)+"/expansao");
                    Parent raiz=new TelaLoader(new Inicializacao.Resultado(ambiente.db(),"Módulos completos em base isolada")).carregar("principal");
                    Scene cena=new Scene(raiz,1280,1000);cena.getStylesheets().add(getClass().getResource("/css/styles.css").toExternalForm());
                    janela.setScene(cena);janela.setTitle("Dante - Modulos completos");
                    if(System.getProperty("dante.ffmpeg")!=null)janela.show();
                    try(var revisao=new GravacaoRevisao(janela.getTitle())){
                        var captura=new CapturaInterface();
                        botao(raiz,"Valores").fire();raiz.applyCss();raiz.layout();
                        for(var campo:java.util.Map.of("valorSauna","30","valorAula","25","vencimento1","10","valorMensal1","200","vencimento2","20","valorMensal2","240","vencimento3","28","valorMensal3","280").entrySet())
                            ((TextField)raiz.lookup("#"+campo.getKey())).setText(campo.getValue());
                        botao(raiz,"Salvar valores").fire();assertNotNull(new br.ucs.dante.repository.ValoresRepository(ambiente.db()).consultar());
                        captura.salvar(raiz,"01-valores-configurados");revisao.pausar(2);

                        botao(raiz,"Reservas de Squash").fire();raiz.applyCss();raiz.layout();
                        @SuppressWarnings("unchecked") var participantes=(javafx.scene.control.ListView<Cliente>)raiz.lookup("#participantesReserva");
                        participantes.getSelectionModel().selectAll();botao(raiz,"Reservar").fire();
                        assertEquals(1,new br.ucs.dante.repository.ReservaRepository(ambiente.db()).listar(1).size());
                        captura.salvar(raiz,"02-reserva-compartilhada");revisao.pausar(2);
                        @SuppressWarnings("unchecked") var grade=(javafx.scene.control.ListView<br.ucs.dante.model.Reserva>)raiz.lookup("#gradeReservas");
                        grade.getSelectionModel().selectFirst();AtomicReference<Throwable> falha=new AtomicReference<>();
                        responderDialogo(d->((Button)d.lookupButton(javafx.scene.control.ButtonType.NO)).fire(),falha);
                        botao(raiz,"Excluir reserva").fire();assertNull(falha.get());assertEquals(1,grade.getItems().size());

                        botao(raiz,"Mensalidades").fire();
                        responderDialogo(d->((Button)d.lookupButton(javafx.scene.control.ButtonType.YES)).fire(),falha);
                        botao(raiz,"Gerar mensalidades").fire();assertNull(falha.get());assertEquals(2,ambiente.contar("mensalidades"));
                        captura.salvar(raiz,"03-mensalidades-geradas");revisao.pausar(2);

                        botao(raiz,"Sauna").fire();raiz.applyCss();raiz.layout();((TextField)raiz.lookup("#nomeSauna")).setText("Cliente avulso da interface");botao(raiz,"Abrir conta").fire();
                        @SuppressWarnings("unchecked") var contas=(javafx.scene.control.ListView<br.ucs.dante.model.ContaSauna>)raiz.lookup("#contasSauna");
                        contas.getSelectionModel().selectFirst();
                        @SuppressWarnings("unchecked") var produtos=(ComboBox<Produto>)raiz.lookup("#produtoSauna");produtos.getSelectionModel().selectFirst();
                        ((TextField)raiz.lookup("#quantidadeSauna")).setText("2");botao(raiz,"Adicionar consumo").fire();
                        assertEquals(0,new java.math.BigDecimal("40").compareTo(contas.getSelectionModel().getSelectedItem().total()));
                        captura.salvar(raiz,"04-sauna-consumos");revisao.pausar(2);
                        responderDialogo(d->((Button)d.lookupButton(javafx.scene.control.ButtonType.YES)).fire(),falha);
                        botao(raiz,"Receber conta").fire();assertNull(falha.get());assertTrue(contas.getSelectionModel().getSelectedItem().paga());
                        captura.salvar(raiz,"05-sauna-paga");revisao.pausar(2);

                        botao(raiz,"Relatórios").fire();raiz.applyCss();raiz.layout();((TextField)raiz.lookup("#clienteRelatorio")).setText(ana.getCodigo().toString());botao(raiz,"Ficha do cliente").fire();
                        var relatorio=(javafx.scene.control.TextArea)raiz.lookup("#textoRelatorio");assertTrue(relatorio.getText().contains(ana.getNome()));assertFalse(relatorio.getText().contains(bruno.getNome()));
                        captura.salvar(raiz,"06-ficha-cliente");revisao.pausar(2);botao(raiz,"Resumo mensal").fire();
                        assertTrue(relatorio.getText().contains("Recebimentos ativos"));captura.salvar(raiz,"07-resumo-mensal");revisao.pausar(2);
                        botao(raiz,"Administração").fire();raiz.applyCss();raiz.layout();assertNotNull(raiz.lookup("#postgresBin"));
                        captura.salvar(raiz,"08-administracao");revisao.pausar(2);
                    }
                }catch(Exception e){throw new AssertionError(e);}
                finally{janela.hide();if(pastaAnterior==null)System.clearProperty("dante.evidenciasInterface");else System.setProperty("dante.evidenciasInterface",pastaAnterior);}
            });
        }
    }

    @Test
    @Tag("postgresql")
    void deveExecutarFluxoPrincipalPelaInterfaceComPostgresql() throws Exception {
        try (BancoTeste banco = new BancoTeste()) {
            naInterface(() -> {
                try {
                    TelaLoader telas = new TelaLoader(new Inicializacao.Resultado(banco.database(), "Banco real de testes"));
                    Parent raiz = telas.carregar("principal");
                    Scene cena = new Scene(raiz, 1100, 900);
                    cena.getStylesheets().add(telas.recurso("/css/styles.css").toExternalForm());
                    Stage janela = new Stage();
                    janela.setTitle("Dante - Revisao automatizada");
                    janela.setScene(cena);
                    if (System.getProperty("dante.ffmpeg") != null) { janela.show(); }
                    try (GravacaoRevisao revisao = new GravacaoRevisao(janela.getTitle())) {
                    gravacao = revisao;
                    revisao.pausar(2);
                    CapturaInterface captura = new CapturaInterface();
                    captura.salvar(raiz, "01-inicio");
                    botao(raiz, "Clientes").fire();
                    raiz.applyCss(); raiz.layout();
                    String sufixo = java.util.UUID.randomUUID().toString().substring(0, 8);
                    ((TextField) raiz.lookup("#campoNome")).setText("Cliente Fluxo " + sufixo);
                    captura.salvar(raiz, "02-cadastro-cliente");
                    revisao.pausar(3);
                    salvarEConfirmar(raiz);
                    @SuppressWarnings("unchecked")
                    TableView<Cliente> tabelaClientes = (TableView<Cliente>) raiz.lookup("#tabelaClientes");
                    Cliente cliente = tabelaClientes.getItems().stream()
                        .filter(c -> c.getNome().equals("Cliente Fluxo " + sufixo)).findFirst().orElseThrow();
                    banco.acompanharCliente(cliente.getCodigo());
                    assertTrue(cliente.getCodigo() > 0);
                    revisao.pausar(2);

                    botao(raiz, "Produtos").fire();
                    raiz.applyCss(); raiz.layout();
                    ((TextField) raiz.lookup("#campoDescricao")).setText("Produto Fluxo " + sufixo);
                    ((TextField) raiz.lookup("#campoUnidade")).setText("UN");
                    ((TextField) raiz.lookup("#campoPreco")).setText("12,50");
                    captura.salvar(raiz, "03-cadastro-produto");
                    revisao.pausar(3);
                    salvarEConfirmar(raiz);
                    @SuppressWarnings("unchecked")
                    TableView<Produto> tabelaProdutos = (TableView<Produto>) raiz.lookup("#tabelaProdutos");
                    Produto produto = tabelaProdutos.getItems().stream()
                        .filter(p -> p.getDescricao().equals("Produto Fluxo " + sufixo)).findFirst().orElseThrow();
                    banco.acompanharProduto(produto.getCodigo());
                    revisao.pausar(2);

                    botao(raiz, "Consumos").fire();
                    raiz.applyCss(); raiz.layout();
                    @SuppressWarnings("unchecked")
                    ComboBox<Cliente> clienteSelecionado = (ComboBox<Cliente>) raiz.lookup("#campoCliente");
                    @SuppressWarnings("unchecked")
                    ComboBox<Produto> produtoSelecionado = (ComboBox<Produto>) raiz.lookup("#campoProduto");
                    clienteSelecionado.setValue(cliente); produtoSelecionado.setValue(produto);
                    ((TextField) raiz.lookup("#campoQuantidade")).setText("2");
                    assertEquals("25,00", ((Label) raiz.lookup("#totalParcial")).getText());
                    captura.salvar(raiz, "04-registro-consumo");
                    revisao.pausar(3);
                    salvarEConfirmar(raiz);
                    var consumos = new ConsumoRepository(banco.database()).listar().stream()
                        .filter(c -> c.getCodigoCliente().equals(cliente.getCodigo())).toList();
                    assertEquals(1, consumos.size());
                    assertEquals(2, consumos.get(0).getQuantidade());
                    assertEquals(0, new java.math.BigDecimal("12.5").compareTo(consumos.get(0).getValor()));
                    assertFalse(consumos.get(0).getPago());
                    revisao.pausar(2);

                    botao(raiz, "Pagamentos").fire();
                    raiz.applyCss(); raiz.layout();
                    @SuppressWarnings("unchecked")
                    ComboBox<Cliente> clientePagamento = (ComboBox<Cliente>) raiz.lookup("#campoCliente");
                    clientePagamento.setValue(cliente);
                    assertEquals("25,00", ((Label) raiz.lookup("#saldoDevedor")).getText());
                    ((TextField) raiz.lookup("#campoValor")).setText("20,00");
                    ((TextField) raiz.lookup("#campoDesconto")).setText("5,00");
                    assertTrue(((javafx.scene.control.CheckBox) raiz.lookup("#campoPagamentoTotal")).isSelected());
                    captura.salvar(raiz, "05-recebimento-com-desconto");
                    revisao.pausar(3);
                    confirmarAcao(raiz, "Receber", "Pagamento confirmado");
                    var pagamentos = new br.ucs.dante.repository.PagamentoRepository(banco.database()).listar().stream()
                        .filter(p -> p.getCodigoCliente().equals(cliente.getCodigo())).toList();
                    assertEquals(1, pagamentos.size());
                    assertEquals(0, new java.math.BigDecimal("20.0").compareTo(pagamentos.get(0).getValor()));
                    assertTrue(pagamentos.get(0).getPagamentoTotal());
                    assertTrue(new ConsumoRepository(banco.database()).listar().stream()
                        .filter(c -> c.getCodigoCliente().equals(cliente.getCodigo())).allMatch(br.ucs.dante.model.Consumo::getPago));
                    @SuppressWarnings("unchecked")
                    TableView<br.ucs.dante.model.Pagamento> tabelaPagamentos =
                        (TableView<br.ucs.dante.model.Pagamento>) raiz.lookup("#tabelaPagamentos");
                    tabelaPagamentos.getSelectionModel().selectFirst();
                    assertFalse(raiz.lookup("#botaoEstornar").isDisabled());
                    assertTrue(raiz.lookup("#botaoReceber").isDisabled());
                    captura.salvar(raiz, "06-recebimento-confirmado");
                    revisao.pausar(3);
                    cancelarEstorno(raiz, false);
                    cancelarEstorno(raiz, true);
                    assertFalse(new br.ucs.dante.repository.PagamentoRepository(banco.database()).buscar(
                        cliente.getCodigo(), pagamentos.get(0).getData(), pagamentos.get(0).getSequencia()).isEstornado());
                    estornarEConfirmar(raiz);
                    var estornado = new br.ucs.dante.repository.PagamentoRepository(banco.database()).buscar(
                        cliente.getCodigo(), pagamentos.get(0).getData(), pagamentos.get(0).getSequencia());
                    assertTrue(estornado.isEstornado());
                    assertEquals("Correção de recebimento na validação", estornado.getMotivoEstorno());
                    assertEquals("25,00", ((Label) raiz.lookup("#saldoDevedor")).getText());
                    assertTrue(((Label) raiz.lookup("#situacaoPagamento")).getText().contains("Correção de recebimento"));
                    assertTrue(raiz.lookup("#botaoEstornar").isDisabled());
                    var aposEstorno = new ConsumoRepository(banco.database()).listar().stream()
                        .filter(c -> c.getCodigoCliente().equals(cliente.getCodigo())).toList();
                    assertEquals(1, aposEstorno.size());
                    assertFalse(aposEstorno.get(0).getPago());
                    captura.salvar(raiz, "07-estorno-confirmado");
                    revisao.pausar(3);
                    botao(raiz, "Início").fire();
                    assertEquals("Visão Geral", ((Label) raiz.lookup("#tituloPagina")).getText());
                    revisao.pausar(2);
                    } finally { gravacao = null; janela.hide(); }
                } catch (Exception erro) { throw new AssertionError(erro); }
            });
        }
    }

    private void salvarEConfirmar(Parent raiz) {
        confirmarAcao(raiz, "Salvar", "salvo");
    }

    private void confirmarAcao(Parent raiz, String botao, String resultadoEsperado) {
        AtomicReference<Throwable> falhaDialogo = new AtomicReference<>();
        Platform.runLater(() -> {
            Window dialogo = Window.getWindows().stream()
                .filter(w -> w.isShowing() && w.getScene().getRoot() instanceof DialogPane)
                .findFirst().orElse(null);
            try {
                assertNotNull(dialogo, "O formulário deve apresentar confirmação.");
                DialogPane conteudo = (DialogPane) dialogo.getScene().getRoot();
                assertTrue(conteudo.getContentText().contains(resultadoEsperado), conteudo.getContentText());
                if (gravacao != null) { gravacao.pausar(2); }
            } catch (Throwable erro) { falhaDialogo.set(erro); }
            finally { if (dialogo != null) { dialogo.hide(); } }
        });
        botao(raiz, botao).fire();
        if (falhaDialogo.get() != null) { throw new AssertionError(falhaDialogo.get()); }
    }

    private void estornarEConfirmar(Parent raiz) {
        AtomicReference<Throwable> falha = new AtomicReference<>();
        responderDialogo(conteudo -> {
            TextField motivo = (TextField) conteudo.lookup(".text-field");
            assertNotNull(motivo);
            motivo.setText("Correção de recebimento na validação");
            // A pausa processa eventos: só enfileirar a próxima resposta depois dela.
            if (gravacao != null) { gravacao.pausar(2); }
            responderDialogo(confirmacao -> {
                assertTrue(confirmacao.getContentText().contains("Estornar"));
                responderDialogo(sucesso -> {
                    assertTrue(sucesso.getContentText().contains("Estorno confirmado"));
                    if (gravacao != null) { gravacao.pausar(2); }
                    sucesso.getScene().getWindow().hide();
                }, falha);
                ((Button) confirmacao.lookupButton(javafx.scene.control.ButtonType.YES)).fire();
            }, falha);
            ((Button) conteudo.lookupButton(javafx.scene.control.ButtonType.OK)).fire();
        }, falha);
        botao(raiz, "Estornar").fire();
        if (falha.get() != null) { throw new AssertionError(falha.get()); }
    }

    private void cancelarEstorno(Parent raiz, boolean aposMotivo) {
        AtomicReference<Throwable> falha = new AtomicReference<>();
        responderDialogo(conteudo -> {
            if (aposMotivo) {
                ((TextField) conteudo.lookup(".text-field")).setText("Tentativa cancelada na confirmação");
                responderDialogo(confirmacao -> {
                    ((Button) confirmacao.lookupButton(javafx.scene.control.ButtonType.NO)).fire();
                }, falha);
                ((Button) conteudo.lookupButton(javafx.scene.control.ButtonType.OK)).fire();
            } else {
                ((Button) conteudo.lookupButton(javafx.scene.control.ButtonType.CANCEL)).fire();
            }
        }, falha);
        botao(raiz, "Estornar").fire();
        if (falha.get() != null) { throw new AssertionError(falha.get()); }
    }

    private void responderDialogo(java.util.function.Consumer<DialogPane> resposta, AtomicReference<Throwable> falha) {
        Platform.runLater(() -> {
            Window janela = Window.getWindows().stream()
                .filter(w -> w.isShowing() && w.getScene().getRoot() instanceof DialogPane)
                .findFirst().orElse(null);
            try {
                assertNotNull(janela, "Diálogo esperado não apareceu.");
                resposta.accept((DialogPane) janela.getScene().getRoot());
            } catch (Throwable erro) {
                falha.compareAndSet(null, erro);
                if (janela != null) { janela.hide(); }
            }
        });
    }

    private <T> T vazio(Class<T> tipo) {
        return tipo.cast(Proxy.newProxyInstance(TelaLoaderTest.class.getClassLoader(), new Class<?>[]{tipo},
            (proxy, metodo, argumentos) -> switch (metodo.getName()) {
                case "prepareStatement" -> vazio(PreparedStatement.class);
                case "executeQuery" -> vazio(ResultSet.class);
                case "next", "isClosed" -> false;
                case "close" -> null;
                case "toString" -> "JDBC vazio para teste de interface";
                default -> throw new UnsupportedOperationException(metodo.getName());
            }));
    }
}
