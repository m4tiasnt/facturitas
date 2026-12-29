-- =======================================================================================
-- V2: Datos iniciales (seed) consolidados para Facturitas v2.0
-- Credenciales demo (BCrypt):
--   admin       / admin123       (ROL: ADMIN)
--   encargado   / facturador123  (ROL: ENCARGADO)
--   facturador  / facturador123  (ROL: FACTURADOR)
--   contador    / facturador123  (ROL: CONTADOR)
-- Cuentas adicionales de ejemplo (BCrypt de 'facturador123'):
--   clopez, amartinez (FACTURADOR, activos) y lgomez (FACTURADOR, inactivo)
-- =======================================================================================

SET search_path TO model;

-- 1. USUARIOS
INSERT INTO model.usuarios (id, usuario, clave, nombre, apellido, email, rol, activo) VALUES
(1, 'admin',      '$2a$10$/gdQmYbI8tebzeVUFwMOguVCaSusq8Ts52NYl5JgZuypCnRmzL8PW', 'Administrador', 'Sistema',   'admin@facturitas.local',      'ADMIN',      TRUE),
(2, 'facturador', '$2a$10$jM8TuZue/lHY3i7t1DJMfuXpx0TycQ0K76krzHXZL9dTkwY1koWV2', 'María',         'García',    'facturador@facturitas.local', 'FACTURADOR', TRUE),
(3, 'clopez',     '$2a$10$jM8TuZue/lHY3i7t1DJMfuXpx0TycQ0K76krzHXZL9dTkwY1koWV2', 'Carlos',        'López',     'clopez@facturitas.local',     'FACTURADOR', TRUE),
(4, 'amartinez',  '$2a$10$jM8TuZue/lHY3i7t1DJMfuXpx0TycQ0K76krzHXZL9dTkwY1koWV2', 'Ana',           'Martínez',  'amartinez@facturitas.local',  'FACTURADOR', TRUE),
(5, 'lgomez',     '$2a$10$jM8TuZue/lHY3i7t1DJMfuXpx0TycQ0K76krzHXZL9dTkwY1koWV2', 'Laura',         'Gómez',     'lgomez@facturitas.local',     'FACTURADOR', FALSE),
(6, 'encargado',  '$2a$10$jM8TuZue/lHY3i7t1DJMfuXpx0TycQ0K76krzHXZL9dTkwY1koWV2', 'Lucas',         'Fernández', 'encargado@facturitas.local',  'ENCARGADO',  TRUE),
(7, 'contador',   '$2a$10$jM8TuZue/lHY3i7t1DJMfuXpx0TycQ0K76krzHXZL9dTkwY1koWV2', 'Valeria',       'Ríos',      'contador@facturitas.local',   'CONTADOR',   TRUE);

-- 2. CONDICIONES IVA (códigos oficiales ARCA / RG 5616)
INSERT INTO model.condiciones_iva (id, fecha_alta, fecha_modificacion, codigo_afip, denominacion, usuario_carga_id, usuario_modificacion_id) VALUES
(1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 1, 'Responsable Inscripto', 1, 1),
(2, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 6, 'Monotributista',        1, 1),
(3, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 5, 'Consumidor Final',      1, 1),
(4, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 4, 'Exento',                1, 1);

-- 3. CONTACTOS (emails ficticios en dominio reservado @ejemplo.ar)
INSERT INTO model.contactos (id, celular, email, telefono) VALUES
(1,  '2615123456', 'empresademos.a@ejemplo.ar',        '4261000'),
(2,  '2615231123', 'juangomez@ejemplo.ar',             '4261137'),
(3,  '2615338790', 'democentersrl@ejemplo.ar',         '4261274'),
(4,  '2615446457', 'ferreteriaeltornillo@ejemplo.ar',  '4261411'),
(5,  '2615555555', 'tecnologicamendoza@ejemplo.ar',    '4261555'),
(6,  '2615666666', 'libreriaestudiantil@ejemplo.ar',   '4261666'),
(7,  '2615777777', 'supermercado@ejemplo.ar',          '4261777'),
(8,  '2615888888', 'ropa_deportiva@ejemplo.ar',        '4261888'),
(9,  '2615999999', 'estudio_contable@ejemplo.ar',      '4261999'),
(10, '2615000000', 'perez_juan_hijo@ejemplo.ar',       '4262000'),
(11, '2615111222', 'electrohogar@ejemplo.ar',          '4262111');

-- 4. DOMICILIOS
INSERT INTO model.domicilios (id, nombre_calle, numero_calle) VALUES
(1,  'Av. San Martín',      '456'),
(2,  'Belgrano',            '789'),
(3,  'Sarmiento',           '1234'),
(4,  'Las Heras',           '880'),
(5,  'Aristóbulo del Valle','150'),
(6,  'San Juan',            '1020'),
(7,  'Paso de los Andes',   '500'),
(8,  'San Martín',          '2000'),
(9,  'Pedro Molina',        '150'),
(10, 'Perú',                '400'),
(11, 'Colón',               '750');

-- 5. CLIENTES (todos con CUIT Módulo 11 válido)
INSERT INTO model.clientes (id, fecha_alta, fecha_modificacion, cuit_cuil, denominacion, usuario_carga_id, usuario_modificacion_id, contacto_id, domicilio_id, condicion_iva_id) VALUES
(1,  CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, '30-12345678-1', 'Empresa Demo S.A.',              1, 1, 1,  1,  1),
(2,  CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, '20-12345678-6', 'Juan Gómez',                     1, 1, 2,  2,  2),
(3,  CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, '30-71234567-1', 'Demo Center S.R.L.',             1, 1, 3,  3,  1),
(4,  CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, '30-70123456-8', 'Ferretería El Tornillo S.R.L.',  1, 1, 4,  4,  1),
(5,  CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, '30-68765431-1', 'Tecnológica Mendoza S.A.',       2, 2, 5,  5,  1),
(6,  CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, '30-65432109-0', 'Librería Estudiantil S.R.L.',    2, 2, 6,  6,  4),
(7,  CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, '30-55555555-1', 'Supermercado Todo S.A.',         1, 1, 7,  7,  1),
(8,  CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, '30-64444444-5', 'Ropa Deportiva S.A.',            2, 2, 8,  8,  1),
(9,  CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, '27-33333333-9', 'Carolina Díaz',                  3, 3, 9,  9,  2),
(10, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, '20-22222222-3', 'Juan Pérez Jr',                  4, 4, 10, 10, 3),
(11, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, '30-71111111-1', 'Electrohogar S.A.',              3, 3, 11, 11, 1);

