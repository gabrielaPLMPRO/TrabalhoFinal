package br.ucs.dante.bdd;

import br.ucs.dante.model.*;
import br.ucs.dante.repository.*;
import br.ucs.dante.service.*;
import br.ucs.dante.support.BancoTeste;
import io.cucumber.java.Before;
import io.cucumber.java.After;
import io.cucumber.java.pt.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

public class AuditoriaSteps {
    private BancoTeste banco;
    private Cliente primeiro,segundo;
    private IllegalArgumentException rejeicao;
    private ResultadoRecebimento recebimento;
    private final LocalDate data=LocalDate.of(2026,12,2);

    @Before("@auditoria") public void preparar() { banco=new BancoTeste(); }
    @After("@auditoria") public void limpar() throws Exception { if(banco!=null) banco.close(); }

    @Dado("que o produto interno Sauna está disponível e sem consumos")
    public void sauna() throws Exception {
        assertNotNull(new ProdutoRepository(banco.database()).buscarPorCodigo(1));
        try(var c=banco.database().conectar();var r=c.createStatement().executeQuery("SELECT count(*) FROM consumos WHERE codigo_produto=1")) {
            assertTrue(r.next()); assertEquals(0,r.getInt(1));
        }
    }
    @Quando("solicito excluir o produto interno Sauna")
    public void excluirSauna() {
        rejeicao=assertThrows(IllegalArgumentException.class,()->new ProdutoRepository(banco.database()).excluir(1));
    }
    @Então("a exclusão deve ser recusada e o atendimento deve continuar disponível")
    public void pronto() throws Exception {
        assertNotNull(rejeicao); assertNotNull(new ProdutoRepository(banco.database()).buscarPorCodigo(1));
        assertEquals("dante_squash_test",new DatabaseCheck(banco.database()).verificar());
    }
    @Dado("que dois atendentes iniciaram um cadastro de cliente com o mesmo código livre")
    public void codigoLivre() throws Exception {
        int id=banco.cliente().getCodigo()+1000; banco.acompanharCliente(id);
        var repo=new ClienteRepository(banco.database());
        assertFalse(repo.existe(id)); assertFalse(repo.existe(id));
        primeiro=new Cliente(id,"Primeiro atendente",null,null,null);
        segundo=new Cliente(id,"Segundo atendente",null,null,null);
    }
    @Quando("os dois confirmam os novos cadastros")
    public void confirmarCadastros() throws Exception {
        var service=new ClienteService(new ClienteRepository(banco.database()));
        service.cadastrar(primeiro);
        rejeicao=assertThrows(IllegalArgumentException.class,()->service.cadastrar(segundo));
    }
    @Então("o segundo cadastro deve ser recusado sem sobrescrever o primeiro cliente")
    public void preservarPrimeiro() throws Exception {
        assertNotNull(rejeicao);
        assertEquals(primeiro.getNome(),new ClienteRepository(banco.database()).buscarPorCodigo(primeiro.getCodigo()).getNome());
    }
    @Dado("que a dívida decimal do cliente é de 100000000000000,00 reais")
    public void dividaAlta() throws Exception {
        primeiro=banco.cliente();var produto=banco.produto();
        var consumo=new Consumo(primeiro.getCodigo(),data,null,produto.getCodigo(),1,new BigDecimal("100000000000000.00"),false);
        new ConsumoService().validar(consumo);new ConsumoRepository(banco.database()).cadastrar(consumo);
    }
    @Quando("confirmo um recebimento decimal de 99999999999999,99 reais sem desconto")
    public void receberExato() throws Exception {
        recebimento=new RecebimentoService(new RecebimentoRepository(banco.database())).receberDentroDaDivida(
            primeiro.getCodigo(),data,new BigDecimal("99999999999999.99"),BigDecimal.ZERO);
    }
    @Então("o saldo decimal deve ser de 0,01 real e o pagamento deve manter todos os centavos")
    public void conferirCentavo() throws Exception {
        assertEquals(new BigDecimal("0.01"),recebimento.saldoDevedor());
        var salvo=new PagamentoRepository(banco.database()).buscar(primeiro.getCodigo(),data,recebimento.pagamento().getSequencia());
        assertEquals(0,new BigDecimal("99999999999999.99").compareTo(salvo.getValor()));
    }
    @Então("o estorno desse recebimento deve restaurar a dívida decimal original")
    public void estornarExato() throws Exception {
        var estorno=new EstornoService(new EstornoRepository(banco.database())).estornar(primeiro.getCodigo(),data,
            recebimento.pagamento().getSequencia(),"Correção auditada");
        assertEquals(new BigDecimal("100000000000000.00"),estorno.dividaAtual());
    }
}
