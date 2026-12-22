CREATE TABLE clientes (
    id BIGSERIAL PRIMARY KEY,
    lavadero_id BIGINT NOT NULL REFERENCES lavaderos(id),
    nombre VARCHAR(80) NOT NULL,
    apellido VARCHAR(80),
    telefono VARCHAR(20) NOT NULL,
    email VARCHAR(120)
);
CREATE INDEX idx_clientes_lavadero ON clientes(lavadero_id);

CREATE TABLE vehiculos (
    id BIGSERIAL PRIMARY KEY,
    lavadero_id BIGINT NOT NULL REFERENCES lavaderos(id),
    patente VARCHAR(7) NOT NULL,
    tipo VARCHAR(20) NOT NULL,
    cliente_id BIGINT NOT NULL REFERENCES clientes(id),
    CONSTRAINT uq_vehiculos_lavadero_patente UNIQUE (lavadero_id, patente)
);
CREATE INDEX idx_vehiculos_lavadero ON vehiculos(lavadero_id);

CREATE TABLE ordenes_lavado (
    id BIGSERIAL PRIMARY KEY,
    lavadero_id BIGINT NOT NULL REFERENCES lavaderos(id),
    vehiculo_id BIGINT NOT NULL REFERENCES vehiculos(id),
    estado VARCHAR(20) NOT NULL,
    fecha_ingreso TIMESTAMP NOT NULL,
    fecha_inicio TIMESTAMP,
    fecha_listo TIMESTAMP,
    fecha_cobro TIMESTAMP,
    medio_pago VARCHAR(20),
    operador_registro VARCHAR(50),
    encargado_cobro VARCHAR(50)
);
CREATE INDEX idx_ordenes_lavadero ON ordenes_lavado(lavadero_id);
CREATE INDEX idx_ordenes_lavadero_estado ON ordenes_lavado(lavadero_id, estado);

CREATE TABLE orden_lavado_servicios (
    id BIGSERIAL PRIMARY KEY,
    orden_id BIGINT NOT NULL REFERENCES ordenes_lavado(id),
    servicio_id BIGINT NOT NULL REFERENCES servicios(id),
    precio_aplicado NUMERIC(10,2) NOT NULL
);
CREATE INDEX idx_orden_servicios_orden ON orden_lavado_servicios(orden_id);
