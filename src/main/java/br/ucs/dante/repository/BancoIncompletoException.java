package br.ucs.dante.repository;

/** Mensagem controlada sobre pré-requisitos, sem detalhes do driver. */
public final class BancoIncompletoException extends IllegalStateException {
    public BancoIncompletoException(String mensagem) { super(mensagem); }
    public BancoIncompletoException(String mensagem, Throwable causa) { super(mensagem, causa); }
}
