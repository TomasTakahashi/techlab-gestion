-- Cada pedido pertenece al usuario que lo creó. La columna admite NULL solo por los pedidos
-- que ya existían antes de la autenticación: esos quedan sin dueño y solo los ve el ADMIN.
ALTER TABLE pedidos
  ADD COLUMN usuario_id BIGINT NULL,
  ADD CONSTRAINT fk_pedidos_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id);
