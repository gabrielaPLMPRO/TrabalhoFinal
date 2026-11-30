-- Evolução não destrutiva: rastreabilidade necessária ao estorno autorizado.
BEGIN;
CREATE TABLE IF NOT EXISTS recebimentos (
    codigo_cliente int NOT NULL,
    data int NOT NULL,
    sequencia int NOT NULL,
    ordem bigint GENERATED ALWAYS AS IDENTITY UNIQUE,
    divida_anterior numeric NOT NULL,
    valor_recebido numeric NOT NULL,
    desconto numeric NOT NULL,
    saldo_gerado numeric NOT NULL,
    confirmado_em timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    estornado_em timestamptz,
    motivo_estorno varchar(500),
    PRIMARY KEY (codigo_cliente, data, sequencia),
    FOREIGN KEY (codigo_cliente, data, sequencia)
        REFERENCES pagamentos(codigo_cliente, data, sequencia),
    CHECK ((estornado_em IS NULL AND motivo_estorno IS NULL)
        OR (estornado_em IS NOT NULL AND length(trim(motivo_estorno)) > 0))
);
CREATE TABLE IF NOT EXISTS recebimento_efeitos (
    pagamento_cliente int NOT NULL,
    pagamento_data int NOT NULL,
    pagamento_sequencia int NOT NULL,
    consumo_cliente int NOT NULL,
    consumo_data int NOT NULL,
    consumo_sequencia int NOT NULL,
    tipo varchar(10) NOT NULL CHECK (tipo IN ('QUITADO', 'DESCONTO', 'SALDO')),
    codigo_produto int NOT NULL,
    quantidade int NOT NULL,
    valor double precision NOT NULL,
    pago_antes boolean,
    pago_depois boolean NOT NULL,
    PRIMARY KEY (pagamento_cliente, pagamento_data, pagamento_sequencia,
                 consumo_cliente, consumo_data, consumo_sequencia),
    FOREIGN KEY (pagamento_cliente, pagamento_data, pagamento_sequencia)
        REFERENCES recebimentos(codigo_cliente, data, sequencia)
);
COMMIT;