-- 6. TIPOS MONEDA
INSERT INTO model.tipos_moneda (id, fecha_alta, fecha_modificacion, codigo_afip, denominacion, simbolo, usuario_carga_id, usuario_modificacion_id) VALUES
(1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 1, 'Peso Argentino', '$', 1, 1);

-- 7. PUNTOS DE VENTA
INSERT INTO model.puntos_venta (id, fecha_alta, fecha_modificacion, descripcion, domicilio_comercial, numero, tipo_emision, usuario_carga_id, usuario_modificacion_id) VALUES
(1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'Casa Central',   'Av. San Martín 1140, Mendoza', 1, 'Electronica', 1, 1),
(2, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'Sucursal Norte', 'Av. San Martín 456',           2, 'Electronica', 1, 1),
(3, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'Sucursal Sur',   'Belgrano 789',                 3, 'Electronica', 1, 1),
(4, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'Depósito',       'Ruta 40 Km 12',                5, 'Electronica', 1, 1),
(5, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'Sucursal Este',  'San Juan 1020',                6, 'Electronica', 2, 2),
(6, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'Sucursal Oeste', 'Paso de los Andes 500',        7, 'Electronica', 3, 3),
(7, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'Punto Online',   'Internet',                     8, 'Electronica', 4, 4);

-- 8. RUBROS
INSERT INTO model.rubros (id, fecha_alta, fecha_modificacion, codigo, denominacion, usuario_carga_id, usuario_modificacion_id) VALUES
(1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 1, 'Electrónica',        1, 1),
(2, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 2, 'Muebles',            1, 1),
(3, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 3, 'Librería e Insumos', 2, 2),
(4, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 4, 'Ferretería',         2, 2),
(5, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 5, 'Indumentaria',       1, 1),
(6, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 6, 'Alimentos',          3, 3),
(7, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 7, 'Computación',        4, 4);

-- 9. MARCAS
INSERT INTO model.marcas (id, fecha_alta, fecha_modificacion, codigo, denominacion, usuario_carga_id, usuario_modificacion_id) VALUES
(1,  CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 1,  'Genérica',  1, 1),
(2,  CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 2,  'Samsung',   1, 1),
(3,  CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 3,  'LG',        1, 1),
(4,  CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 4,  'Sony',      1, 1),
(5,  CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 5,  'Logitech',  2, 2),
(6,  CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 6,  'Bic',       2, 2),
(7,  CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 7,  'Nike',      1, 1),
(8,  CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 8,  'Adidas',    1, 1),
(9,  CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 9,  'Arcor',     3, 3),
(10, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 10, 'HP',        4, 4),
(11, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 11, 'Lenovo',    4, 4);

-- 10. ARTÍCULOS Y SERVICIOS (con stock realista inicial y servicio para abonos)
INSERT INTO model.articulos (
    id, fecha_alta, fecha_modificacion, codigo, denominacion,
    usuario_carga_id, usuario_modificacion_id, marca_id, rubro_id,
    tipo, controla_stock, stock_actual, stock_minimo, unidad_medida, costo, alicuota_iva
) VALUES
(1,  CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'ART001', 'Mouse Inalámbrico',             1, 1, 1,    1, 'PRODUCTO', TRUE,  16.000, 5.000, 'u.',  NULL, 21.00),
(2,  CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'ART002', 'TV Samsung 55',                 1, 1, 2,    1, 'PRODUCTO', TRUE,  17.000, 5.000, 'u.',  NULL, 21.00),
(3,  CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'ART003', 'Celular Samsung A54',           1, 1, 2,    1, 'PRODUCTO', TRUE,  18.000, 5.000, 'u.',  NULL, 21.00),
(4,  CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'ART004', 'Heladera LG',                   1, 1, 3,    1, 'PRODUCTO', TRUE,  19.000, 5.000, 'u.',  NULL, 21.00),
(5,  CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'ART005', 'Monitor LG 27',                 1, 1, 3,    1, 'PRODUCTO', TRUE,   3.000, 5.000, 'u.',  NULL, 21.00),
(6,  CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'ART006', 'Silla de Madera',               1, 1, 1,    2, 'PRODUCTO', TRUE,  21.000, 5.000, 'u.',  NULL, 21.00),
(7,  CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'ART007', 'Parlante Sony',                 1, 1, 4,    1, 'PRODUCTO', TRUE,   0.000, 5.000, 'u.',  NULL, 21.00),
(8,  CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'ART008', 'Mesa de Luz',                   1, 1, NULL, 2, 'PRODUCTO', TRUE,  23.000, 5.000, 'u.',  NULL, 21.00),
(9,  CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'ART009', 'Teclado Mecánico',              1, 1, 1,    1, 'PRODUCTO', TRUE,  24.000, 5.000, 'u.',  NULL, 21.00),
(10, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'ART010', 'Teclado Inalámbrico',           2, 2, 5,    1, 'PRODUCTO', TRUE,   3.000, 5.000, 'u.',  NULL, 21.00),
(11, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'ART011', 'Auriculares Bluetooth',         2, 2, 4,    1, 'PRODUCTO', TRUE,  26.000, 5.000, 'u.',  NULL, 21.00),
(12, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'ART012', 'Caja de Lapiceras',             2, 2, 6,    3, 'PRODUCTO', TRUE,  15.000, 5.000, 'u.',  NULL, 21.00),
(13, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'ART013', 'Martillo',                      2, 2, 1,    4, 'PRODUCTO', TRUE,  16.000, 5.000, 'u.',  NULL, 21.00),
(14, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'ART014', 'Notebook HP 15',                4, 4, 10,   7, 'PRODUCTO', TRUE,   0.000, 5.000, 'u.',  NULL, 21.00),
(15, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'ART015', 'Notebook Lenovo ThinkPad',      4, 4, 11,   7, 'PRODUCTO', TRUE,   3.000, 5.000, 'u.',  NULL, 21.00),
(16, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'ART016', 'Zapatillas Running',            1, 1, 7,    5, 'PRODUCTO', TRUE,  19.000, 5.000, 'u.',  NULL, 21.00),
(17, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'ART017', 'Remera Deportiva',              1, 1, 8,    5, 'PRODUCTO', TRUE,  20.000, 5.000, 'u.',  NULL, 21.00),
(18, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'ART018', 'Caja de Alfajores',             3, 3, 9,    6, 'PRODUCTO', TRUE,  21.000, 5.000, 'u.',  NULL, 21.00),
(19, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'ART019', 'Caramelos 1kg',                 3, 3, 9,    6, 'PRODUCTO', TRUE,  22.000, 5.000, 'u.',  NULL, 21.00),
(20, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'ART020', 'Impresora HP Laser',            4, 4, 10,   7, 'PRODUCTO', TRUE,   3.000, 5.000, 'u.',  NULL, 21.00),
(21, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'ART021', 'Monitor Samsung 24',            1, 1, 2,    7, 'PRODUCTO', TRUE,   0.000, 5.000, 'u.',  NULL, 21.00),
(22, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'ART022', 'Mouse Logitech G203',           2, 2, 5,    7, 'PRODUCTO', TRUE,  25.000, 5.000, 'u.',  NULL, 21.00),
(23, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'SRV001', 'Soporte y mantenimiento mensual', 1, 1, 1,  7, 'SERVICIO', FALSE,  0.000, 0.000, 'mes', NULL,  0.00);

