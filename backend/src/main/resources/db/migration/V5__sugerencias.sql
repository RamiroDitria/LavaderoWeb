CREATE TABLE sugerencias_orden (
    id BIGSERIAL PRIMARY KEY,
    orden_id BIGINT NOT NULL REFERENCES ordenes_lavado(id),
    tipo VARCHAR(15) NOT NULL,
    motivo VARCHAR(500) NOT NULL,
    usuario VARCHAR(50) NOT NULL,
    fecha TIMESTAMP NOT NULL,
    estado VARCHAR(15) NOT NULL,
    resuelto_por VARCHAR(50),
    fecha_resolucion TIMESTAMP
);
CREATE INDEX idx_sugerencias_estado ON sugerencias_orden(estado);
CREATE INDEX idx_sugerencias_orden ON sugerencias_orden(orden_id);
