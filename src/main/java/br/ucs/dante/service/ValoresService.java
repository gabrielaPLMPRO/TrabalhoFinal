package br.ucs.dante.service;

import br.ucs.dante.model.Valores;
import br.ucs.dante.model.Dinheiro;
import br.ucs.dante.repository.ValoresRepository;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.Objects;

public final class ValoresService {
    private final ValoresRepository repository;
    public ValoresService(ValoresRepository repository) { this.repository=Objects.requireNonNull(repository); }
    public Valores consultar() throws SQLException { return repository.consultar(); }
    public void salvar(Valores v) throws SQLException {
        Objects.requireNonNull(v,"Informe os valores.");
        positivo(v.sauna(),"sauna");positivo(v.aula(),"aula");positivo(v.mensal1(),"quadra");dia(v.vencimento1());
        if ((v.vencimento2()==null)!=(v.mensal2()==null) || (v.vencimento3()==null)!=(v.mensal3()==null))
            throw new IllegalArgumentException("Informe cada vencimento junto ao respectivo valor.");
        if(v.vencimento2()!=null) {
            dia(v.vencimento2());positivo(v.mensal2(),"segunda faixa");
            if(v.vencimento2()<=v.vencimento1() || v.mensal2().compareTo(v.mensal1())<=0)
                throw new IllegalArgumentException("Vencimentos e valores devem ser crescentes.");
        }
        if(v.vencimento3()!=null) {
            dia(v.vencimento3());positivo(v.mensal3(),"terceira faixa");
            if(v.vencimento2()==null || v.vencimento3()<=v.vencimento2() || v.mensal3().compareTo(v.mensal2())<=0)
                throw new IllegalArgumentException("A terceira faixa exige a segunda e valores crescentes.");
        }
        repository.salvar(v);
    }
    private void dia(int d) { if(d<1||d>28)throw new IllegalArgumentException("Vencimento deve estar entre 1 e 28."); }
    private void positivo(BigDecimal v,String nome) {
        if(v==null||v.signum()<=0)throw new IllegalArgumentException("Informe valor positivo de "+nome+".");
        new Dinheiro().validar(v);
        if(v.stripTrailingZeros().scale()>2)throw new IllegalArgumentException("Preços de serviços admitem até dois decimais.");
    }
}
