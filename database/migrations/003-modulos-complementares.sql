BEGIN;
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
