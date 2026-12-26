-- Cambia la contraseña del usuario `admin` en las bases que YA existen.
--
-- El hash es BCrypt (cost 10), generado con el mismo BCryptPasswordEncoder que usa el backend
-- para validar el login. No se puede calcular en SQL: Postgres necesitaría la extensión pgcrypto
-- y aun así el formato tiene que coincidir con el de Spring Security.
--
-- OJO en instalaciones nuevas: cuando la base arranca vacía todavía no existe el usuario, porque
-- DevDataSeeder lo crea DESPUÉS de correr las migraciones. En ese caso este UPDATE no afecta
-- ninguna fila y la contraseña inicial sale de la variable de entorno ADMIN_PASSWORD.
UPDATE usuarios
SET password_hash = '$2a$10$KqPojacojrPKj6aFDc9m4.pSWBoCiyml0ZO/wH7w76mYtcR6HZhdW'
WHERE username = 'admin';
