-- Identificador público del lavadero para el formulario del QR (/r/<slug>).
ALTER TABLE lavaderos ADD COLUMN slug VARCHAR(60);
ALTER TABLE lavaderos ADD COLUMN qr_habilitado BOOLEAN NOT NULL DEFAULT true;

-- Slug inicial a partir del nombre: minúsculas, sin espacios ni símbolos.
UPDATE lavaderos
SET slug = regexp_replace(lower(trim(nombre)), '[^a-z0-9]+', '-', 'g') || '-' || id;

ALTER TABLE lavaderos ALTER COLUMN slug SET NOT NULL;
ALTER TABLE lavaderos ADD CONSTRAINT uq_lavaderos_slug UNIQUE (slug);

-- Las órdenes que entran por QR se distinguen de las cargadas a mano.
ALTER TABLE ordenes_lavado ADD COLUMN origen VARCHAR(10) NOT NULL DEFAULT 'MANUAL';
