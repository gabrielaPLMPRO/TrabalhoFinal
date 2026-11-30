-- Esquema da reconstrução, derivado de src/dao/bd/DaoEsquema.java.
BEGIN;
CREATE TABLE clientes (
    codigo int PRIMARY KEY, cpf varchar(11), nome varchar(50) NOT NULL,
    dataaniversario varchar(8), telefone varchar(15)
);
CREATE TABLE produtos (
    codigo int PRIMARY KEY, descricao varchar(100) NOT NULL,
    preco double precision NOT NULL, unidade varchar(100) NOT NULL
);
CREATE TABLE valores (
    codigo int PRIMARY KEY, valorsauna double precision NOT NULL,
    valoraulasquash double precision NOT NULL, vencimento1 int NOT NULL,
    valorsquashmensal1 double precision NOT NULL, vencimento2 int,
    valorsquashmensal2 double precision, vencimento3 int, valorsquashmensal3 double precision
);
CREATE TABLE consumos (
    codigo_cliente int REFERENCES clientes(codigo), data int NOT NULL,
    sequencia int NOT NULL, codigo_produto int NOT NULL REFERENCES produtos(codigo),
    quantidade int NOT NULL, valor double precision NOT NULL, pago boolean NOT NULL,
    PRIMARY KEY (codigo_cliente, data, sequencia)
);
CREATE TABLE pagamentos (
    codigo_cliente int REFERENCES clientes(codigo), data int NOT NULL,
    sequencia int NOT NULL, valor double precision NOT NULL, pagto_total boolean NOT NULL,
    PRIMARY KEY (codigo_cliente, data, sequencia)
);
CREATE TABLE consumossauna (
    codigo_cliente int REFERENCES clientes(codigo), data int NOT NULL,
    sequencia int NOT NULL, nome varchar(100) NOT NULL,
    PRIMARY KEY (codigo_cliente, data, sequencia),
    FOREIGN KEY (codigo_cliente, data, sequencia) REFERENCES consumos(codigo_cliente, data, sequencia)
);
CREATE TABLE horariossquash (
    dia int NOT NULL, horario varchar(5) NOT NULL, quadra int NOT NULL,
    codigo_cliente int REFERENCES clientes(codigo), jogo boolean NOT NULL,
    PRIMARY KEY (dia, horario, quadra, codigo_cliente)
);
CREATE TABLE mensalidades (
    codigo_cliente int NOT NULL, dia int NOT NULL, horario varchar(5) NOT NULL,
    quadra int NOT NULL, mes int NOT NULL, ano int NOT NULL,
    PRIMARY KEY (codigo_cliente, dia, horario, quadra, mes, ano)
);
CREATE TABLE recebimentos (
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
CREATE TABLE recebimento_efeitos (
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
INSERT INTO clientes(codigo, nome) VALUES (0, 'Cliente Sauna');
INSERT INTO produtos VALUES
    (0, 'Saldo de pagamento', 0, 'un'), (1, 'Sauna', 0, 'un'),
    (-1, 'Mensalidade do Squash', 0, 'un'),
    (-2, 'Primeira Multa por atraso do Squash', 0, 'un'),
    (-3, 'Segunda Multa por atraso do Squash', 0, 'un');
COMMIT;
