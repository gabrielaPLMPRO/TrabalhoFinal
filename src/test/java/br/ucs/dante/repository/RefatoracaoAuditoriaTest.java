package br.ucs.dante.repository;

import br.ucs.dante.model.*;
import br.ucs.dante.service.*;
import br.ucs.dante.support.BancoTeste;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Regressões dos três defeitos reproduzidos pelo auditor independente. */
class RefatoracaoAuditoriaTest {
    @Test
    void internosNaoPodemSerExcluidosNemComprometerInicializacao() throws Exception {
        try (var banco = new BancoTeste()) {
            var produtos = new ProdutoRepository(banco.database());
            for (int id : new int[]{-3,-2,-1,0,1}) {
                var antes = produtos.buscarPorCodigo(id);
                assertNotNull(antes);
                assertThrows(IllegalArgumentException.class, () -> produtos.excluir(id));
                assertEquals(antes.getDescricao(), produtos.buscarPorCodigo(id).getDescricao());
            }
            assertEquals("dante_squash_test", new DatabaseCheck(banco.database()).verificar());
        }
    }

    @Test
    void doisNovosClientesComMesmoCodigoNaoSeSobrescrevem() throws Exception {
        try (var banco = new BancoTeste(); var pool = Executors.newFixedThreadPool(2)) {
            var repo = new ClienteRepository(banco.database());
            int id = banco.cliente().getCodigo()+1000;
            banco.acompanharCliente(id);
            var barreira = new CyclicBarrier(2);
            Callable<String> primeiro = () -> criarCliente(repo,id,"Primeiro",barreira);
            Callable<String> segundo = () -> criarCliente(repo,id,"Segundo",barreira);
            var a=pool.submit(primeiro); var b=pool.submit(segundo);
            String r1=a.get(20,TimeUnit.SECONDS),r2=b.get(20,TimeUnit.SECONDS);
            assertNotEquals(r1.equals("CONFLITO"),r2.equals("CONFLITO"));
            String vencedor=r1.equals("CONFLITO")?r2:r1;
            assertEquals(vencedor,repo.buscarPorCodigo(id).getNome());
        }
    }

    private String criarCliente(ClienteRepository repo,int id,String nome,CyclicBarrier barreira) throws Exception {
        assertFalse(repo.existe(id));
        barreira.await(10,TimeUnit.SECONDS);
        try { repo.cadastrar(new Cliente(id,nome,null,null,null)); return nome; }
        catch (IllegalArgumentException erro) { assertTrue(erro.getMessage().contains("já está cadastrado")); return "CONFLITO"; }
    }

    @Test
    void doisNovosProdutosComMesmoCodigoNaoSeSobrescrevem() throws Exception {
        try (var banco = new BancoTeste(); var pool = Executors.newFixedThreadPool(2)) {
            var repo = new ProdutoRepository(banco.database());
            int id=banco.produto().getCodigo()+1000;
            banco.acompanharProduto(id);
            var barreira=new CyclicBarrier(2);
            var a=pool.submit(() -> criarProduto(repo,id,"Primeiro",barreira));
            var b=pool.submit(() -> criarProduto(repo,id,"Segundo",barreira));
            String r1=a.get(20,TimeUnit.SECONDS),r2=b.get(20,TimeUnit.SECONDS);
            assertNotEquals(r1.equals("CONFLITO"),r2.equals("CONFLITO"));
            assertEquals(r1.equals("CONFLITO")?r2:r1,repo.buscarPorCodigo(id).getDescricao());
        }
    }

    private String criarProduto(ProdutoRepository repo,int id,String nome,CyclicBarrier barreira) throws Exception {
        assertFalse(repo.existe(id));
        barreira.await(10,TimeUnit.SECONDS);
        try { repo.cadastrar(new Produto(id,nome,BigDecimal.ONE,"UN")); return nome; }
        catch (IllegalArgumentException erro) { assertTrue(erro.getMessage().contains("já está cadastrado")); return "CONFLITO"; }
    }

    @Test
    void atualizacaoDeRegistroRemovidoNaoCriaOutroCadastro() throws Exception {
        try (var banco=new BancoTeste()) {
            var clientes=new ClienteRepository(banco.database()); var produtos=new ProdutoRepository(banco.database());
            var cliente=banco.cliente(); var produto=banco.produto();
            assertTrue(clientes.excluir(cliente.getCodigo())); assertTrue(produtos.excluir(produto.getCodigo()));
            assertThrows(IllegalArgumentException.class,()->clientes.atualizarCadastro(cliente));
            assertThrows(IllegalArgumentException.class,()->produtos.atualizarCadastro(produto));
            assertNull(clientes.buscarPorCodigo(cliente.getCodigo())); assertNull(produtos.buscarPorCodigo(produto.getCodigo()));
        }
    }

    @Test
    void centavoDeMontanteAltoPermaneceExatoNoRecebimentoEEstorno() throws Exception {
        try(var banco=new BancoTeste()) {
            var data=LocalDate.of(2026,12,2); var cliente=banco.cliente();
            var produto=banco.salvarProduto(new Produto(null,"Preço decimal alto",new BigDecimal("99999999999999.99"),"UN"));
            assertEquals(0,produto.getPreco().compareTo(new ProdutoRepository(banco.database()).buscarPorCodigo(produto.getCodigo()).getPreco()));
            var consumo=new Consumo(cliente.getCodigo(),data,null,produto.getCodigo(),1,new BigDecimal("100000000000000.00"),false);
            new ConsumoService().validar(consumo); new ConsumoRepository(banco.database()).cadastrar(consumo);
            var recebido=new RecebimentoService(new RecebimentoRepository(banco.database())).receberDentroDaDivida(
                cliente.getCodigo(),data,new BigDecimal("99999999999999.99"),BigDecimal.ZERO);
            assertEquals(new BigDecimal("0.01"),recebido.saldoDevedor());
            var salvo=new PagamentoRepository(banco.database()).buscar(cliente.getCodigo(),data,recebido.pagamento().getSequencia());
            assertEquals(0,new BigDecimal("99999999999999.99").compareTo(salvo.getValor()));
            var estorno=new EstornoService(new EstornoRepository(banco.database())).estornar(cliente.getCodigo(),data,
                recebido.pagamento().getSequencia(),"Regressão A-03");
            assertEquals(new BigDecimal("100000000000000.00"),estorno.dividaAtual());
        }
    }
}
