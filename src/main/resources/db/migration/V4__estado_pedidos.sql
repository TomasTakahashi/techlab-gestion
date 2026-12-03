-- Los pedidos existentes quedan confirmados.
ALTER TABLE pedidos
  ADD COLUMN estado VARCHAR(20) NOT NULL DEFAULT 'CONFIRMADO',
  ADD CONSTRAINT ck_pedidos_estado CHECK (estado IN ('CONFIRMADO', 'CANCELADO'));
