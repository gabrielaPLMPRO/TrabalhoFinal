package br.ucs.dante.controller;

import br.ucs.dante.model.Valores;
import br.ucs.dante.repository.*;
import br.ucs.dante.service.ValoresService;
import br.ucs.dante.ui.Formulario;
import javafx.fxml.FXML;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

public final class ValoresController {
    @FXML private VBox painel;
    private final ValoresService service;
    private Formulario f;
    private TextField sauna,aula,d1,v1,d2,v2,d3,v3;
    public ValoresController(DatabaseConnection db){service=new ValoresService(new ValoresRepository(db));}
    @FXML private void initialize(){
        f=new Formulario(painel,"Preços de serviços e vencimentos");
        sauna=f.texto("Entrada da sauna (R$)","valorSauna","");aula=f.texto("Preço de cada aula (R$)","valorAula","");
        d1=f.texto("1º vencimento (1–28)","vencimento1","");v1=f.texto("Mensalidade da quadra (R$)","valorMensal1","");
        d2=f.texto("2º vencimento (opcional)","vencimento2","");v2=f.texto("Valor da segunda faixa (R$)","valorMensal2","");
        d3=f.texto("3º vencimento (opcional)","vencimento3","");v3=f.texto("Valor da terceira faixa (R$)","valorMensal3","");
        f.botao("Salvar valores",()->{
            service.salvar(new Valores(f.dinheiro(sauna),f.dinheiro(aula),f.inteiro(d1),f.dinheiro(v1),f.opcional(d2),f.dinheiroOpcional(v2),f.opcional(d3),f.dinheiroOpcional(v3)));
            f.mensagem("Configuração salva. Cobranças já geradas preservam os preços anteriores.");
        });
        f.botao("Consultar valores",this::consultar);f.executar(this::consultar);
    }
    private void consultar() throws Exception{
        Valores v=service.consultar();if(v==null){f.mensagem("Configure os preços antes de atender sauna e gerar mensalidades.");return;}
        sauna.setText(v.sauna().toPlainString());aula.setText(v.aula().toPlainString());d1.setText(""+v.vencimento1());v1.setText(v.mensal1().toPlainString());
        d2.setText(v.vencimento2()==null?"":""+v.vencimento2());v2.setText(v.mensal2()==null?"":v.mensal2().toPlainString());
        d3.setText(v.vencimento3()==null?"":""+v.vencimento3());v3.setText(v.mensal3()==null?"":v.mensal3().toPlainString());
    }
}
