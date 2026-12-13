-- =====================================================================
--  Usuario dedicado para la API (recomendado en lugar de usar "root").
--  Ejecutar en MySQL Workbench con una cuenta administradora, DESPUÉS de schema.sql.
--  Cambia la contraseña y, si puedes, restringe '%' a la IP de tu servidor de la API.
-- =====================================================================
CREATE USER IF NOT EXISTS 'mpaz_api'@'%' IDENTIFIED BY 'CAMBIA_ESTA_CONTRASENA_LARGA';
GRANT SELECT, INSERT, UPDATE, DELETE ON mpaz_psicoevalua.* TO 'mpaz_api'@'%';
FLUSH PRIVILEGES;
