-- ==========================================================
-- Completa bancos antigos que nao tinham estas colunas/restricoes.
-- (O V2 ja pode ter sido aplicado, por isso a correcao vem em uma migration nova.)
-- Idempotente: em banco criado pelo V1 nao altera nada.
-- ==========================================================

-- 1. Perfil do usuario. Quem ja existia vira CLIENTE; promova um admin com:
--    UPDATE usuario SET role = 'ADMIN' WHERE email = '...';
ALTER TABLE usuario ADD COLUMN IF NOT EXISTS role VARCHAR(20) NOT NULL DEFAULT 'CLIENTE';

-- 2. uuid obrigatorio e unico (o id sequencial nao sai da API)
UPDATE usuario SET uuid = gen_random_uuid() WHERE uuid IS NULL;
ALTER TABLE usuario ALTER COLUMN uuid SET NOT NULL;
CREATE UNIQUE INDEX IF NOT EXISTS ux_usuario_uuid ON usuario (uuid);

-- 3. Hash BCrypt tem 60 caracteres; a senha aceita ate 72 (limite do BCrypt)
ALTER TABLE usuario ALTER COLUMN senha TYPE VARCHAR(72);

-- 4. Servico: campos que a entidade trata como obrigatorios
UPDATE servico SET ativo = TRUE WHERE ativo IS NULL;
UPDATE servico SET duracao = 30 WHERE duracao IS NULL;
UPDATE servico SET valor = 0 WHERE valor IS NULL;
ALTER TABLE servico ALTER COLUMN ativo SET NOT NULL;
ALTER TABLE servico ALTER COLUMN duracao SET NOT NULL;
ALTER TABLE servico ALTER COLUMN valor SET NOT NULL;
