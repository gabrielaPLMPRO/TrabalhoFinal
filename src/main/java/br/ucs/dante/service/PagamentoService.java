
package br.ucs.dante.service;

import br.ucs.dante.model.Pagamento;

/** Validação do formato do cadastro legado; novos recebimentos usam RecebimentoService. */
public class PagamentoService {

    public void validar(Pagamento pagamento) {

        if (pagamento == null) {
            throw new IllegalArgumentException(
                "Pagamento não informado."
            );
        }

        if (pagamento.getCodigoCliente() == null
                || pagamento.getCodigoCliente() <= 0) {
            throw new IllegalArgumentException(
                "Informe um cliente válido."
            );
        }

        if (pagamento.getData() == null) {
            throw new IllegalArgumentException(
                "A data do pagamento é obrigatória."
            );
        }

        if (pagamento.getSequencia() != null
                && pagamento.getSequencia() <= 0) {
            throw new IllegalArgumentException(
                "A sequência deve ser positiva."
            );
        }

        if (pagamento.getValor() == null
                || pagamento.getValor().signum() < 0) {
            throw new IllegalArgumentException(
                "O valor deve ser válido e não negativo."
            );
        }

        new br.ucs.dante.model.Dinheiro().validar(pagamento.getValor());

        if (pagamento.getPagamentoTotal() == null) {
            throw new IllegalArgumentException(
                "Informe se o pagamento é total."
            );
        }
    }
}
