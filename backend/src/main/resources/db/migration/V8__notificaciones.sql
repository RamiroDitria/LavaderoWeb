CREATE TABLE config_whatsapp (
    lavadero_id BIGINT PRIMARY KEY REFERENCES lavaderos(id),
    habilitado BOOLEAN NOT NULL DEFAULT false,
    token VARCHAR(500),
    phone_number_id VARCHAR(50),
    plantilla VARCHAR(100) NOT NULL DEFAULT 'vehiculo_listo',
    idioma VARCHAR(10) NOT NULL DEFAULT 'es_AR'
);

CREATE TABLE notificaciones (
    id BIGSERIAL PRIMARY KEY,
    lavadero_id BIGINT NOT NULL REFERENCES lavaderos(id),
    orden_id BIGINT NOT NULL,
    telefono VARCHAR(20) NOT NULL,
    nombre_cliente VARCHAR(120),
    estado VARCHAR(10) NOT NULL,
    monto NUMERIC(10,2),
    intentos INT NOT NULL DEFAULT 0,
    ultimo_error VARCHAR(500),
    fecha_creacion TIMESTAMP NOT NULL,
    fecha_envio TIMESTAMP
);
CREATE INDEX idx_notificaciones_lavadero ON notificaciones(lavadero_id);
CREATE INDEX idx_notificaciones_orden ON notificaciones(orden_id);
CREATE INDEX idx_notificaciones_estado ON notificaciones(estado);
