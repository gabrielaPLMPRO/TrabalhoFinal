-- Dinheiro decimal e reconciliação limitada a arredondamento binário comprovável.
-- Divergências de negócio abortam a transação: não se presume reparo de adulteração.
BEGIN;
LOCK TABLE produtos, valores, consumos, pagamentos, recebimentos, recebimento_efeitos IN ACCESS EXCLUSIVE MODE;
DO $$
DECLARE
    legado boolean;
BEGIN
    SELECT EXISTS(SELECT 1 FROM information_schema.columns
        WHERE table_schema=current_schema() AND table_name='pagamentos'
          AND column_name='valor' AND data_type='double precision') INTO legado;

    IF EXISTS(SELECT 1 FROM pagamentos p JOIN recebimentos r USING(codigo_cliente,data,sequencia)
              WHERE CASE WHEN legado THEN p.valor::double precision IS DISTINCT FROM r.valor_recebido::double precision
                         ELSE p.valor::numeric IS DISTINCT FROM r.valor_recebido END) THEN
        RAISE EXCEPTION 'Pagamento diverge da trilha. Reconciliação manual necessária; migração cancelada.';
    END IF;

    CREATE TEMP TABLE ajustes_decimais ON COMMIT DROP AS
        SELECT e.consumo_cliente cliente,e.consumo_data data,e.consumo_sequencia sequencia,
               CASE WHEN e.tipo='DESCONTO' THEN -r.desconto ELSE r.saldo_gerado END valor
        FROM recebimento_efeitos e JOIN recebimentos r
          ON (r.codigo_cliente,r.data,r.sequencia)=(e.pagamento_cliente,e.pagamento_data,e.pagamento_sequencia)
        WHERE e.tipo IN ('DESCONTO','SALDO');
    ALTER TABLE ajustes_decimais ADD PRIMARY KEY(cliente,data,sequencia);

    IF EXISTS(SELECT 1 FROM recebimento_efeitos e JOIN ajustes_decimais a
              ON (e.consumo_cliente,e.consumo_data,e.consumo_sequencia)=(a.cliente,a.data,a.sequencia)
              WHERE CASE WHEN legado THEN e.valor::double precision IS DISTINCT FROM a.valor::double precision
                         ELSE e.valor::numeric IS DISTINCT FROM a.valor END)
       OR EXISTS(SELECT 1 FROM consumos c JOIN ajustes_decimais a
              ON (c.codigo_cliente,c.data,c.sequencia)=(a.cliente,a.data,a.sequencia)
              WHERE CASE WHEN legado THEN c.valor::double precision IS DISTINCT FROM a.valor::double precision
                         ELSE c.valor::numeric IS DISTINCT FROM a.valor END) THEN
        RAISE EXCEPTION 'Ajuste financeiro diverge da trilha. Reconciliação manual necessária; migração cancelada.';
    END IF;

    ALTER TABLE produtos ALTER COLUMN preco TYPE numeric USING preco::numeric;
    ALTER TABLE valores ALTER COLUMN valorsauna TYPE numeric USING valorsauna::numeric,
        ALTER COLUMN valoraulasquash TYPE numeric USING valoraulasquash::numeric,
        ALTER COLUMN valorsquashmensal1 TYPE numeric USING valorsquashmensal1::numeric,
        ALTER COLUMN valorsquashmensal2 TYPE numeric USING valorsquashmensal2::numeric,
        ALTER COLUMN valorsquashmensal3 TYPE numeric USING valorsquashmensal3::numeric;
    ALTER TABLE consumos ALTER COLUMN valor TYPE numeric USING valor::numeric;
    ALTER TABLE pagamentos ALTER COLUMN valor TYPE numeric USING valor::numeric;
    ALTER TABLE recebimento_efeitos ALTER COLUMN valor TYPE numeric USING valor::numeric;

    IF legado THEN
        -- A trilha numeric é a fonte exata do recebimento/desconto/saldo.
        -- Só substitui valores previamente conferidos como a mesma representação float8.
        UPDATE pagamentos p SET valor=r.valor_recebido FROM recebimentos r
            WHERE (p.codigo_cliente,p.data,p.sequencia)=(r.codigo_cliente,r.data,r.sequencia);
        UPDATE recebimento_efeitos e SET valor=a.valor FROM ajustes_decimais a
            WHERE (e.consumo_cliente,e.consumo_data,e.consumo_sequencia)=(a.cliente,a.data,a.sequencia);
        UPDATE consumos c SET valor=a.valor FROM ajustes_decimais a
            WHERE (c.codigo_cliente,c.data,c.sequencia)=(a.cliente,a.data,a.sequencia);
    END IF;

    IF EXISTS(SELECT 1 FROM recebimentos r WHERE
        r.divida_anterior-r.valor_recebido-r.desconto<>r.saldo_gerado
        OR r.divida_anterior<>coalesce((SELECT round(sum(e.valor*e.quantidade),2)
             FROM recebimento_efeitos e WHERE (e.pagamento_cliente,e.pagamento_data,e.pagamento_sequencia)
              =(r.codigo_cliente,r.data,r.sequencia) AND e.tipo='QUITADO'),0)
        OR r.desconto<>coalesce((SELECT sum(-e.valor) FROM recebimento_efeitos e
             WHERE (e.pagamento_cliente,e.pagamento_data,e.pagamento_sequencia)
              =(r.codigo_cliente,r.data,r.sequencia) AND e.tipo='DESCONTO'),0)
        OR r.saldo_gerado<>coalesce((SELECT sum(e.valor) FROM recebimento_efeitos e
             WHERE (e.pagamento_cliente,e.pagamento_data,e.pagamento_sequencia)
              =(r.codigo_cliente,r.data,r.sequencia) AND e.tipo='SALDO'),0)) THEN
        RAISE EXCEPTION 'Totais históricos divergem dos snapshots. Reconciliação manual necessária; migração cancelada.';
    END IF;
END $$;
COMMIT;
