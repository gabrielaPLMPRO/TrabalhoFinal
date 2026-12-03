package br.ucs.dante.service;

import br.ucs.dante.model.*;
import br.ucs.dante.repository.RelatorioRepository;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.LocalDate;

public final class RelatorioService {
    private final RelatorioRepository repository;
    public RelatorioService(RelatorioRepository repository){this.repository=repository;}
    public FichaCliente ficha(int codigo) throws SQLException { return repository.ficha(codigo); }
    public ResumoFinanceiro fluxo(LocalDate inicio,LocalDate fim) throws SQLException { return repository.fluxo(inicio,fim); }
    public String textoFicha(int codigo) throws SQLException {
        var ficha=ficha(codigo);var texto=new StringBuilder("Ficha do cliente: "+ficha.codigo()+" — "+ficha.nome()+"\n\nReservas semanais:\n");
        ficha.reservas().forEach(r->texto.append(r).append('\n'));
        texto.append("\nConsumos (valor unitário × quantidade):\n");
        ficha.consumos().forEach(c->texto.append(c.getData()).append(" | Seq. ").append(c.getSequencia()).append(" | Produto ")
            .append(c.getCodigoProduto()).append(" | ").append(c.getQuantidade()).append(" × R$ ").append(c.getValor().toPlainString())
            .append(c.getPago()?" | Quitado\n":" | Em aberto\n"));
        return texto.append("\nDívida atual: R$ ").append(ficha.divida().setScale(2,RoundingMode.HALF_UP).toPlainString()).toString();
    }
    public String textoFluxo(LocalDate inicio,LocalDate fim) throws SQLException {
        var resumo=fluxo(inicio,fim);var texto=new StringBuilder("Movimentação de "+inicio+" até "+fim+"\n\nCategoria | Consumos quitados | Consumos em aberto\n");
        resumo.categorias().forEach(l->texto.append(l.categoria()).append(" | R$ ").append(l.quitado().toPlainString())
            .append(" | R$ ").append(l.aberto().toPlainString()).append('\n'));
        return texto.append("\nRecebimentos ativos no período: R$ ").append(resumo.recebido().toPlainString())
            .append("\nDescontos concedidos nos recebimentos ativos: R$ ").append(resumo.descontos().toPlainString())
            .append("\n\nConsumo quitado não equivale a dinheiro recebido; descontos e saldos estão separados.\n")
            .append("Dados legados sem trilha de recebimento não são inferidos como entradas de caixa.").toString();
    }
    public String csv(String texto) {
        return "\uFEFFDescrição\r\n"+texto.lines().map(l->{
            String inicio=l.replace("\uFEFF","").stripLeading();
            String segura=inicio.matches("^[=+\\-@].*")?"'"+l:l;
            return "\""+segura.replace("\"","\"\"")+"\"";
        }).collect(java.util.stream.Collectors.joining("\r\n"));
    }
}
