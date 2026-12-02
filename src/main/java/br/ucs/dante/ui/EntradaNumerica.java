package br.ucs.dante.ui;

/** Conversão compartilhada com o formulário, aceitando ponto ou vírgula. */
public final class EntradaNumerica {
    public java.math.BigDecimal monetario(String texto) {
        if (texto == null || texto.isBlank()) { throw new IllegalArgumentException("Informe um valor monetário."); }
        if (texto.length() > 64) { throw new IllegalArgumentException("Valor monetário muito longo."); }
        try {
            var valor = new java.math.BigDecimal(texto.trim().replace(',', '.'));
            new br.ucs.dante.model.Dinheiro().validar(valor);
            return valor;
        }
        catch (NumberFormatException erro) { throw new IllegalArgumentException("Informe um valor monetário válido. Exemplo: 12,50."); }
    }

    public int codigo(String texto) {
        try {
            int codigo = Integer.parseInt(texto == null ? "" : texto.trim());
            if (codigo <= 0) { throw new NumberFormatException(); }
            return codigo;
        } catch (NumberFormatException erro) {
            throw new IllegalArgumentException("O código deve ser um número inteiro positivo.");
        }
    }

    public java.math.BigDecimal ler(String texto) {
        if (texto == null || texto.isBlank()) { throw new IllegalArgumentException("Informe um valor numérico."); }
        try { return monetario(texto); }
        catch (NumberFormatException erro) { throw new IllegalArgumentException("Informe um valor numérico válido."); }
    }
}
