-- ==========================================================
-- Evolucao do schema. Escrita para rodar tanto em banco novo (apos o V1)
-- quanto em banco criado antes pelo Hibernate (baseline no V1).
-- ==========================================================

-- 1. Identificador publico do agendamento (o id sequencial deixa de sair da API)
ALTER TABLE agendamento ADD COLUMN IF NOT EXISTS uuid UUID;
UPDATE agendamento SET uuid = gen_random_uuid() WHERE uuid IS NULL;
ALTER TABLE agendamento ALTER COLUMN uuid SET NOT NULL;
CREATE UNIQUE INDEX IF NOT EXISTS ux_agendamento_uuid ON agendamento (uuid);

-- 2. Status passa a ser enum persistido em maiusculas (antes: 'Confirmado', 'confirmado', ...)
UPDATE agendamento SET status = 'CONFIRMADO' WHERE status IS NULL;
UPDATE agendamento SET status = UPPER(status);
ALTER TABLE agendamento ALTER COLUMN status SET NOT NULL;
ALTER TABLE agendamento ALTER COLUMN status SET DEFAULT 'CONFIRMADO';

-- 3. Dinheiro em NUMERIC, nao em ponto flutuante
ALTER TABLE servico ALTER COLUMN valor TYPE NUMERIC(10, 2);

-- 4. Impede, no banco, dois agendamentos ativos no mesmo horario para o mesmo profissional.
--    Protege contra a corrida "checa e insere" feita pela aplicacao.
CREATE UNIQUE INDEX IF NOT EXISTS ux_agendamento_profissional_horario_ativo
    ON agendamento (id_pro, horario)
    WHERE status <> 'CANCELADO';
