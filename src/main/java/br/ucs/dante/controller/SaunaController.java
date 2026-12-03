package br.ucs.dante.controller;

import br.ucs.dante.model.*;
import br.ucs.dante.repository.*;
import br.ucs.dante.service.SaunaService;
import br.ucs.dante.ui.Formulario;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;
import java.time.Clock;
import java.time.LocalDate;

public final class SaunaController {
    @FXML private VBox painel;
    private final DatabaseConnection database;
    private final SaunaService service;
    private Formulario f;
    private DatePicker data;
    private TextField nome,quantidade,valor,recebido,desconto;
    private ComboBox<Produto> produto;
    private ListView<ContaSauna> contas;
    private ListView<Consumo> consumos;
    public SaunaController(DatabaseConnection db){database=db;service=new SaunaService(new SaunaRepository(db),Clock.systemDefaultZone());}
    @FXML private void initialize(){
        f=new Formulario(painel,"Atendimento individual da sauna");data=f.campo("Data do atendimento",new DatePicker(LocalDate.now()));data.setId("dataSauna");
        nome=f.texto("Nome do cliente avulso","nomeSauna","");
        produto=f.campo("Produto",new ComboBox<>());produto.setId("produtoSauna");
        produto.setConverter(new StringConverter<>(){public String toString(Produto p){return p==null?"":p.getDescricao();}public Produto fromString(String s){return null;}});
        quantidade=f.texto("Quantidade","quantidadeSauna","1");valor=f.texto("Preço unitário (R$)","precoSauna","");
        recebido=f.texto("Recebimento (R$)","recebimentoSauna","");desconto=f.texto("Desconto (R$)","descontoSauna","0,00");
        contas=new ListView<>();contas.setId("contasSauna");contas.setPrefHeight(160);f.conteudo(contas);
        consumos=new ListView<>();consumos.setId("consumosSauna");consumos.setPrefHeight(170);
        consumos.setCellFactory(lista->new ListCell<>(){@Override protected void updateItem(Consumo c,boolean vazio){super.updateItem(c,vazio);setText(vazio||c==null?null:"Seq. "+c.getSequencia()+" | Produto "+c.getCodigoProduto()+" | "+c.getQuantidade()+" × R$ "+c.getValor()+ (c.getPago()?" | Pago":" | Em aberto"));}});f.conteudo(consumos);
        produto.valueProperty().addListener((o,a,p)->{if(p!=null)valor.setText(p.getPreco().toPlainString());});
        contas.getSelectionModel().selectedItemProperty().addListener((o,a,c)->f.executar(()->{
            consumos.getItems().clear();if(c!=null){consumos.getItems().setAll(service.consumos(c.id()));recebido.setText(c.total().toPlainString());}
        }));
        f.botao("Consultar atendimento",this::consultar);
        f.botao("Abrir conta",()->{service.abrir(data.getValue(),nome.getText());consultar();f.mensagem("Conta aberta com cobrança da entrada.");});
        f.botao("Adicionar consumo",()->{Produto p=produto.getValue();if(p==null)throw new IllegalArgumentException("Selecione produto.");
            service.adicionar(selecionada(),p.getCodigo(),f.inteiro(quantidade),f.dinheiro(valor));recarregar();f.mensagem("Consumo incluído.");});
        f.botao("Excluir consumo",()->{ContaSauna c=selecionada();Consumo consumo=consumos.getSelectionModel().getSelectedItem();if(consumo==null)throw new IllegalArgumentException("Selecione consumo.");
            if(f.confirmar("Excluir o consumo selecionado?")){service.excluirConsumo(c,consumo.getSequencia());recarregar();f.mensagem("Consumo excluído.");}});
        f.botao("Excluir conta",()->{ContaSauna c=selecionada();if(f.confirmar("Excluir a conta não paga e seus consumos?")){service.excluir(c);consultar();f.mensagem("Conta excluída.");}});
        f.botao("Receber conta",()->{ContaSauna c=selecionada();var r=f.dinheiro(recebido);var d=f.dinheiro(desconto);
            if(f.confirmar("Confirmar recebimento desta conta?")){service.receber(c,r,d);recarregar();f.mensagem("Pagamento da conta confirmado.");}});
        f.executar(()->{produto.getItems().setAll(new ProdutoRepository(database).listar().stream().filter(p->p.getCodigo()>1).toList());consultar();});
    }
    private ContaSauna selecionada(){var c=contas.getSelectionModel().getSelectedItem();if(c==null)throw new IllegalArgumentException("Selecione uma conta.");return c;}
    private void consultar() throws Exception{contas.getItems().setAll(service.listar(data.getValue()));consumos.getItems().clear();}
    private void recarregar() throws Exception{long id=selecionada().id();consultar();contas.getItems().stream().filter(c->c.id()==id).findFirst().ifPresent(c->contas.getSelectionModel().select(c));}
}
