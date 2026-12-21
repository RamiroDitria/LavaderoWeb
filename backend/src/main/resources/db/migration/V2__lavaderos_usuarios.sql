CREATE TABLE lavaderos (
    id BIGSERIAL PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    creado_en TIMESTAMP NOT NULL DEFAULT now()
);

CREATE TABLE usuarios (
    id BIGSERIAL PRIMARY KEY,
    lavadero_id BIGINT NOT NULL REFERENCES lavaderos(id),
    username VARCHAR(50) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    nombre VARCHAR(80) NOT NULL,
    rol VARCHAR(20) NOT NULL,
    activo BOOLEAN NOT NULL DEFAULT true
);
CREATE INDEX idx_usuarios_lavadero ON usuarios(lavadero_id);
