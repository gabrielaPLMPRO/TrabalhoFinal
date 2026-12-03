package br.ucs.dante.service;

import br.ucs.dante.model.ContaSauna;
import br.ucs.dante.model.Consumo;
import br.ucs.dante.model.Dinheiro;
import br.ucs.dante.repository.SaunaRepository;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

public final class SaunaService {
    private final SaunaRepository repository;
    private final Clock clock;
    public SaunaService(SaunaRepository repository,Clock clock){this.repository=repository;this.clock=clock;}
    public List<ContaSauna> listar(LocalDate data) throws SQLException { if(data==null)throw new IllegalArgumentException("Informe a data de atendimento.");return repository.listar(data); }
    public List<Consumo> consumos(long conta) throws SQLException { return repository.consumos(conta); }
    public ContaSauna abrir(LocalDate data,String nome) throws SQLException {
        hoje(data);
        if(nome==null||nome.isBlank()||nome.trim().length()>100)throw new IllegalArgumentException("Informe nome com até 100 caracteres.");
        return repository.abrir(data,nome.trim());
    }
    public void adicionar(ContaSauna conta,int produto,int quantidade,BigDecimal valor) throws SQLException {
        selecionada(conta);hoje(repository.buscar(conta.id()).data());
        if(produto<=1||quantidade<=0)throw new IllegalArgumentException("Selecione produto comum e quantidade positiva.");
        new Dinheiro().validar(valor);
        if(valor.signum()<0)throw new IllegalArgumentException("Valor não pode ser negativo.");
        repository.adicionar(conta.id(),produto,quantidade,valor);
    }
    public void excluir(ContaSauna conta) throws SQLException { selecionada(conta);hoje(repository.buscar(conta.id()).data());repository.excluir(conta.id()); }
    public void excluirConsumo(ContaSauna conta,int sequencia) throws SQLException { selecionada(conta);hoje(repository.buscar(conta.id()).data());repository.excluirConsumo(conta.id(),sequencia); }
    public void receber(ContaSauna conta,BigDecimal recebido,BigDecimal desconto) throws SQLException {
        selecionada(conta);new Dinheiro().validar(recebido);new Dinheiro().validar(desconto);
        if(recebido.signum()<=0||desconto.signum()<0||recebido.scale()>2||desconto.scale()>2)
            throw new IllegalArgumentException("Recebimento positivo e desconto não negativo, com até dois decimais.");
        repository.receber(conta.id(),LocalDate.now(clock),recebido,desconto);
    }
    private void selecionada(ContaSauna c){if(c==null)throw new IllegalArgumentException("Selecione uma conta.");}
    private void hoje(LocalDate d){if(d==null||!d.equals(LocalDate.now(clock)))throw new IllegalArgumentException("Alterações apenas no atendimento da data atual.");}
}
