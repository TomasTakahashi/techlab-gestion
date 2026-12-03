CREATE TABLE categorias (
  id BIGINT NOT NULL AUTO_INCREMENT,
  nombre VARCHAR(50) NOT NULL,
  PRIMARY KEY (id),
  CONSTRAINT uk_categorias_nombre UNIQUE (nombre)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO categorias (nombre) VALUES
  ('Almacenamiento'),
  ('Audio'),
  ('Componentes'),
  ('Monitores'),
  ('Periféricos');

-- La columna se agrega aceptando NULL para poder asignar una categoría a los
-- productos que ya existían; después pasa a ser obligatoria.
ALTER TABLE productos ADD COLUMN categoria_id BIGINT NULL;

UPDATE productos
SET categoria_id = (SELECT id FROM categorias WHERE nombre = 'Periféricos')
WHERE categoria_id IS NULL;

ALTER TABLE productos
  MODIFY categoria_id BIGINT NOT NULL,
  ADD CONSTRAINT fk_productos_categoria FOREIGN KEY (categoria_id) REFERENCES categorias (id);
