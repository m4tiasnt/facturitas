-- =======================================================================================
-- V4: Roles ENCARGADO y CONTADOR + usuarios de demostración
-- Credenciales de desarrollo (BCrypt de 'facturador123'):
--   encargado / facturador123 (ROL: ENCARGADO)
--   contador  / facturador123 (ROL: CONTADOR)
-- =======================================================================================

SET search_path TO model;

INSERT INTO model.usuarios (usuario, clave, nombre, apellido, email, rol, activo)
SELECT 'encargado', '$2a$10$jM8TuZue/lHY3i7t1DJMfuXpx0TycQ0K76krzHXZL9dTkwY1koWV2',
       'Lucas', 'Fernández', 'encargado@facturitas.local', 'ENCARGADO', TRUE
WHERE NOT EXISTS (SELECT 1 FROM model.usuarios WHERE usuario = 'encargado');

INSERT INTO model.usuarios (usuario, clave, nombre, apellido, email, rol, activo)
SELECT 'contador', '$2a$10$jM8TuZue/lHY3i7t1DJMfuXpx0TycQ0K76krzHXZL9dTkwY1koWV2',
       'Valeria', 'Ríos', 'contador@facturitas.local', 'CONTADOR', TRUE
WHERE NOT EXISTS (SELECT 1 FROM model.usuarios WHERE usuario = 'contador');
