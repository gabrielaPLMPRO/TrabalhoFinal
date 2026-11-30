package br.ucs.dante.controller;

import br.ucs.dante.model.Cliente;
import br.ucs.dante.model.Pagamento;
import br.ucs.dante.repository.*;
import br.ucs.dante.service.EstornoService;
import br.ucs.dante.service.RecebimentoService;
import br.ucs.dante.ui.EntradaNumerica;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Objects;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.util.StringConverter;

/** Recebimento com quitação e estorno; registros confirmados são consultados, não sobrescritos. */
public final class PagamentoController {
    @FXML private ComboBox<Cliente> campoCliente;
    @FXML private DatePicker campoData;
    @FXML private TextField campoSequencia;
    @FXML private TextField campoValor;
    @FXML private TextField campoDesconto;
    @FXML private CheckBox campoPagamentoTotal;
    @FXML private Label saldoDevedor;
    @FXML private Label situacaoPagamento;
    @FXML private Button botaoReceber;
    @FXML private Button botaoEstornar;
    @FXML private TableView<Pagamento> tabelaPagamentos;
    @FXML private TableColumn<Pagamento, String> colunaCliente;
    @FXML private TableColumn<Pagamento, String> colunaData;
    @FXML private TableColumn<Pagamento, String> colunaSequencia;
    @FXML private TableColumn<Pagamento, String> colunaValor;
    @FXML private TableColumn<Pagamento, String> colunaDesconto;
    @FXML private TableColumn<Pagamento, String> colunaPagamentoTotal;
    @FXML private TableColumn<Pagamento, String> colunaSituacao;

    private final DatabaseConnection database;
    private final EntradaNumerica entrada = new EntradaNumerica();
    private final Locale brasil = Locale.forLanguageTag("pt-BR");
    private final DateTimeFormatter formatoData = DateTimeFormatter.ofPattern("dd/MM/uuuu");
    private ClienteRepository clientes;
    private PagamentoRepository pagamentos;
    private RecebimentoService recebimentos;
    private EstornoService estornos;
    private Pagamento pagamentoSelecionado;
    private BigDecimal divida = BigDecimal.ZERO;

    public PagamentoController(DatabaseConnection database) { this.database = Objects.requireNonNull(database); }

