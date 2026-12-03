-- Esquema da reconstrução, derivado de src/dao/bd/DaoEsquema.java.
BEGIN;
CREATE TABLE clientes (
    codigo int PRIMARY KEY, cpf varchar(11), nome varchar(50) NOT NULL,
    dataaniversario varchar(8), telefone varchar(15)
);
CREATE TABLE produtos (
    codigo int PRIMARY KEY, descricao varchar(100) NOT NULL,
    preco numeric NOT NULL, unidade varchar(100) NOT NULL
);
CREATE TABLE valores (
    codigo int PRIMARY KEY, valorsauna numeric NOT NULL,
    valoraulasquash numeric NOT NULL, vencimento1 int NOT NULL,
    valorsquashmensal1 numeric NOT NULL, vencimento2 int,
    valorsquashmensal2 numeric, vencimento3 int, valorsquashmensal3 numeric
);
CREATE TABLE consumos (
    codigo_cliente int REFERENCES clientes(codigo), data int NOT NULL,
    sequencia int NOT NULL, codigo_produto int NOT NULL REFERENCES produtos(codigo),
    quantidade int NOT NULL, valor numeric NOT NULL, pago boolean NOT NULL,
    PRIMARY KEY (codigo_cliente, data, sequencia)
);
CREATE TABLE pagamentos (
    codigo_cliente int REFERENCES clientes(codigo), data int NOT NULL,
    sequencia int NOT NULL, valor numeric NOT NULL, pagto_total boolean NOT NULL,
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
    valor numeric NOT NULL,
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
ALTER TABLE horariossquash ADD COLUMN IF NOT EXISTS duracao int NOT NULL DEFAULT 60;
CREATE TABLE IF NOT EXISTS sauna_contas (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    data int NOT NULL, nome varchar(100) NOT NULL,
    CHECK (length(trim(nome)) > 0)
);
CREATE UNIQUE INDEX IF NOT EXISTS sauna_nome_data ON sauna_contas(data,lower(trim(nome)));
INSERT INTO sauna_contas(data,nome)
SELECT DISTINCT data,trim(nome) FROM consumossauna s
WHERE NOT EXISTS (SELECT 1 FROM sauna_contas a WHERE a.data=s.data AND lower(trim(a.nome))=lower(trim(s.nome)))
ON CONFLICT DO NOTHING;
ALTER TABLE consumossauna ADD COLUMN IF NOT EXISTS conta_id bigint REFERENCES sauna_contas(id);
UPDATE consumossauna s SET conta_id=a.id FROM sauna_contas a
WHERE s.conta_id IS NULL AND s.data=a.data AND lower(trim(s.nome))=lower(trim(a.nome));
CREATE TABLE IF NOT EXISTS mensalidade_cobrancas (
    codigo_cliente int NOT NULL REFERENCES clientes(codigo),
    dia int NOT NULL, horario varchar(5) NOT NULL, quadra int NOT NULL,
    mes int NOT NULL CHECK(mes BETWEEN 1 AND 12), ano int NOT NULL,
    tipo int NOT NULL CHECK(tipo IN (-1,-2,-3)),
    consumo_data int NOT NULL, consumo_sequencia int NOT NULL,
    jogo boolean NOT NULL, posicao int NOT NULL, participantes int NOT NULL,
    valor1 numeric NOT NULL, valor2 numeric, valor3 numeric,
    vencimento1 int NOT NULL, vencimento2 int,
    PRIMARY KEY(codigo_cliente,dia,horario,quadra,mes,ano,tipo),
    FOREIGN KEY(codigo_cliente,consumo_data,consumo_sequencia)
        REFERENCES consumos(codigo_cliente,data,sequencia)
);
COMMIT;
