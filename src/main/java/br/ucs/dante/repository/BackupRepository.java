package br.ucs.dante.repository;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** Executa ferramentas oficiais sem shell e sem senha nos argumentos. */
public final class BackupRepository {
    private final DatabaseConnection database;
    public BackupRepository(DatabaseConnection database){this.database=database;}
    private URI endereco(){return URI.create(database.urlBackup().substring("jdbc:".length()));}
    private String banco(){return endereco().getPath().substring(1);}
    private void executar(Path bin,String ferramenta,List<String> argumentos) throws IOException,InterruptedException {
        Path executavel=bin.resolve(ferramenta+(System.getProperty("os.name").startsWith("Windows")?".exe":""));
        if(!Files.isRegularFile(executavel))throw new IllegalArgumentException("Ferramenta PostgreSQL não encontrada: "+ferramenta+". Informe a pasta bin.");
        var comando=new ArrayList<String>();comando.add(executavel.toAbsolutePath().toString());
        comando.addAll(List.of("-h",endereco().getHost(),"-p",Integer.toString(endereco().getPort()<0?5432:endereco().getPort()),"-U",database.usuarioBackup()));
        comando.addAll(argumentos);
        Path log=Files.createTempFile("dante-postgres-",".log");
        try{
            var builder=new ProcessBuilder(comando).redirectErrorStream(true).redirectOutput(log.toFile());
            builder.environment().put("PGPASSWORD",database.senhaBackup());builder.environment().put("PGCONNECT_TIMEOUT","10");
            Process processo=builder.start();
            try{
                if(!processo.waitFor(5,TimeUnit.MINUTES)){processo.destroyForcibly();throw new IOException("Tempo excedido na ferramenta PostgreSQL; operação não confirmada.");}
            }catch(InterruptedException e){processo.destroyForcibly();Thread.currentThread().interrupt();throw e;}
            if(processo.exitValue()!=0)throw new IOException("Falha em "+ferramenta+". Verifique versão das ferramentas, acesso, espaço e validade da cópia. Nenhum sucesso foi confirmado.");
        }finally{Files.deleteIfExists(log);}
    }
    public Path criar(Path bin,Path destino) throws IOException,InterruptedException {
        if(destino==null||Files.exists(destino))throw new IllegalArgumentException("Escolha um arquivo novo para a cópia.");
        destino=destino.toAbsolutePath();
        Path temporario=Files.createTempFile(destino.getParent(),"dante-backup-",".partial");
        try{
            executar(bin,"pg_dump",List.of("-Fc","--no-owner","--no-acl","-d",banco(),"-f",temporario.toString()));
            // pg_restore --list não usa opções de conexão.
            verificarArquivo(bin,temporario);
            Files.move(temporario,destino);
            return destino;
        }finally{Files.deleteIfExists(temporario);}
    }
    private void verificarArquivo(Path bin,Path arquivo) throws IOException,InterruptedException {
        if(!Files.isRegularFile(arquivo)||Files.size(arquivo)==0)throw new IllegalArgumentException("Arquivo de backup ausente ou vazio.");
        Path executavel=bin.resolve(System.getProperty("os.name").startsWith("Windows")?"pg_restore.exe":"pg_restore");
        if(!Files.isRegularFile(executavel))throw new IllegalArgumentException("pg_restore não encontrado.");
        Process p=new ProcessBuilder(executavel.toAbsolutePath().toString(),"--list",arquivo.toAbsolutePath().toString())
            .redirectOutput(ProcessBuilder.Redirect.DISCARD).redirectError(ProcessBuilder.Redirect.DISCARD).start();
        try{
            if(!p.waitFor(30,TimeUnit.SECONDS)){p.destroyForcibly();throw new IOException("Tempo excedido ao verificar a cópia.");}
        }catch(InterruptedException e){p.destroyForcibly();Thread.currentThread().interrupt();throw e;}
        if(p.exitValue()!=0)throw new IOException("Cópia PostgreSQL inválida ou incompatível.");
    }
    public String restaurar(Path bin,Path arquivo,String novoBanco) throws IOException,InterruptedException,SQLException {
        if(novoBanco==null||!novoBanco.matches("[a-z][a-z0-9_]{0,62}")||List.of("postgres","template0","template1",banco()).contains(novoBanco))
            throw new IllegalArgumentException("Informe nome de base nova, diferente da atual: letras minúsculas, números e sublinhado.");
        verificarArquivo(bin,arquivo);
        try(var c=database.conectar();var p=c.prepareStatement("SELECT 1 FROM pg_database WHERE datname=?")){
            p.setString(1,novoBanco);try(var r=p.executeQuery()){if(r.next())throw new IllegalArgumentException("A base de destino já existe. Nenhuma base foi substituída.");}
        }
        executar(bin,"createdb",List.of("--maintenance-db=postgres","--encoding=UTF8","--template=template0",novoBanco));
        executar(bin,"pg_restore",List.of("--no-owner","--no-acl","--single-transaction","--exit-on-error","-d",novoBanco,arquivo.toAbsolutePath().toString()));
        URI e=endereco();
        String url="jdbc:postgresql://"+e.getHost()+":"+(e.getPort()<0?5432:e.getPort())+"/"+novoBanco;
        new DatabaseCheck(new DatabaseConnection(url,database.usuarioBackup(),database.senhaBackup())).verificar();
        return novoBanco;
    }
}