-- 11. LISTAS DE PRECIOS
INSERT INTO model.listas_precio (id, fecha_alta, fecha_modificacion, codigo, denominacion, usuario_carga_id, usuario_modificacion_id) VALUES
(1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'LP001', 'Lista General',   1, 1),
(2, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'LP002', 'Lista Mayorista', 2, 2),
(3, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'LP003', 'Lista Empleados', 1, 1);

-- 12. CONFIGURACIÓN DEL EMISOR (singleton)
INSERT INTO model.configuracion_emisor (
    nombre_fantasia, razon_social, cuit, condicion_iva,
    ingresos_brutos, inicio_actividades, domicilio_fiscal,
    categoria_monotributo, tope_anual_monotributo,
    alias_cbu, titular_cuenta,
    punto_venta_default_id, lista_precio_default_id
) VALUES (
    'Facturitas',
    'Martín Alejandro Gómez',
    '20-30456781-4',
    'MONOTRIBUTO',
    'Exento',
    '01/01/2024',
    'Av. San Martín 1140, Mendoza',
    'E',
    26977793.00,
    'facturitas.demo.mp',
    'Martín Alejandro Gómez',
    1,
    1
);

-- 13. PRECIOS POR ARTÍCULO EN LISTA DE PRECIOS
INSERT INTO model.lista_precio_articulo (id, fecha_alta, fecha_modificacion, precio_venta, usuario_carga_id, usuario_modificacion_id, articulo_id, lista_precio_id) VALUES
(1,  CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,   1500.00, 1, 1, 1,  1),
(2,  CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,  75000.00, 1, 1, 2,  1),
(3,  CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,  30000.00, 1, 1, 3,  1),
(4,  CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,  25000.00, 1, 1, 4,  1),
(5,  CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,  30000.00, 1, 1, 5,  1),
(6,  CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,   2500.00, 1, 1, 6,  1),
(7,  CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,   2000.00, 1, 1, 9,  1),
(8,  CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,   4500.00, 2, 2, 10, 1),
(9,  CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,   8500.00, 2, 2, 11, 1),
(10, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,   1200.00, 2, 2, 12, 1),
(11, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,   3500.00, 2, 2, 13, 1),
(12, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,  65000.00, 2, 2, 2,  2),
(13, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 150000.00, 4, 4, 14, 1),
(14, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 180000.00, 4, 4, 15, 1),
(15, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,  35000.00, 1, 1, 16, 1),
(16, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,  12000.00, 1, 1, 17, 1),
(17, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,   6000.00, 3, 3, 18, 1),
(18, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,   4500.00, 3, 3, 19, 1),
(19, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,  45000.00, 4, 4, 20, 1),
(20, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 120000.00, 1, 1, 14, 3),
(21, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,  28000.00, 1, 1, 16, 3),
(22, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,   4500.00, 1, 1, 18, 3),
(23, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 120000.00, 1, 1, 21, 1),
(24, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 102000.00, 1, 1, 21, 2),
(25, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,  96000.00, 1, 1, 21, 3),
(26, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,  25000.00, 2, 2, 22, 1),
(27, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,  21000.00, 2, 2, 22, 2),
(28, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,  20000.00, 2, 2, 22, 3),
(29, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,   1275.00, 1, 1, 1,  2),
(30, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,   1200.00, 1, 1, 1,  3),
(31, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,  60000.00, 1, 1, 2,  3),
(32, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,  25500.00, 1, 1, 3,  2),
(33, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,  24000.00, 1, 1, 3,  3),
(34, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,  21250.00, 1, 1, 4,  2),
(35, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,  20000.00, 1, 1, 4,  3),
(36, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,  25500.00, 1, 1, 5,  2),
(37, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,  24000.00, 1, 1, 5,  3),
(38, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,   2125.00, 1, 1, 6,  2),
(39, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,   2000.00, 1, 1, 6,  3),
(40, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,  18000.00, 1, 1, 7,  1),
(41, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,  15300.00, 1, 1, 7,  2),
(42, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,  14400.00, 1, 1, 7,  3),
(43, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,  22000.00, 1, 1, 8,  1),
(44, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,  18700.00, 1, 1, 8,  2),
(45, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,  17600.00, 1, 1, 8,  3),
(46, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,   1700.00, 1, 1, 9,  2),
(47, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,   1600.00, 1, 1, 9,  3),
(48, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,   3825.00, 2, 2, 10, 2),
(49, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,   3600.00, 2, 2, 10, 3),
(50, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,   7225.00, 2, 2, 11, 2),
(51, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,   6800.00, 2, 2, 11, 3),
(52, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,   1020.00, 2, 2, 12, 2),
(53, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,    960.00, 2, 2, 12, 3),
(54, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,   2975.00, 2, 2, 13, 2),
(55, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,   2800.00, 2, 2, 13, 3),
(56, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 127500.00, 4, 4, 14, 2),
(57, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 153000.00, 4, 4, 15, 2),
(58, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 144000.00, 4, 4, 15, 3),
(59, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,  29750.00, 1, 1, 16, 2),
(60, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,  10200.00, 1, 1, 17, 2),
(61, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,   9600.00, 1, 1, 17, 3),
(62, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,   5100.00, 3, 3, 18, 2),
(63, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,   3825.00, 3, 3, 19, 2),
(64, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,   3600.00, 3, 3, 19, 3),
(65, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,  38250.00, 4, 4, 20, 2),
(66, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,  36000.00, 4, 4, 20, 3),
(67, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,  48000.00, 1, 1, 23, 1);

