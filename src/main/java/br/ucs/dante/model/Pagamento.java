
package br.ucs.dante.model;

import java.math.BigDecimal;

import java.time.LocalDate;

public class Pagamento {

    private Integer codigoCliente;
    private LocalDate data;
    private Integer sequencia;
    private BigDecimal valor;
    private Boolean pagamentoTotal;
    private boolean estornado;
    private boolean rastreado;
    private BigDecimal desconto = BigDecimal.ZERO;
    private String motivoEstorno;
    private java.time.OffsetDateTime estornadoEm;
    private java.time.OffsetDateTime confirmadoEm;
    private Long ordemRecebimento;

    public Pagamento(
            Integer codigoCliente,
            LocalDate data,
            Integer sequencia,
            BigDecimal valor,
            Boolean pagamentoTotal) {

        this.codigoCliente = codigoCliente;
        this.data = data;
        this.sequencia = sequencia;
        this.valor = valor;
        this.pagamentoTotal = pagamentoTotal;
    }

    public Integer getCodigoCliente() {
        return codigoCliente;
    }

    public void setCodigoCliente(Integer codigoCliente) {
        this.codigoCliente = codigoCliente;
    }

    public LocalDate getData() {
        return data;
    }

    public void setData(LocalDate data) {
        this.data = data;
    }

    public Integer getSequencia() {
        return sequencia;
    }

    public void setSequencia(Integer sequencia) {
        this.sequencia = sequencia;
    }

    public BigDecimal getValor() {
        return valor;
    }

    public void setValor(BigDecimal valor) {
        this.valor = valor;
    }

    public Boolean getPagamentoTotal() {
        return pagamentoTotal;
    }

    public void setPagamentoTotal(Boolean pagamentoTotal) {
        this.pagamentoTotal = pagamentoTotal;
    }

    public boolean isEstornado() { return estornado; }
    public void setEstornado(boolean estornado) { this.estornado = estornado; }
    public boolean isRastreado() { return rastreado; }
    public void setRastreado(boolean rastreado) { this.rastreado = rastreado; }
    public BigDecimal getDesconto() { return desconto; }
    public void setDesconto(BigDecimal desconto) { this.desconto = desconto; }
    public String getMotivoEstorno() { return motivoEstorno; }
    public void setMotivoEstorno(String motivoEstorno) { this.motivoEstorno = motivoEstorno; }
    public java.time.OffsetDateTime getEstornadoEm() { return estornadoEm; }
    public void setEstornadoEm(java.time.OffsetDateTime estornadoEm) { this.estornadoEm = estornadoEm; }
    public java.time.OffsetDateTime getConfirmadoEm() { return confirmadoEm; }
    public void setConfirmadoEm(java.time.OffsetDateTime confirmadoEm) { this.confirmadoEm = confirmadoEm; }
    public Long getOrdemRecebimento() { return ordemRecebimento; }
    public void setOrdemRecebimento(Long ordemRecebimento) { this.ordemRecebimento = ordemRecebimento; }
}
