-- =======================================================================================
-- V3: Evolución v2.0 Completa — Factura A/B/C, Notas de Crédito/Débito, Conceptos ARCA,
--     Stock & Movimientos, Cobros & Cuenta Corriente, Presupuestos y Configuración Emisor
-- =======================================================================================

-- 1. CONFIGURACIÓN DEL EMISOR (singleton administrable desde /api/config/emisor)
CREATE TABLE model.configuracion_emisor (
    id                          BIGSERIAL PRIMARY KEY,
    nombre_fantasia             VARCHAR(255)   NOT NULL DEFAULT 'Facturitas',
    razon_social                VARCHAR(255)   NOT NULL DEFAULT 'Martín Alejandro Gómez',
    cuit                        VARCHAR(20)    NOT NULL DEFAULT '20-12345678-9',
    condicion_iva               VARCHAR(60)    NOT NULL DEFAULT 'MONOTRIBUTO',
    ingresos_brutos             VARCHAR(100)   NOT NULL DEFAULT 'Exento',
    inicio_actividades          VARCHAR(20)    NOT NULL DEFAULT '01/01/2024',
    domicilio_fiscal            VARCHAR(255)   NOT NULL DEFAULT 'Av. Siempre Viva 123, Mendoza',
    categoria_monotributo       VARCHAR(10)    NOT NULL DEFAULT 'E',
    tope_anual_monotributo      NUMERIC(14, 2) NOT NULL DEFAULT 24500000.00,
    punto_venta_default_id      BIGINT         REFERENCES model.puntos_venta(id),
    lista_precio_default_id     BIGINT         REFERENCES model.listas_precio(id),
    fecha_modificacion          TIMESTAMP      NOT NULL DEFAULT NOW()
);

INSERT INTO model.configuracion_emisor (
    nombre_fantasia, razon_social, cuit, condicion_iva,
    ingresos_brutos, inicio_actividades, domicilio_fiscal,
    categoria_monotributo, tope_anual_monotributo,
    punto_venta_default_id, lista_precio_default_id
)
SELECT
    'Facturitas',
    'Martín Alejandro Gómez',
    '20-12345678-9',
    'MONOTRIBUTO',
    'Exento',
    '01/01/2024',
    'Av. Siempre Viva 123, Mendoza',
    'E',
    24500000.00,
    (SELECT id FROM model.puntos_venta WHERE fecha_baja IS NULL ORDER BY numero ASC LIMIT 1),
    (SELECT id FROM model.listas_precio WHERE fecha_baja IS NULL ORDER BY id ASC LIMIT 1)
WHERE NOT EXISTS (SELECT 1 FROM model.configuracion_emisor);

-- 2. PRESETS POR USUARIO (Punto de venta y Lista de precios por defecto)
ALTER TABLE model.usuarios
    ADD COLUMN punto_venta_default_id  BIGINT REFERENCES model.puntos_venta(id),
    ADD COLUMN lista_precio_default_id BIGINT REFERENCES model.listas_precio(id);

CREATE INDEX idx_usuarios_pv_default ON model.usuarios (punto_venta_default_id);
CREATE INDEX idx_usuarios_lp_default ON model.usuarios (lista_precio_default_id);

-- 3. CLIENTES: Lista de precios por defecto
ALTER TABLE model.clientes
    ADD COLUMN lista_precio_default_id BIGINT REFERENCES model.listas_precio(id);

CREATE INDEX idx_clientes_lp_default ON model.clientes (lista_precio_default_id);

-- 4. ARTÍCULOS: Stock, tipo (PRODUCTO / SERVICIO), unidad de medida, costo y alícuota IVA
ALTER TABLE model.articulos
    ADD COLUMN tipo           VARCHAR(20)    NOT NULL DEFAULT 'PRODUCTO',
    ADD COLUMN controla_stock BOOLEAN        NOT NULL DEFAULT TRUE,
    ADD COLUMN stock_actual   NUMERIC(14, 3) NOT NULL DEFAULT 0.000,
    ADD COLUMN stock_minimo   NUMERIC(14, 3) NOT NULL DEFAULT 5.000,
    ADD COLUMN unidad_medida  VARCHAR(30)    NOT NULL DEFAULT 'u.',
    ADD COLUMN costo          NUMERIC(14, 2),
    ADD COLUMN alicuota_iva   NUMERIC(5, 2)  NOT NULL DEFAULT 21.00;

