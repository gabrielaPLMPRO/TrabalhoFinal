package br.ucs.dante.controller;

import br.ucs.dante.repository.*;
import br.ucs.dante.service.MensalidadeService;
import br.ucs.dante.ui.Formulario;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import java.time.Clock;
import java.time.YearMonth;

public final class MensalidadeController {
    @FXML private VBox painel;
    private final MensalidadeService service;
    public MensalidadeController(DatabaseConnection db){service=new MensalidadeService(new MensalidadeRepository(db),Clock.systemDefaultZone());}
    @FXML private void initialize(){
        Formulario f=new Formulario(painel,"Geração de mensalidades e multas");
        TextField competencia=f.texto("Competência (AAAA-MM)","competenciaMensalidade",YearMonth.now().toString());
        f.conteudo(new Label("Jogo: mensalidade rateada entre participantes. Aula: quatro aulas por aluno. Repetir não duplica cobranças."));
        Label regras=new Label("Multas somente para jogos com dívida vinculada remanescente: primeira após o vencimento 1; segunda após o vencimento 2. Preços são os da geração original.");regras.setWrapText(true);f.conteudo(regras);
        f.botao("Gerar mensalidades",()->{
            YearMonth mes=mes(competencia);if(f.confirmar("Gerar mensalidades de "+mes+" para a grade atual?"))f.mensagem(service.gerar(mes,false).toString());
        });
        f.botao("Gerar multas",()->{
            YearMonth mes=mes(competencia);if(f.confirmar("Gerar multas elegíveis de "+mes+"?"))f.mensagem(service.gerar(mes,true).toString());
        });
    }
    private YearMonth mes(TextField t){try{return YearMonth.parse(t.getText().trim());}catch(java.time.DateTimeException e){throw new IllegalArgumentException("Informe competência AAAA-MM.");}}
}
