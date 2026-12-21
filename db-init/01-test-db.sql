-- Se ejecuta solo la primera vez que se crea el contenedor (carpeta de datos vacía).
-- Crea una base separada para los tests, así no pisan los datos de desarrollo.
CREATE DATABASE lavadero_test OWNER lavadero;
