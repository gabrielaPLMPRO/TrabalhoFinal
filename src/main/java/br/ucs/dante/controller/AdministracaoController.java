package br.ucs.dante.controller;

import br.ucs.dante.repository.*;
import br.ucs.dante.service.BackupService;
import br.ucs.dante.ui.Formulario;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.DirectoryChooser;
import java.nio.file.Path;
import java.nio.file.Files;

public final class AdministracaoController {
    @FXML private VBox painel;
    private final BackupService service;
    private Formulario f;
    private TextField bin,nome;
    @FunctionalInterface private interface Trabalho {String executar() throws Exception;}
    public AdministracaoController(DatabaseConnection db){service=new BackupService(new BackupRepository(db));}
    @FXML private void initialize(){
        f=new Formulario(painel,"Cópia de segurança e restauração");
        Path local=Path.of(".tools/pg-test-runtime/pgsql/bin").toAbsolutePath();
        String configurado=System.getenv("DANTE_POSTGRES_BIN");
        bin=f.texto("Pasta bin do PostgreSQL","postgresBin",configurado!=null?configurado:Files.isDirectory(local)?local.toString():"");
        nome=f.texto("Nome de base NOVA para restaurar","bancoRestauracao","");
        Label aviso=new Label("A cópia contém toda a base atual. Restauração somente em base nova: nunca substitui a base em uso. Em falha, o destino novo pode permanecer vazio para inspeção. Guarde o backup em local protegido.");aviso.setWrapText(true);f.conteudo(aviso);
        f.botao("Escolher pasta bin",()->{var chooser=new DirectoryChooser();var escolhido=chooser.showDialog(painel.getScene().getWindow());if(escolhido!=null)bin.setText(escolhido.toString());});
        f.botao("Gerar backup",()->{
            FileChooser chooser=new FileChooser();chooser.setTitle("Nova cópia PostgreSQL");chooser.setInitialFileName("dante-"+java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("uuuuMMdd-HHmmss"))+".dump");
            var arquivo=chooser.showSaveDialog(painel.getScene().getWindow());
            if(arquivo!=null){Path ferramentas=Path.of(bin.getText().trim()),destino=arquivo.toPath();executar(()->"Backup concluído: "+service.criar(ferramentas,destino));}
        });
        f.botao("Restaurar em base nova",()->{
            FileChooser chooser=new FileChooser();chooser.setTitle("Selecionar cópia PostgreSQL");var arquivo=chooser.showOpenDialog(painel.getScene().getWindow());
            if(arquivo!=null&&f.confirmar("Restaurar em uma base NOVA chamada "+nome.getText()+"? A base atual será preservada.")){
                Path ferramentas=Path.of(bin.getText().trim()),origem=arquivo.toPath();String destino=nome.getText().trim();
                executar(()->"Restauração concluída e estrutura verificada na base "+service.restaurar(ferramentas,origem,destino)+". A conexão atual permanece inalterada.");
            }
        });
    }
    private void executar(Trabalho trabalho){
        painel.setDisable(true);f.mensagem("Operação em andamento… aguarde a confirmação.");
        Task<String> task=new Task<>(){@Override protected String call() throws Exception{return trabalho.executar();}};
        task.setOnSucceeded(e->{painel.setDisable(false);f.mensagem(task.getValue());});
        task.setOnFailed(e->{painel.setDisable(false);f.mensagem("Operação não concluída: "+task.getException().getMessage());});
        Thread worker=new Thread(task,"backup-postgresql");worker.setDaemon(true);worker.start();
    }
}
