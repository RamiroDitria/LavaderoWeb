CREATE TABLE config_reportes (
    lavadero_id BIGINT PRIMARY KEY REFERENCES lavaderos(id),
    mail_destino VARCHAR(200),
    hora_cierre INT NOT NULL DEFAULT 20,
    diario_habilitado BOOLEAN NOT NULL DEFAULT true,
    semanal_habilitado BOOLEAN NOT NULL DEFAULT true
);

CREATE TABLE reportes_enviados (
    id BIGSERIAL PRIMARY KEY,
    lavadero_id BIGINT NOT NULL REFERENCES lavaderos(id),
    tipo VARCHAR(10) NOT NULL,
    fecha_desde DATE NOT NULL,
    fecha_hasta DATE NOT NULL,
    fecha_generado TIMESTAMP NOT NULL,
    enviado BOOLEAN NOT NULL,
    ultimo_error VARCHAR(1000),
    CONSTRAINT uq_reporte_lavadero_tipo_desde UNIQUE (lavadero_id, tipo, fecha_desde)
);
CREATE INDEX idx_reportes_enviados_lavadero ON reportes_enviados(lavadero_id);