    @FXML private void initialize() {
        clientes = new ClienteRepository(database);
        pagamentos = new PagamentoRepository(database);
        recebimentos = new RecebimentoService(new RecebimentoRepository(database));
        estornos = new EstornoService(new EstornoRepository(database));
        campoCliente.setConverter(new StringConverter<Cliente>() {
            @Override public String toString(Cliente cliente) {
                return cliente == null ? "" : cliente.getCodigo() + " - " + cliente.getNome();
            }
            @Override public Cliente fromString(String texto) { return null; }
        });
        colunaCliente.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getCodigoCliente())));
        colunaData.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getData().format(formatoData)));
        colunaSequencia.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getSequencia())));
        colunaValor.setCellValueFactory(d -> new SimpleStringProperty(String.format(brasil, "%.2f", d.getValue().getValor())));
        colunaDesconto.setCellValueFactory(d -> new SimpleStringProperty(String.format(brasil, "%.2f", d.getValue().getDesconto())));
        colunaPagamentoTotal.setCellValueFactory(d -> new SimpleStringProperty(Boolean.TRUE.equals(d.getValue().getPagamentoTotal()) ? "Sim" : "Não"));
        colunaSituacao.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().isEstornado() ? "Estornado"
            : (d.getValue().isRastreado() ? "Confirmado" : "Legado")));
        tabelaPagamentos.getSelectionModel().selectedItemProperty().addListener((obs, antes, atual) -> {
            if (atual != null) { preencher(atual); }
        });
        campoCliente.valueProperty().addListener((obs, antes, atual) -> atualizarDivida());
        campoValor.textProperty().addListener((obs, antes, atual) -> preverQuitacao());
        campoDesconto.textProperty().addListener((obs, antes, atual) -> preverQuitacao());
        carregarDados();
        limpar();
    }

    private void carregarDados() {
        try {
            campoCliente.getItems().setAll(clientes.listar());
            tabelaPagamentos.getItems().setAll(pagamentos.listar());
        } catch (SQLException erro) { falhaBanco(); }
    }

    private void atualizarDivida() {
        try {
            divida = campoCliente.getValue() == null ? BigDecimal.ZERO
                : recebimentos.consultarDivida(campoCliente.getValue().getCodigo());
            saldoDevedor.setText(moeda(divida));
            preverQuitacao();
        } catch (SQLException erro) { falhaBanco(); }
    }

    private String moeda(BigDecimal valor) {
        return valor.setScale(2, RoundingMode.HALF_UP).toPlainString().replace('.', ',');
    }

    private void preverQuitacao() {
        if (pagamentoSelecionado != null) { return; }
        try {
            BigDecimal recebido = entrada.monetario(campoValor.getText());
            BigDecimal desconto = entrada.monetario(campoDesconto.getText());
            if (recebido.signum() <= 0 || desconto.signum() < 0) {
                campoPagamentoTotal.setSelected(false); return;
            }
            recebido = recebido.setScale(2, RoundingMode.HALF_UP);
            BigDecimal total = recebido.add(desconto.setScale(2, RoundingMode.HALF_UP));
            campoPagamentoTotal.setSelected(recebido.signum() > 0 && divida.signum() > 0 && total.compareTo(divida) == 0);
        } catch (IllegalArgumentException erro) { campoPagamentoTotal.setSelected(false); }
    }

    @FXML private void salvar() {
        if (pagamentoSelecionado != null) {
            alerta(Alert.AlertType.WARNING, "Recebimento confirmado", "Use estorno e registre o recebimento correto; o original permanece no histórico.");
            return;
        }
        try {
            if (campoCliente.getValue() == null) { throw new IllegalArgumentException("Selecione um cliente."); }
            if (!campoSequencia.getText().isBlank()) { throw new IllegalArgumentException("Deixe a sequência vazia para um novo recebimento."); }
            var resultado = recebimentos.receberDentroDaDivida(campoCliente.getValue().getCodigo(), campoData.getValue(),
                entrada.monetario(campoValor.getText()), entrada.monetario(campoDesconto.getText()));
            alerta(Alert.AlertType.INFORMATION, "Recebimento confirmado", "Pagamento confirmado. Sequência: "
                + resultado.pagamento().getSequencia() + ". Saldo devedor: R$ " + moeda(resultado.saldoDevedor()) + ".");
            carregarDados(); limpar();
        } catch (IllegalArgumentException | IllegalStateException erro) {
            alerta(Alert.AlertType.WARNING, "Recebimento não confirmado", erro.getMessage());
            atualizarDivida();
        } catch (SQLException erro) { falhaBanco(); }
    }

    @FXML private void pesquisar() {
        try {
            if (campoCliente.getValue() == null || campoData.getValue() == null) {
                throw new IllegalArgumentException("Selecione o cliente e a data.");
            }
            int sequencia = entrada.codigo(campoSequencia.getText());
            Pagamento encontrado = pagamentos.buscar(campoCliente.getValue().getCodigo(), campoData.getValue(), sequencia);
            if (encontrado == null) { alerta(Alert.AlertType.INFORMATION, "Pesquisa", "Pagamento não encontrado."); }
            else { preencher(encontrado); }
        } catch (IllegalArgumentException erro) { alerta(Alert.AlertType.WARNING, "Pesquisa", erro.getMessage()); }
        catch (SQLException erro) { falhaBanco(); }
    }

    @FXML private void estornar() {
        if (pagamentoSelecionado == null) {
            alerta(Alert.AlertType.WARNING, "Estorno", "Selecione ou pesquise um recebimento para estornar.");
            return;
        }
        Pagamento selecionado = pagamentoSelecionado;
        TextInputDialog motivo = new TextInputDialog();
        motivo.setTitle("Motivo do estorno");
        motivo.setHeaderText("Informe por que este recebimento será estornado.");
        motivo.setContentText("Motivo:");
        if (tabelaPagamentos.getScene() != null && tabelaPagamentos.getScene().getWindow() != null) {
            motivo.initOwner(tabelaPagamentos.getScene().getWindow());
        }
        var resposta = motivo.showAndWait();
        if (resposta.isEmpty()) { return; }
        Alert confirmacao = new Alert(Alert.AlertType.CONFIRMATION,
            "Estornar este recebimento e restaurar seus efeitos na conta do cliente? O pagamento permanecerá no histórico.",
            ButtonType.YES, ButtonType.NO);
        confirmacao.setHeaderText("Confirmar estorno");
        if (tabelaPagamentos.getScene() != null && tabelaPagamentos.getScene().getWindow() != null) {
            confirmacao.initOwner(tabelaPagamentos.getScene().getWindow());
        }
        if (confirmacao.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) { return; }
        try {
            var resultado = estornos.estornar(selecionado.getCodigoCliente(), selecionado.getData(), selecionado.getSequencia(), resposta.get());
            alerta(Alert.AlertType.INFORMATION, "Estorno confirmado", "Estorno confirmado. Saldo devedor: R$ " + moeda(resultado.dividaAtual()) + ".");
            carregarDados();
            preencher(pagamentos.buscar(selecionado.getCodigoCliente(), selecionado.getData(), selecionado.getSequencia()));
        } catch (IllegalArgumentException | IllegalStateException erro) {
            alerta(Alert.AlertType.WARNING, "Estorno não confirmado", erro.getMessage());
        } catch (SQLException erro) { falhaBanco(); }
    }

    @FXML private void limpar() {
        pagamentoSelecionado = null;
        tabelaPagamentos.getSelectionModel().clearSelection();
        bloquearCampos(false);
        campoCliente.setValue(null); campoData.setValue(LocalDate.now());
        campoSequencia.clear(); campoValor.clear(); campoDesconto.setText("0,00");
        campoPagamentoTotal.setSelected(false);
        situacaoPagamento.setText("O recebimento quita os consumos em aberto. O saldo e o indicador total são calculados pelo sistema.");
        botaoEstornar.setDisable(true);
        atualizarDivida();
        campoCliente.requestFocus();
    }

    private void bloquearCampos(boolean bloquear) {
        campoCliente.setDisable(bloquear); campoData.setDisable(bloquear);
        campoSequencia.setEditable(!bloquear);
        campoValor.setDisable(bloquear); campoDesconto.setDisable(bloquear);
        botaoReceber.setDisable(bloquear);
    }

    private void preencher(Pagamento pagamento) {
        if (pagamento == null) { return; }
        pagamentoSelecionado = pagamento;
        campoCliente.getItems().stream().filter(c -> c.getCodigo().equals(pagamento.getCodigoCliente()))
            .findFirst().ifPresent(campoCliente::setValue);
        campoData.setValue(pagamento.getData()); campoSequencia.setText(String.valueOf(pagamento.getSequencia()));
        campoValor.setText(String.format(brasil, "%.2f", pagamento.getValor()));
        campoDesconto.setText(String.format(brasil, "%.2f", pagamento.getDesconto()));
        campoPagamentoTotal.setSelected(Boolean.TRUE.equals(pagamento.getPagamentoTotal()));
        bloquearCampos(true);
        botaoEstornar.setDisable(!pagamento.isRastreado() || pagamento.isEstornado());
        if (pagamento.isEstornado()) {
            String instante = pagamento.getEstornadoEm() == null ? "" : pagamento.getEstornadoEm()
                .atZoneSameInstant(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm"));
            situacaoPagamento.setText("Estornado em " + instante + ". Motivo: " + pagamento.getMotivoEstorno());
        } else {
            situacaoPagamento.setText(pagamento.isRastreado()
                ? "Recebimento confirmado, ordem " + pagamento.getOrdemRecebimento() + ". Para corrigir, estorne e registre novamente."
                : "Cadastro legado sem trilha de quitação; não é possível inferir o estorno automaticamente.");
        }
        atualizarDivida();
    }

    private void falhaBanco() {
        alerta(Alert.AlertType.ERROR, "Resultado da operação", "Não foi possível confirmar o resultado da operação. Consulte o histórico e o saldo antes de repetir; verifique também a conexão e o esquema.");
    }

    private void alerta(Alert.AlertType tipo, String titulo, String mensagem) {
        Alert janela = new Alert(tipo, mensagem, ButtonType.OK);
        janela.setTitle(titulo); janela.setHeaderText(null);
        if (tabelaPagamentos.getScene() != null && tabelaPagamentos.getScene().getWindow() != null) {
            janela.initOwner(tabelaPagamentos.getScene().getWindow());
        }
        janela.showAndWait();
    }
}