-- 14. FACTURAS DE VENTA
-- 18 AUTORIZADA (últimos 6 meses; #20/#24 pendientes y #21 parcial en cta. cte.),
-- 6 BORRADOR, 3 RECHAZADA, 3 ANULADA
INSERT INTO model.factura_venta (
    id, fecha_alta, fecha_modificacion, cae, cae_fecha_vencimiento, estado,
    fecha_anulacion, fecha_emision, condicion_venta, estado_cobro,
    importe_cobrado, importe_saldo, importe_total,
    motivo_rechazo, numero, observaciones, resultado_afip,
    usuario_carga_id, usuario_modificacion_id, cliente_id, condicion_iva_id, punto_venta_id, tipo_moneda_id
) VALUES
-- Mes -5 (~150 días atrás)
(1,  CURRENT_TIMESTAMP - INTERVAL '155 days', CURRENT_TIMESTAMP - INTERVAL '155 days', '74250100000001', (CURRENT_DATE - INTERVAL '145 days')::date, 'AUTORIZADA', NULL, CURRENT_TIMESTAMP - INTERVAL '155 days', 'CONTADO',          'COBRADA',     3500.00,     0.00,   3500.00, NULL, 1, NULL, 'A', 1, 1, 1, 1, 1, 1),
(2,  CURRENT_TIMESTAMP - INTERVAL '148 days', CURRENT_TIMESTAMP - INTERVAL '148 days', '74250100000002', (CURRENT_DATE - INTERVAL '138 days')::date, 'AUTORIZADA', NULL, CURRENT_TIMESTAMP - INTERVAL '148 days', 'CONTADO',          'COBRADA',    75000.00,     0.00,  75000.00, NULL, 2, 'Entrega en sucursal', 'A', 1, 1, 1, 1, 1, 1),
(3,  CURRENT_TIMESTAMP - INTERVAL '142 days', CURRENT_TIMESTAMP - INTERVAL '142 days', '74250100000003', (CURRENT_DATE - INTERVAL '132 days')::date, 'AUTORIZADA', NULL, CURRENT_TIMESTAMP - INTERVAL '142 days', 'CONTADO',          'COBRADA',    25000.00,     0.00,  25000.00, NULL, 3, NULL, 'A', 1, 1, 1, 1, 1, 1),

-- Mes -4 (~120 días atrás)
(4,  CURRENT_TIMESTAMP - INTERVAL '126 days', CURRENT_TIMESTAMP - INTERVAL '126 days', '74250200000001', (CURRENT_DATE - INTERVAL '116 days')::date, 'AUTORIZADA', NULL, CURRENT_TIMESTAMP - INTERVAL '126 days', 'CONTADO',          'COBRADA',     5000.00,     0.00,   5000.00, NULL, 1, NULL, 'A', 1, 1, 2, 2, 2, 1),
(5,  CURRENT_TIMESTAMP - INTERVAL '118 days', CURRENT_TIMESTAMP - INTERVAL '118 days', '74250200000002', (CURRENT_DATE - INTERVAL '108 days')::date, 'AUTORIZADA', NULL, CURRENT_TIMESTAMP - INTERVAL '118 days', 'CONTADO',          'COBRADA',    60000.00,     0.00,  60000.00, NULL, 2, NULL, 'A', 1, 1, 3, 1, 2, 1),
(6,  CURRENT_TIMESTAMP - INTERVAL '112 days', CURRENT_TIMESTAMP - INTERVAL '110 days', NULL,             NULL,                                       'ANULADA',    CURRENT_TIMESTAMP - INTERVAL '110 days', NULL, 'CONTADO', 'NO_APLICA', 0.00, 0.00, 30000.00, NULL, NULL, 'Anulada por cambio de razón social', NULL, 1, 1, 1, 1, 4, 1),

-- Mes -3 (~90 días atrás)
(7,  CURRENT_TIMESTAMP - INTERVAL '96 days',  CURRENT_TIMESTAMP - INTERVAL '96 days',  '74250100000004', (CURRENT_DATE - INTERVAL '86 days')::date,  'AUTORIZADA', NULL, CURRENT_TIMESTAMP - INTERVAL '96 days',  'CONTADO',          'COBRADA',    12000.00,     0.00,  12000.00, NULL, 4, NULL, 'A', 1, 1, 4, 1, 1, 1),
(8,  CURRENT_TIMESTAMP - INTERVAL '90 days',  CURRENT_TIMESTAMP - INTERVAL '90 days',  '74250200000003', (CURRENT_DATE - INTERVAL '80 days')::date,  'AUTORIZADA', NULL, CURRENT_TIMESTAMP - INTERVAL '90 days',  'CONTADO',          'COBRADA',     8000.00,     0.00,   8000.00, NULL, 3, NULL, 'A', 1, 1, 2, 2, 2, 1),
(9,  CURRENT_TIMESTAMP - INTERVAL '84 days',  CURRENT_TIMESTAMP - INTERVAL '84 days',  '74250300000001', (CURRENT_DATE - INTERVAL '74 days')::date,  'AUTORIZADA', NULL, CURRENT_TIMESTAMP - INTERVAL '84 days',  'CONTADO',          'COBRADA',    45000.00,     0.00,  45000.00, NULL, 1, NULL, 'A', 2, 2, 3, 1, 3, 1),

-- Mes -2 (~60 días atrás)
(10, CURRENT_TIMESTAMP - INTERVAL '67 days',  CURRENT_TIMESTAMP - INTERVAL '67 days',  '74250100000005', (CURRENT_DATE - INTERVAL '57 days')::date,  'AUTORIZADA', NULL, CURRENT_TIMESTAMP - INTERVAL '67 days',  'CONTADO',          'COBRADA',     1500.00,     0.00,   1500.00, NULL, 5, NULL, 'A', 2, 2, 4, 1, 1, 1),
(11, CURRENT_TIMESTAMP - INTERVAL '61 days',  CURRENT_TIMESTAMP - INTERVAL '61 days',  '74250500000001', (CURRENT_DATE - INTERVAL '51 days')::date,  'AUTORIZADA', NULL, CURRENT_TIMESTAMP - INTERVAL '61 days',  'CONTADO',          'COBRADA',    17000.00,     0.00,  17000.00, NULL, 1, NULL, 'A', 2, 2, 5, 1, 5, 1),
(12, CURRENT_TIMESTAMP - INTERVAL '55 days',  CURRENT_TIMESTAMP - INTERVAL '55 days',  '74250500000002', (CURRENT_DATE - INTERVAL '45 days')::date,  'AUTORIZADA', NULL, CURRENT_TIMESTAMP - INTERVAL '55 days',  'CONTADO',          'COBRADA',     3500.00,     0.00,   3500.00, NULL, 2, NULL, 'A', 2, 2, 6, 4, 5, 1),
(13, CURRENT_TIMESTAMP - INTERVAL '50 days',  CURRENT_TIMESTAMP - INTERVAL '50 days',  '74250700000001', (CURRENT_DATE - INTERVAL '40 days')::date,  'AUTORIZADA', NULL, CURRENT_TIMESTAMP - INTERVAL '50 days',  'CONTADO',          'COBRADA',   150000.00,     0.00, 150000.00, NULL, 1, 'Venta corporativa', 'A', 4, 4, 9, 2, 7, 1),

-- Mes -1 (~30 días atrás)
(14, CURRENT_TIMESTAMP - INTERVAL '38 days',  CURRENT_TIMESTAMP - INTERVAL '38 days',  '74250600000001', (CURRENT_DATE - INTERVAL '28 days')::date,  'AUTORIZADA', NULL, CURRENT_TIMESTAMP - INTERVAL '38 days',  'CONTADO',          'COBRADA',   180000.00,     0.00, 180000.00, NULL, 1, 'Equipamiento oficinas', 'A', 4, 4, 11, 1, 6, 1),
(15, CURRENT_TIMESTAMP - INTERVAL '34 days',  CURRENT_TIMESTAMP - INTERVAL '34 days',  NULL,             NULL,                                       'RECHAZADA',  NULL, NULL,                                      'CONTADO',          'NO_APLICA',      0.00,     0.00,  47000.00, '[10016] El número o fecha del comprobante no se corresponde con el próximo a autorizar.', NULL, 'A la espera de transferencia', 'R', 1, 1, 8, 1, 7, 1),
(16, CURRENT_TIMESTAMP - INTERVAL '30 days',  CURRENT_TIMESTAMP - INTERVAL '29 days',  NULL,             NULL,                                       'ANULADA',    CURRENT_TIMESTAMP - INTERVAL '29 days', NULL, 'CONTADO', 'NO_APLICA', 0.00, 0.00, 6000.00, NULL, NULL, 'Error en pedido', NULL, 3, 3, 7, 1, 6, 1),
(17, CURRENT_TIMESTAMP - INTERVAL '26 days',  CURRENT_TIMESTAMP - INTERVAL '26 days',  '74250600000002', (CURRENT_DATE - INTERVAL '16 days')::date,  'AUTORIZADA', NULL, CURRENT_TIMESTAMP - INTERVAL '26 days',  'CONTADO',          'COBRADA',    10500.00,     0.00,  10500.00, NULL, 2, NULL, 'A', 3, 3, 10, 3, 6, 1),
(18, CURRENT_TIMESTAMP - INTERVAL '22 days',  CURRENT_TIMESTAMP - INTERVAL '22 days',  '74250700000002', (CURRENT_DATE - INTERVAL '12 days')::date,  'AUTORIZADA', NULL, CURRENT_TIMESTAMP - INTERVAL '22 days',  'CONTADO',          'COBRADA',    45000.00,     0.00,  45000.00, NULL, 2, NULL, 'A', 4, 4, 9, 2, 7, 1),

-- Mes actual (últimos 20 días)
(19, CURRENT_TIMESTAMP - INTERVAL '18 days',  CURRENT_TIMESTAMP - INTERVAL '18 days',  '74250100000006', (CURRENT_DATE - INTERVAL '8 days')::date,   'AUTORIZADA', NULL, CURRENT_TIMESTAMP - INTERVAL '18 days',  'CONTADO',          'COBRADA',   152500.00,     0.00, 152500.00, NULL, 6, 'Venta a empleado', 'A', 1, 1, 2, 2, 1, 1),
(20, CURRENT_TIMESTAMP - INTERVAL '14 days',  CURRENT_TIMESTAMP - INTERVAL '14 days',  '74250100000007', (CURRENT_DATE - INTERVAL '4 days')::date,   'AUTORIZADA', NULL, CURRENT_TIMESTAMP - INTERVAL '14 days',  'CUENTA_CORRIENTE', 'PENDIENTE',      0.00,  8500.00,   8500.00, NULL, 7, NULL, 'A', 1, 1, 3, 1, 1, 1),
(21, CURRENT_TIMESTAMP - INTERVAL '11 days',  CURRENT_TIMESTAMP - INTERVAL '11 days',  '74250200000004', (CURRENT_DATE - INTERVAL '1 days')::date,   'AUTORIZADA', NULL, CURRENT_TIMESTAMP - INTERVAL '11 days',  'CUENTA_CORRIENTE', 'PARCIAL',    15000.00, 15000.00,  30000.00, NULL, 4, NULL, 'A', 1, 1, 4, 1, 2, 1),
(22, CURRENT_TIMESTAMP - INTERVAL '9 days',   CURRENT_TIMESTAMP - INTERVAL '9 days',   NULL,             NULL,                                       'RECHAZADA',  NULL, NULL,                                      'CONTADO',          'NO_APLICA',      0.00,     0.00,   2500.00, '[10242] La condición frente al IVA del receptor no es válida para el tipo de comprobante.', NULL, NULL, 'R', 2, 2, 5, 1, 3, 1),
(23, CURRENT_TIMESTAMP - INTERVAL '8 days',   CURRENT_TIMESTAMP - INTERVAL '7 days',   NULL,             NULL,                                       'ANULADA',    CURRENT_TIMESTAMP - INTERVAL '7 days',  NULL, 'CONTADO', 'NO_APLICA', 0.00, 0.00, 1200.00, NULL, NULL, 'Factura duplicada', NULL, 2, 2, 1, 1, 1, 1),
(24, CURRENT_TIMESTAMP - INTERVAL '6 days',   CURRENT_TIMESTAMP - INTERVAL '6 days',   '74250400000001', (CURRENT_DATE + INTERVAL '4 days')::date,   'AUTORIZADA', NULL, CURRENT_TIMESTAMP - INTERVAL '6 days',   'CUENTA_CORRIENTE', 'PENDIENTE',      0.00, 75000.00,  75000.00, NULL, 1, NULL, 'A', 3, 3, 6, 4, 4, 1),
(25, CURRENT_TIMESTAMP - INTERVAL '5 days',   CURRENT_TIMESTAMP - INTERVAL '5 days',   NULL,             NULL,                                       'BORRADOR',   NULL, NULL,                                      'CONTADO',          'NO_APLICA',      0.00,     0.00,  15000.00, NULL, NULL, NULL, NULL, 3, 3, NULL, 3, 1, 1),
(26, CURRENT_TIMESTAMP - INTERVAL '4 days',   CURRENT_TIMESTAMP - INTERVAL '4 days',   NULL,             NULL,                                       'BORRADOR',   NULL, NULL,                                      'CONTADO',          'NO_APLICA',      0.00,     0.00,  45000.00, NULL, NULL, NULL, NULL, 4, 4, 7, 1, 2, 1),
(27, CURRENT_TIMESTAMP - INTERVAL '3 days',   CURRENT_TIMESTAMP - INTERVAL '3 days',   NULL,             NULL,                                       'RECHAZADA',  NULL, NULL,                                      'CONTADO',          'NO_APLICA',      0.00,     0.00,  25000.00, '[10015] El campo DocNro debe ser válido para el DocTipo informado.', NULL, NULL, 'R', 4, 4, 8, 1, 3, 1),
(28, CURRENT_TIMESTAMP - INTERVAL '2 days',   CURRENT_TIMESTAMP - INTERVAL '2 days',   NULL,             NULL,                                       'BORRADOR',   NULL, NULL,                                      'CONTADO',          'NO_APLICA',      0.00,     0.00,  35000.00, NULL, NULL, NULL, NULL, 3, 3, 9, 2, 4, 1),
(29, CURRENT_TIMESTAMP - INTERVAL '1 day',    CURRENT_TIMESTAMP - INTERVAL '1 day',    NULL,             NULL,                                       'BORRADOR',   NULL, NULL,                                      'CONTADO',          'NO_APLICA',      0.00,     0.00,  12000.00, NULL, NULL, NULL, NULL, 3, 3, NULL, 3, 1, 1),
(30, CURRENT_TIMESTAMP,                       CURRENT_TIMESTAMP,                       NULL,             NULL,                                       'BORRADOR',   NULL, NULL,                                      'CONTADO',          'NO_APLICA',      0.00,     0.00, 180000.00, NULL, NULL, 'Venta de equipamiento', NULL, 2, 2, 11, 1, 2, 1);

-- 15. FACTURAS VENTA DETALLE (Factura C: alícuota 0%, no discrimina IVA)
INSERT INTO model.factura_venta_detalle (
    id, cantidad, descripcion, alicuota_iva, importe_iva, importe_neto, importe_subtotal,
    porcentaje_bonificacion, precio_unitario, factura_venta_id, lista_precio_articulo_id
) VALUES
(1,  1,  'Mouse Inalámbrico',        0.00, 0.00,   1500.00,   1500.00, 0.0,   1500.00,  1,  1),
(2,  1,  'Teclado Mecánico',         0.00, 0.00,   2000.00,   2000.00, 0.0,   2000.00,  1,  7),
(3,  1,  'TV Samsung 55',            0.00, 0.00,  75000.00,  75000.00, 0.0,  75000.00,  2,  2),
(4,  1,  'Heladera LG',              0.00, 0.00,  25000.00,  25000.00, 0.0,  25000.00,  3,  4),
(5,  2,  'Silla de Madera',          0.00, 0.00,   5000.00,   5000.00, 0.0,   2500.00,  4,  6),
(6,  2,  'Celular Samsung A54',      0.00, 0.00,  60000.00,  60000.00, 0.0,  30000.00,  5,  3),
(7,  1,  'Monitor LG 27',            0.00, 0.00,  30000.00,  30000.00, 0.0,  30000.00,  6,  5),
(8,  8,  'Mouse Inalámbrico',        0.00, 0.00,  12000.00,  12000.00, 0.0,   1500.00,  7,  1),
(9,  4,  'Teclado Mecánico',         0.00, 0.00,   8000.00,   8000.00, 0.0,   2000.00,  8,  7),
(10, 1,  'Impresora HP Laser',       0.00, 0.00,  45000.00,  45000.00, 0.0,  45000.00,  9, 19),
(11, 1,  'Mouse Inalámbrico',        0.00, 0.00,   1500.00,   1500.00, 0.0,   1500.00, 10,  1),
(12, 2,  'Auriculares Bluetooth',    0.00, 0.00,  17000.00,  17000.00, 0.0,   8500.00, 11,  9),
(13, 1,  'Martillo',                 0.00, 0.00,   3500.00,   3500.00, 0.0,   3500.00, 12, 11),
(14, 1,  'Notebook HP 15',           0.00, 0.00, 150000.00, 150000.00, 0.0, 150000.00, 13, 13),
(15, 1,  'Notebook Lenovo ThinkPad', 0.00, 0.00, 180000.00, 180000.00, 0.0, 180000.00, 14, 14),
(16, 1,  'Zapatillas Running',       0.00, 0.00,  35000.00,  35000.00, 0.0,  35000.00, 15, 15),
(17, 1,  'Remera Deportiva',         0.00, 0.00,  12000.00,  12000.00, 0.0,  12000.00, 15, 16),
(18, 1,  'Caja de Alfajores',        0.00, 0.00,   6000.00,   6000.00, 0.0,   6000.00, 16, 17),
(19, 1,  'Caja de Alfajores',        0.00, 0.00,   6000.00,   6000.00, 0.0,   6000.00, 17, 17),
(20, 1,  'Caramelos 1kg',            0.00, 0.00,   4500.00,   4500.00, 0.0,   4500.00, 17, 18),
(21, 1,  'Impresora HP Laser',       0.00, 0.00,  45000.00,  45000.00, 0.0,  45000.00, 18, 19),
(22, 1,  'Notebook HP 15',           0.00, 0.00, 120000.00, 120000.00, 0.0, 120000.00, 19, 20),
(23, 1,  'Zapatillas Running',       0.00, 0.00,  28000.00,  28000.00, 0.0,  28000.00, 19, 21),
(24, 1,  'Caja de Alfajores',        0.00, 0.00,   4500.00,   4500.00, 0.0,   4500.00, 19, 22),
(25, 1,  'Auriculares Bluetooth',    0.00, 0.00,   8500.00,   8500.00, 0.0,   8500.00, 20,  9),
(26, 1,  'Monitor LG 27',            0.00, 0.00,  30000.00,  30000.00, 0.0,  30000.00, 21,  5),
(27, 1,  'Silla de Madera',          0.00, 0.00,   2500.00,   2500.00, 0.0,   2500.00, 22,  6),
(28, 1,  'Caja de Lapiceras',        0.00, 0.00,   1200.00,   1200.00, 0.0,   1200.00, 23, 10),
(29, 1,  'TV Samsung 55',            0.00, 0.00,  75000.00,  75000.00, 0.0,  75000.00, 24,  2),
(30, 10, 'Mouse Inalámbrico',        0.00, 0.00,  15000.00,  15000.00, 0.0,   1500.00, 25,  1),
(31, 1,  'Impresora HP Laser',       0.00, 0.00,  45000.00,  45000.00, 0.0,  45000.00, 26, 19),
(32, 1,  'Heladera LG',              0.00, 0.00,  25000.00,  25000.00, 0.0,  25000.00, 27,  4),
(33, 1,  'Zapatillas Running',       0.00, 0.00,  35000.00,  35000.00, 0.0,  35000.00, 28, 15),
(34, 1,  'Remera Deportiva',         0.00, 0.00,  12000.00,  12000.00, 0.0,  12000.00, 29, 16),
(35, 1,  'Notebook Lenovo ThinkPad', 0.00, 0.00, 180000.00, 180000.00, 0.0, 180000.00, 30, 14);

-- 16. COBROS (para comprobantes recientes cobrados y pago parcial de #21)
INSERT INTO model.cobros (factura_venta_id, cliente_id, fecha, monto, medio_pago, referencia, observaciones, usuario_id)
SELECT f.id, f.cliente_id, COALESCE(f.fecha_emision, CURRENT_TIMESTAMP), f.importe_total, 'TRANSFERENCIA',
       'TRF-' || LPAD(f.id::TEXT, 5, '0'), 'Cobro registrado en apertura de período', 1
FROM model.factura_venta f
WHERE f.id IN (13, 14, 18, 19);

INSERT INTO model.cobros (factura_venta_id, cliente_id, fecha, monto, medio_pago, referencia, observaciones, usuario_id)
SELECT f.id, f.cliente_id, COALESCE(f.fecha_emision, CURRENT_TIMESTAMP) + INTERVAL '2 days', 15000.00, 'TRANSFERENCIA',
       'TRF-00021-A', 'Anticipo 50% en cuenta corriente', 1
FROM model.factura_venta f
WHERE f.id = 21;

-- 17. MOVIMIENTOS DE STOCK INICIALES
INSERT INTO model.movimientos_stock (articulo_id, tipo, cantidad, stock_anterior, stock_posterior, motivo, usuario_id, fecha)
SELECT a.id, 'INGRESO', a.stock_actual, 0.000, a.stock_actual,
       'Stock inicial de inventario', 1, CURRENT_TIMESTAMP - INTERVAL '30 days'
FROM model.articulos a
WHERE a.controla_stock = TRUE AND a.stock_actual > 0
ORDER BY a.id ASC
LIMIT 12;

-- 18. PRESUPUESTOS DE EJEMPLO
INSERT INTO model.presupuestos (
    id, fecha_alta, fecha_modificacion, usuario_carga_id, usuario_modificacion_id,
    numero, cliente_id, condicion_iva_id, punto_venta_id, tipo_moneda_id, lista_precio_id,
    condicion_venta, fecha_emision, fecha_validez, importe_total, estado, observaciones
) VALUES
(
    1, CURRENT_TIMESTAMP - INTERVAL '3 days', CURRENT_TIMESTAMP - INTERVAL '3 days', 1, 1,
    1, 5, 1, 1, 1, 1,
    'CUENTA_CORRIENTE', CURRENT_DATE - 3, CURRENT_DATE + 12, 195000.00, 'ENVIADO',
    'Cotización de equipamiento informático. Validez 15 días.'
),
(
    2, CURRENT_TIMESTAMP - INTERVAL '1 day', CURRENT_TIMESTAMP - INTERVAL '1 day', 1, 1,
    2, 9, 2, 1, 1, 1,
    'CONTADO', CURRENT_DATE - 1, CURRENT_DATE + 14, 120000.00, 'ACEPTADO',
    'Aceptado por el cliente, listo para convertir a factura.'
);

INSERT INTO model.presupuesto_detalle (
    presupuesto_id, lista_precio_articulo_id, descripcion, cantidad,
    precio_unitario, porcentaje_bonificacion, alicuota_iva, importe_subtotal
) VALUES
(1, 13, 'Notebook HP 15',     1, 150000.00, 0, 0.00, 150000.00),
(1, 19, 'Impresora HP Laser', 1,  45000.00, 0, 0.00,  45000.00),
(2, 23, 'Monitor Samsung 24', 1, 120000.00, 0, 0.00, 120000.00);

-- 19. ABONO MENSUAL DE EJEMPLO (servicio de mantenimiento recurrente)
INSERT INTO model.abonos_mensuales (
    id, nombre, cliente_id, condicion_iva_id, punto_venta_id, tipo_moneda_id, lista_precio_id,
    condicion_venta, frecuencia, dia_emision, activo, proxima_fecha, observaciones,
    usuario_carga_id, usuario_modificacion_id
) VALUES (
    1,
    'Abono mantenimiento mensual',
    1, 1, 1, 1, 1,
    'CUENTA_CORRIENTE',
    'MENSUAL',
    5,
    TRUE,
    DATE_TRUNC('month', CURRENT_DATE)::DATE,
    'Facturación recurrente mensual de servicio.',
    1, 1
);

INSERT INTO model.abono_detalle (
    abono_id, lista_precio_articulo_id, descripcion, cantidad, porcentaje_bonificacion, alicuota_iva
) VALUES (
    1, 67, 'Soporte y mantenimiento mensual', 1, 0, 0.00
);

-- 20. AUDITORÍA DE EVENTOS (historial inicial coherente con comprobantes y cobros)
INSERT INTO model.auditoria_eventos (
    fecha, usuario_id, usuario_nombre, usuario_rol,
    modulo, accion, entidad_tipo, entidad_id, referencia, resumen, severidad
)
SELECT
    COALESCE(f.fecha_emision, f.fecha_alta),
    u.id,
    COALESCE(u.usuario, 'sistema'),
    u.rol,
    'COMPROBANTES',
    CASE
        WHEN f.estado = 'AUTORIZADA' THEN 'AUTORIZAR_ARCA'
        WHEN f.estado = 'RECHAZADA'  THEN 'RECHAZAR_ARCA'
        WHEN f.estado = 'ANULADA'    THEN 'ANULAR'
        ELSE 'CREAR'
    END,
    'FACTURA_VENTA',
    f.id,
    CASE
        WHEN f.numero IS NOT NULL AND pv.numero IS NOT NULL
            THEN LPAD(pv.numero::TEXT, 4, '0') || '-' || LPAD(f.numero::TEXT, 8, '0')
        ELSE 'Borrador #' || f.id::TEXT
    END,
    CASE
        WHEN f.estado = 'AUTORIZADA' THEN
            'Comprobante autorizado (' || COALESCE(f.tipo_comprobante, 'FACTURA_C') || ') por $ ' ||
            TO_CHAR(COALESCE(f.importe_total, 0), 'FM999G999G990D00') ||
            CASE WHEN f.cae IS NOT NULL THEN ' · CAE ' || f.cae ELSE '' END
        WHEN f.estado = 'RECHAZADA' THEN
            'Comprobante rechazado por ARCA: ' || COALESCE(LEFT(f.motivo_rechazo, 180), 'Sin detalle')
        WHEN f.estado = 'ANULADA' THEN
            'Comprobante anulado'
        ELSE
            'Borrador creado por $ ' || TO_CHAR(COALESCE(f.importe_total, 0), 'FM999G999G990D00')
    END,
    CASE
        WHEN f.estado IN ('RECHAZADA', 'ANULADA') THEN 'CRITICO'
        WHEN f.estado = 'AUTORIZADA' THEN 'IMPORTANTE'
        ELSE 'INFO'
    END
FROM model.factura_venta f
LEFT JOIN model.usuarios u ON u.id = COALESCE(f.usuario_modificacion_id, f.usuario_carga_id)
LEFT JOIN model.puntos_venta pv ON pv.id = f.punto_venta_id;

INSERT INTO model.auditoria_eventos (
    fecha, usuario_id, usuario_nombre, usuario_rol,
    modulo, accion, entidad_tipo, entidad_id, referencia, resumen, severidad
)
SELECT
    c.fecha,
    u.id,
    COALESCE(u.usuario, 'sistema'),
    u.rol,
    'COBRANZAS',
    'REGISTRAR_COBRO',
    'FACTURA_VENTA',
    c.factura_venta_id,
    COALESCE(cl.denominacion, 'Consumidor Final'),
    'Cobro registrado por $ ' || TO_CHAR(c.monto, 'FM999G999G990D00') || ' (' || c.medio_pago || ')',
    'INFO'
FROM model.cobros c
LEFT JOIN model.usuarios u ON u.id = c.usuario_id
LEFT JOIN model.clientes cl ON cl.id = c.cliente_id;

-- 21. SINCRONIZAR SECUENCIAS DE IDENTIDAD
SELECT setval(pg_get_serial_sequence('model.usuarios', 'id'),              (SELECT COALESCE(MAX(id), 0) FROM model.usuarios) + 1,              false);
SELECT setval(pg_get_serial_sequence('model.contactos', 'id'),             (SELECT COALESCE(MAX(id), 0) FROM model.contactos) + 1,             false);
SELECT setval(pg_get_serial_sequence('model.domicilios', 'id'),            (SELECT COALESCE(MAX(id), 0) FROM model.domicilios) + 1,            false);
SELECT setval(pg_get_serial_sequence('model.condiciones_iva', 'id'),       (SELECT COALESCE(MAX(id), 0) FROM model.condiciones_iva) + 1,       false);
SELECT setval(pg_get_serial_sequence('model.clientes', 'id'),              (SELECT COALESCE(MAX(id), 0) FROM model.clientes) + 1,              false);
SELECT setval(pg_get_serial_sequence('model.tipos_moneda', 'id'),          (SELECT COALESCE(MAX(id), 0) FROM model.tipos_moneda) + 1,          false);
SELECT setval(pg_get_serial_sequence('model.puntos_venta', 'id'),          (SELECT COALESCE(MAX(id), 0) FROM model.puntos_venta) + 1,          false);
SELECT setval(pg_get_serial_sequence('model.rubros', 'id'),                (SELECT COALESCE(MAX(id), 0) FROM model.rubros) + 1,                false);
SELECT setval(pg_get_serial_sequence('model.marcas', 'id'),                (SELECT COALESCE(MAX(id), 0) FROM model.marcas) + 1,                false);
SELECT setval(pg_get_serial_sequence('model.articulos', 'id'),             (SELECT COALESCE(MAX(id), 0) FROM model.articulos) + 1,             false);
SELECT setval(pg_get_serial_sequence('model.listas_precio', 'id'),         (SELECT COALESCE(MAX(id), 0) FROM model.listas_precio) + 1,         false);
SELECT setval(pg_get_serial_sequence('model.lista_precio_articulo', 'id'), (SELECT COALESCE(MAX(id), 0) FROM model.lista_precio_articulo) + 1, false);
SELECT setval(pg_get_serial_sequence('model.factura_venta', 'id'),         (SELECT COALESCE(MAX(id), 0) FROM model.factura_venta) + 1,         false);
SELECT setval(pg_get_serial_sequence('model.factura_venta_detalle', 'id'), (SELECT COALESCE(MAX(id), 0) FROM model.factura_venta_detalle) + 1, false);
SELECT setval(pg_get_serial_sequence('model.presupuestos', 'id'),          (SELECT COALESCE(MAX(id), 0) FROM model.presupuestos) + 1,          false);
SELECT setval(pg_get_serial_sequence('model.abonos_mensuales', 'id'),      (SELECT COALESCE(MAX(id), 0) FROM model.abonos_mensuales) + 1,      false);