CREATE INDEX idx_articulos_stock_bajo ON model.articulos (controla_stock, stock_actual, stock_minimo)
    WHERE fecha_baja IS NULL;

-- Backfill realista para artículos sembrados en V2
UPDATE model.articulos
SET stock_actual = CASE
        WHEN id % 7 = 0 THEN 0.000
        WHEN id % 5 = 0 THEN 3.000
        ELSE 15.000 + (id % 12)
    END,
    stock_minimo = 5.000
WHERE controla_stock = TRUE AND stock_actual = 0;

-- 5. MOVIMIENTOS DE STOCK (ledger append-only)
CREATE TABLE model.movimientos_stock (
    id                 BIGSERIAL PRIMARY KEY,
    articulo_id        BIGINT         NOT NULL REFERENCES model.articulos(id),
    tipo               VARCHAR(30)    NOT NULL,
    cantidad           NUMERIC(14, 3) NOT NULL,
    stock_anterior     NUMERIC(14, 3) NOT NULL,
    stock_posterior    NUMERIC(14, 3) NOT NULL,
    factura_venta_id   BIGINT         REFERENCES model.factura_venta(id),
    motivo             VARCHAR(500),
    usuario_id         BIGINT         REFERENCES model.usuarios(id),
    fecha              TIMESTAMP      NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_mov_stock_articulo_fecha ON model.movimientos_stock (articulo_id, fecha DESC);
CREATE INDEX idx_mov_stock_factura ON model.movimientos_stock (factura_venta_id);

-- 6. FACTURA VENTA: Tipo comprobante A/B/C/NC/ND, Concepto + fechas servicio, Comprobante asociado, Condición venta y Estado cobro
ALTER TABLE model.factura_venta
    ADD COLUMN tipo_comprobante         VARCHAR(30) NOT NULL DEFAULT 'FACTURA_C',
    ADD COLUMN concepto                 VARCHAR(30) NOT NULL DEFAULT 'PRODUCTOS',
    ADD COLUMN fecha_servicio_desde     DATE,
    ADD COLUMN fecha_servicio_hasta     DATE,
    ADD COLUMN fecha_vencimiento_pago   DATE,
    ADD COLUMN condicion_venta          VARCHAR(30) NOT NULL DEFAULT 'CONTADO',
    ADD COLUMN estado_cobro             VARCHAR(30) NOT NULL DEFAULT 'COBRADA',
    ADD COLUMN comprobante_asociado_id  BIGINT      REFERENCES model.factura_venta(id),
    ADD COLUMN presupuesto_origen_id    BIGINT;

CREATE INDEX idx_factura_venta_tipo_comp ON model.factura_venta (tipo_comprobante);
CREATE INDEX idx_factura_venta_estado_cobro ON model.factura_venta (estado_cobro) WHERE fecha_baja IS NULL;
CREATE INDEX idx_factura_venta_comp_asoc ON model.factura_venta (comprobante_asociado_id);

-- Sincronizar estado_cobro de facturas ya sembradas en V2
UPDATE model.factura_venta
SET estado_cobro = CASE
    WHEN estado = 'AUTORIZADA' AND COALESCE(importe_saldo, 0) > 0 AND COALESCE(importe_cobrado, 0) > 0 THEN 'PARCIAL'
    WHEN estado = 'AUTORIZADA' AND COALESCE(importe_saldo, 0) > 0 THEN 'PENDIENTE'
    WHEN estado = 'AUTORIZADA' THEN 'COBRADA'
    ELSE 'NO_APLICA'
END;

-- 7. FACTURA VENTA DETALLE: Alícuota IVA por renglón (0 para Factura C, 21/10.5/27/0 para A/B)
ALTER TABLE model.factura_venta_detalle
    ADD COLUMN alicuota_iva NUMERIC(5, 2) NOT NULL DEFAULT 0.00;

-- Corregir IVA histórico de Factura C (no discrimina IVA)
UPDATE model.factura_venta_detalle d
SET alicuota_iva = 0.00,
    importe_neto = d.importe_subtotal,
    importe_iva  = 0.00
FROM model.factura_venta f
WHERE f.id = d.factura_venta_id
  AND f.tipo_comprobante IN ('FACTURA_C', 'NOTA_CREDITO_C', 'NOTA_DEBITO_C');

-- 8. COBROS (pagos totales o parciales sobre facturas en Cuenta Corriente / Contado)
CREATE TABLE model.cobros (
    id                 BIGSERIAL PRIMARY KEY,
    factura_venta_id   BIGINT         NOT NULL REFERENCES model.factura_venta(id),
    cliente_id         BIGINT         REFERENCES model.clientes(id),
    fecha              TIMESTAMP      NOT NULL DEFAULT NOW(),
    monto              NUMERIC(14, 2) NOT NULL CHECK (monto > 0),
    medio_pago         VARCHAR(30)    NOT NULL DEFAULT 'EFECTIVO',
    referencia         VARCHAR(255),
    observaciones      TEXT,
    usuario_id         BIGINT         REFERENCES model.usuarios(id),
    fecha_baja         TIMESTAMP
);

CREATE INDEX idx_cobros_factura ON model.cobros (factura_venta_id) WHERE fecha_baja IS NULL;
CREATE INDEX idx_cobros_cliente_fecha ON model.cobros (cliente_id, fecha DESC) WHERE fecha_baja IS NULL;

-- 9. PRESUPUESTOS / COTIZACIONES (convertibles en 1 clic a borrador de factura)
CREATE TABLE model.presupuestos (
    id                      BIGSERIAL PRIMARY KEY,
    fecha_alta              TIMESTAMP      NOT NULL,
    fecha_baja              TIMESTAMP,
    fecha_modificacion      TIMESTAMP      NOT NULL,
    usuario_carga_id        BIGINT         NOT NULL REFERENCES model.usuarios(id),
    usuario_baja_id         BIGINT         REFERENCES model.usuarios(id),
    usuario_modificacion_id BIGINT         NOT NULL REFERENCES model.usuarios(id),
    numero                  BIGINT         NOT NULL UNIQUE,
    cliente_id              BIGINT         REFERENCES model.clientes(id),
    condicion_iva_id        BIGINT         NOT NULL REFERENCES model.condiciones_iva(id),
    punto_venta_id          BIGINT         NOT NULL REFERENCES model.puntos_venta(id),
    tipo_moneda_id          BIGINT         NOT NULL REFERENCES model.tipos_moneda(id),
    lista_precio_id         BIGINT         REFERENCES model.listas_precio(id),
    condicion_venta         VARCHAR(30)    NOT NULL DEFAULT 'CONTADO',
    fecha_emision           DATE           NOT NULL DEFAULT CURRENT_DATE,
    fecha_validez           DATE,
    importe_total           NUMERIC(14, 2) NOT NULL DEFAULT 0.00,
    estado                  VARCHAR(30)    NOT NULL DEFAULT 'BORRADOR',
    observaciones           TEXT,
    factura_generada_id     BIGINT         REFERENCES model.factura_venta(id)
);

CREATE INDEX idx_presupuestos_estado ON model.presupuestos (estado) WHERE fecha_baja IS NULL;
CREATE INDEX idx_presupuestos_cliente ON model.presupuestos (cliente_id) WHERE fecha_baja IS NULL;

CREATE TABLE model.presupuesto_detalle (
    id                       BIGSERIAL PRIMARY KEY,
    presupuesto_id           BIGINT           NOT NULL REFERENCES model.presupuestos(id) ON DELETE CASCADE,
    lista_precio_articulo_id BIGINT           NOT NULL REFERENCES model.lista_precio_articulo(id),
    descripcion              VARCHAR(255),
    cantidad                 DOUBLE PRECISION NOT NULL,
    precio_unitario          NUMERIC(14, 2)   NOT NULL,
    porcentaje_bonificacion  DOUBLE PRECISION NOT NULL DEFAULT 0,
    alicuota_iva             NUMERIC(5, 2)    NOT NULL DEFAULT 0.00,
    importe_subtotal         NUMERIC(14, 2)   NOT NULL
);

CREATE INDEX idx_presupuesto_detalle_presupuesto ON model.presupuesto_detalle (presupuesto_id);

-- FK diferida desde factura_venta.presupuesto_origen_id hacia presupuestos
ALTER TABLE model.factura_venta
    ADD CONSTRAINT fk_factura_presupuesto_origen
    FOREIGN KEY (presupuesto_origen_id) REFERENCES model.presupuestos(id);
