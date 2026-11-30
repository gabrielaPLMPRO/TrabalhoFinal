-- Exclusivo de testes. O esquema compartilhado é executado somente após a guarda.
DO $$ BEGIN
    IF current_database() <> 'dante_squash_test' THEN
        RAISE EXCEPTION 'Use somente dante_squash_test';
    END IF;
END $$;
\ir schema.sql
