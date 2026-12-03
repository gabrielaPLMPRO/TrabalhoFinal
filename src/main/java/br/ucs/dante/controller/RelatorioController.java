package br.ucs.dante.controller;

import br.ucs.dante.repository.*;
import br.ucs.dante.service.RelatorioService;
import br.ucs.dante.ui.Formulario;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import java.nio.file.Files;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

public final class RelatorioController {
    @FXML private VBox painel;
    private final RelatorioService service;
    public RelatorioController(DatabaseConnection db){service=new RelatorioService(new RelatorioRepository(db));}
    @FXML private void initialize(){
        Formulario f=new Formulario(painel,"Ficha do cliente, caixa e resumo mensal");
        TextField codigo=f.texto("Código do cliente","clienteRelatorio","");
        DatePicker inicio=f.campo("Data inicial",new DatePicker(LocalDate.now()));inicio.setId("inicioRelatorio");
        DatePicker fim=f.campo("Data final",new DatePicker(LocalDate.now()));fim.setId("fimRelatorio");
        TextArea texto=new TextArea();texto.setId("textoRelatorio");texto.setEditable(false);texto.setWrapText(true);texto.setPrefHeight(400);f.conteudo(texto);
        f.botao("Ficha do cliente",()->{texto.clear();texto.setText(service.textoFicha(f.inteiro(codigo)));f.mensagem("Ficha consultada.");});
        f.botao("Fluxo de caixa",()->{texto.clear();texto.setText(service.textoFluxo(inicio.getValue(),fim.getValue()));f.mensagem("Período consultado.");});
        f.botao("Resumo mensal",()->{
            texto.clear();if(inicio.getValue()==null)throw new IllegalArgumentException("Informe o mês na data inicial.");
            var mes=java.time.YearMonth.from(inicio.getValue());texto.setText(service.textoFluxo(mes.atDay(1),mes.atEndOfMonth()));f.mensagem("Resumo mensal consultado.");
        });
        f.botao("Exportar CSV",()->{
            if(texto.getText().isBlank())throw new IllegalArgumentException("Consulte um relatório antes de exportar.");
            FileChooser chooser=new FileChooser();chooser.setTitle("Salvar relatório CSV");chooser.setInitialFileName("relatorio-dante.csv");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV","*.csv"));
            var arquivo=chooser.showSaveDialog(painel.getScene().getWindow());
            if(arquivo!=null){Files.writeString(arquivo.toPath(),service.csv(texto.getText()),StandardCharsets.UTF_8);f.mensagem("Relatório exportado.");}
        });
    }
}
