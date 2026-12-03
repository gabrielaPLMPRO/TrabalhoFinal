package br.ucs.dante.ui;

import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.math.BigDecimal;
import java.sql.SQLException;

/** Componentes de formulário e comunicação de resultado, sem regras de negócio. */
public final class Formulario {
    @FunctionalInterface public interface Acao { void executar() throws Exception; }
    private final VBox painel;
    private final FlowPane campos=new FlowPane(16,12);
    private final FlowPane botoes=new FlowPane(12,10);
    private final Label mensagem=new Label();
    public Formulario(VBox painel,String titulo){
        this.painel=painel;painel.setSpacing(16);
        Label cabecalho=new Label(titulo);cabecalho.getStyleClass().add("card-title");
        mensagem.setWrapText(true);mensagem.setId("resultadoOperacao");
        painel.getChildren().addAll(cabecalho,campos,botoes,mensagem);
    }
    public <T extends Control> T campo(String nome,T controle){
        controle.setPrefWidth(220);campos.getChildren().add(new VBox(5,new Label(nome),controle));return controle;
    }
    public TextField texto(String nome,String id,String inicial){TextField t=new TextField(inicial);t.setId(id);return campo(nome,t);}
    public Button botao(String nome,Acao acao){Button b=new Button(nome);b.setOnAction(e->executar(acao));botoes.getChildren().add(b);return b;}
    public void conteudo(Node node){painel.getChildren().add(node);}
    public void executar(Acao acao){
        try{acao.executar();}
        catch(IllegalArgumentException|IllegalStateException erro){mensagem.setText(erro.getMessage());}
        catch(SQLException erro){mensagem.setText("Não foi possível concluir a operação no banco. Verifique os vínculos e a conexão; nenhuma conclusão foi confirmada.");}
        catch(Exception erro){mensagem.setText("Operação não concluída. "+(erro.getMessage()==null?"Verifique os dados e o acesso ao arquivo.":erro.getMessage()));}
    }
    public void mensagem(String texto){mensagem.setText(texto);}
    public boolean confirmar(String texto){Alert a=new Alert(Alert.AlertType.CONFIRMATION,texto,ButtonType.YES,ButtonType.NO);return a.showAndWait().orElse(ButtonType.NO)==ButtonType.YES;}
    public int inteiro(TextField campo){try{return Integer.parseInt(campo.getText().trim());}catch(NumberFormatException e){throw new IllegalArgumentException("Informe número inteiro válido em "+campo.getId()+".");}}
    public Integer opcional(TextField campo){return campo.getText().isBlank()?null:inteiro(campo);}
    public BigDecimal dinheiro(TextField campo){return new EntradaNumerica().monetario(campo.getText());}
    public BigDecimal dinheiroOpcional(TextField campo){return campo.getText().isBlank()?null:dinheiro(campo);}
}
