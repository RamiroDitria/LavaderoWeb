CREATE TABLE servicios (
    id BIGSERIAL PRIMARY KEY,
    lavadero_id BIGINT NOT NULL REFERENCES lavaderos(id),
    nombre VARCHAR(40) NOT NULL,
    activo BOOLEAN NOT NULL DEFAULT true,
    CONSTRAINT uq_servicios_lavadero_nombre UNIQUE (lavadero_id, nombre)
);
CREATE INDEX idx_servicios_lavadero ON servicios(lavadero_id);

CREATE TABLE servicio_precios (
    servicio_id BIGINT NOT NULL REFERENCES servicios(id),
    tipo_vehiculo VARCHAR(20) NOT NULL,
    precio NUMERIC(10,2) NOT NULL,
    PRIMARY KEY (servicio_id, tipo_vehiculo)
);
