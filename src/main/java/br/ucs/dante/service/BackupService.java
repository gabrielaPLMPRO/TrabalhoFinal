package br.ucs.dante.service;

import br.ucs.dante.repository.BackupRepository;
import java.io.IOException;
import java.nio.file.Path;
import java.sql.SQLException;

public final class BackupService {
    private final BackupRepository repository;
    public BackupService(BackupRepository repository){this.repository=repository;}
    public Path criar(Path bin,Path destino) throws IOException,InterruptedException {return repository.criar(bin,destino);}
    public String restaurar(Path bin,Path arquivo,String nome) throws IOException,InterruptedException,SQLException {return repository.restaurar(bin,arquivo,nome);}
}
