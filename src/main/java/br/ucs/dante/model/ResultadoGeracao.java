package br.ucs.dante.model;

public record ResultadoGeracao(int mensalidades,int primeirasMultas,int segundasMultas) {
    @Override public String toString(){return mensalidades+" mensalidades, "+primeirasMultas+" primeiras multas e "+segundasMultas+" segundas multas geradas.";}
}
