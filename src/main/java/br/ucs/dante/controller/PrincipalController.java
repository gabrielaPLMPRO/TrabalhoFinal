package br.ucs.dante.controller;

import br.ucs.dante.ui.TelaLoader;
import java.io.IOException;
import java.util.List;
import java.util.Objects;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.VBox;
import javafx.scene.layout.Priority;

public final class PrincipalController {
    @FXML private Label tituloPagina;
    @FXML private Label tituloConteudo;
    @FXML private Label descricaoConteudo;
    @FXML private Label statusConexao;
    @FXML private VBox conteudoCentral;

    private final TelaLoader telas;
    private List<Node> componentesIniciais;

    public PrincipalController(TelaLoader telas) {
        this.telas = Objects.requireNonNull(telas);
    }

    @FXML
    private void initialize() {
        componentesIniciais = List.copyOf(conteudoCentral.getChildren());
        statusConexao.setText(telas.status());
    }

    private void mensagem(String titulo, String descricao) {
        VBox.setVgrow(conteudoCentral, Priority.NEVER);
        conteudoCentral.getChildren().setAll(componentesIniciais);
        tituloPagina.setText(titulo);
        tituloConteudo.setText(titulo);
        descricaoConteudo.setText(descricao);
    }

    private void abrirModulo(String tela, String titulo) {
        try {
            Parent formulario = telas.carregar(tela);
            ScrollPane rolagem = new ScrollPane(formulario);
            rolagem.setFitToWidth(true);
            rolagem.setPrefViewportHeight(500);
            rolagem.setMinHeight(0);
            rolagem.setStyle("-fx-background-color: transparent; -fx-background: white;");
            VBox.setVgrow(rolagem, Priority.ALWAYS);
            VBox.setVgrow(conteudoCentral, Priority.ALWAYS);
            conteudoCentral.getChildren().setAll(rolagem);
            tituloPagina.setText(titulo);
        } catch (IllegalStateException erro) {
            mensagem("Conexão indisponível", erro.getMessage());
        } catch (IOException erro) {
            mensagem("Falha ao abrir " + titulo,
                "Não foi possível carregar a tela. Verifique os recursos da instalação.");
        }
    }


    @FXML private void abrirInicio() {
        mensagem("Visão Geral", "Selecione um módulo no menu lateral para começar.");
        tituloConteudo.setText("Bem-vindo ao Dante Sauna & Squash!");
    }
    @FXML private void abrirClientes() { abrirModulo("clientes", "Clientes"); }
    @FXML private void abrirProdutos() { abrirModulo("produtos", "Produtos"); }
    @FXML private void abrirConsumos() { abrirModulo("consumos", "Consumos"); }
    @FXML private void abrirPagamentos() { abrirModulo("pagamentos", "Pagamentos"); }
    @FXML private void abrirReservas() { abrirModulo("reservas", "Reservas de Squash"); }
    @FXML private void abrirSauna() { abrirModulo("sauna", "Sauna"); }
    @FXML private void abrirMensalidades() { abrirModulo("mensalidades", "Mensalidades"); }
    @FXML private void abrirRelatorios() { abrirModulo("relatorios", "Relatórios"); }
    @FXML private void abrirValores() { abrirModulo("valores", "Valores"); }
    @FXML private void abrirAdministracao() { abrirModulo("administracao", "Administração"); }
    @FXML private void abrirConfiguracoes() {
        mensagem("Configurações", "No Windows, abra o programa pelo iniciar.cmd para preparar e iniciar o banco local automaticamente. "
            + "Para usar outro servidor, configure DANTE_DB_URL, DANTE_DB_USER e DANTE_DB_PASSWORD antes de iniciar. "
            + "Após alterar a configuração, reinicie o programa. "
            + "Situação atual: " + telas.status());
    }
}
