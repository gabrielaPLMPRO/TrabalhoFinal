package br.ucs.dante.controller;

import br.ucs.dante.model.*;
import br.ucs.dante.repository.*;
import br.ucs.dante.service.ReservaService;
import br.ucs.dante.ui.Formulario;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import java.time.LocalTime;

public final class ReservaController {
    @FXML private VBox painel;
    private final DatabaseConnection database;
    private final ReservaService service;
    private Formulario f;
    private ComboBox<Integer> dia;
    private TextField inicio,duracao,quadra;
    private CheckBox jogo;
    private ListView<Cliente> clientes;
    private ListView<Reserva> reservas;
    public ReservaController(DatabaseConnection db){database=db;service=new ReservaService(new ReservaRepository(db));}
    @FXML private void initialize(){
        f=new Formulario(painel,"Grade semanal de squash (1=segunda, 7=domingo)");
        dia=f.campo("Dia da semana",new ComboBox<>());dia.getItems().addAll(1,2,3,4,5,6,7);dia.setValue(1);dia.setId("diaReserva");
        inicio=f.texto("Início (HH:mm)","inicioReserva","18:00");duracao=f.texto("Duração (minutos)","duracaoReserva","60");quadra=f.texto("Número da quadra","quadraReserva","1");
        jogo=f.campo("Modalidade",new CheckBox("Jogo (desmarque para aula)"));jogo.setSelected(true);
        clientes=new ListView<>();clientes.setId("participantesReserva");clientes.setPrefHeight(150);clientes.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        clientes.setCellFactory(lista->new ListCell<>(){@Override protected void updateItem(Cliente c,boolean vazio){super.updateItem(c,vazio);setText(vazio||c==null?null:c.getCodigo()+" — "+c.getNome());}});
        f.conteudo(new Label("Participantes: use Ctrl para selecionar vários; desmarque antes de confirmar."));f.conteudo(clientes);
        reservas=new ListView<>();reservas.setId("gradeReservas");reservas.setPrefHeight(220);f.conteudo(reservas);
        f.botao("Consultar grade",this::consultar);
        f.botao("Reservar",()->{
            LocalTime hora;try{hora=LocalTime.parse(inicio.getText().trim());}catch(java.time.DateTimeException e){throw new IllegalArgumentException("Informe horário HH:mm.");}
            service.reservar(new Reserva(dia.getValue(),hora,f.inteiro(duracao),f.inteiro(quadra),jogo.isSelected(),clientes.getSelectionModel().getSelectedItems().stream().map(Cliente::getCodigo).toList()));
            consultar();f.mensagem("Reserva confirmada.");
        });
        f.botao("Excluir reserva",()->{Reserva r=reservas.getSelectionModel().getSelectedItem();if(r==null)throw new IllegalArgumentException("Selecione uma reserva.");
            if(f.confirmar("Excluir toda a reserva e seus participantes? Cobranças anteriores serão preservadas.")){service.excluir(r);consultar();f.mensagem("Reserva excluída.");}});
        f.executar(()->{clientes.getItems().setAll(new ClienteRepository(database).listar());consultar();});
    }
    private void consultar() throws Exception{reservas.getItems().setAll(service.listar(dia.getValue()));}
}
