CREATE TABLE pedidos (
  id BIGINT NOT NULL AUTO_INCREMENT,
  fecha DATETIME NOT NULL,
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- precio_unitario guarda el precio del producto al momento de la compra: si después
-- el precio cambia, el pedido conserva su total original.
CREATE TABLE lineas_pedido (
  id BIGINT NOT NULL AUTO_INCREMENT,
  pedido_id BIGINT NOT NULL,
  producto_id BIGINT NOT NULL,
  cantidad INT NOT NULL,
  precio_unitario DECIMAL(12,2) NOT NULL,
  PRIMARY KEY (id),
  CONSTRAINT fk_lineas_pedido_pedido FOREIGN KEY (pedido_id) REFERENCES pedidos (id),
  CONSTRAINT fk_lineas_pedido_producto FOREIGN KEY (producto_id) REFERENCES productos (id),
  CONSTRAINT uk_lineas_pedido_producto UNIQUE (pedido_id, producto_id),
  CONSTRAINT ck_lineas_pedido_cantidad_positiva CHECK (cantidad > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Control de concurrencia optimista: Hibernate incrementa la versión en cada UPDATE
-- y rechaza la operación si otro proceso modificó el producto en el medio
-- (por ejemplo, dos pedidos simultáneos que descuentan stock del mismo producto).
ALTER TABLE productos ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
