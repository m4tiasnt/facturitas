-- =======================================================================================
-- V6: Datos bancarios del emisor (Alias/CBU) + Abonos mensuales (facturación recurrente)
-- =======================================================================================

-- 1. Datos opcionales de pago en configuracion_emisor (para PDFs y recordatorios WhatsApp)
ALTER TABLE model.configuracion_emisor
    ADD COLUMN alias_cbu      VARCHAR(120),
    ADD COLUMN titular_cuenta VARCHAR(180);

-- 2. Abonos mensuales / Facturación recurrente
CREATE TABLE model.abonos_mensuales (
    id                       BIGSERIAL    PRIMARY KEY,
    fecha_alta               TIMESTAMP    NOT NULL DEFAULT NOW(),
    fecha_baja               TIMESTAMP,
    fecha_modificacion       TIMESTAMP    NOT NULL DEFAULT NOW(),
    usuario_carga_id         BIGINT       REFERENCES model.usuarios(id),
    usuario_baja_id          BIGINT       REFERENCES model.usuarios(id),
    usuario_modificacion_id  BIGINT       REFERENCES model.usuarios(id),
    nombre                   VARCHAR(160) NOT NULL,
    cliente_id               BIGINT       NOT NULL REFERENCES model.clientes(id),
    condicion_iva_id         BIGINT       NOT NULL REFERENCES model.condiciones_iva(id),
    punto_venta_id           BIGINT       NOT NULL REFERENCES model.puntos_venta(id),
    tipo_moneda_id           BIGINT       NOT NULL REFERENCES model.tipos_moneda(id),
    lista_precio_id          BIGINT       REFERENCES model.listas_precio(id),
    condicion_venta          VARCHAR(30)  NOT NULL DEFAULT 'CUENTA_CORRIENTE',
    frecuencia               VARCHAR(20)  NOT NULL DEFAULT 'MENSUAL',
    dia_emision              INTEGER      NOT NULL DEFAULT 1 CHECK (dia_emision BETWEEN 1 AND 28),
    activo                   BOOLEAN      NOT NULL DEFAULT TRUE,
    ultimo_periodo_generado  VARCHAR(7),
    proxima_fecha            DATE         NOT NULL DEFAULT CURRENT_DATE,
    observaciones            TEXT
);

CREATE INDEX idx_abonos_activo_proxima
    ON model.abonos_mensuales (activo, proxima_fecha)
    WHERE fecha_baja IS NULL;

CREATE INDEX idx_abonos_cliente
    ON model.abonos_mensuales (cliente_id)
    WHERE fecha_baja IS NULL;

CREATE TABLE model.abono_detalle (
    id                       BIGSERIAL        PRIMARY KEY,
    abono_id                 BIGINT           NOT NULL REFERENCES model.abonos_mensuales(id) ON DELETE CASCADE,
    lista_precio_articulo_id BIGINT           NOT NULL REFERENCES model.lista_precio_articulo(id),
    descripcion              VARCHAR(255),
    cantidad                 DOUBLE PRECISION NOT NULL DEFAULT 1,
    porcentaje_bonificacion  DOUBLE PRECISION NOT NULL DEFAULT 0,
    alicuota_iva             NUMERIC(5, 2)    NOT NULL DEFAULT 21.00
);

CREATE INDEX idx_abono_detalle_abono
    ON model.abono_detalle (abono_id);

-- Seed de 2 abonos de ejemplo activos (pendientes de generar en el período actual)
INSERT INTO model.abonos_mensuales (
    nombre, cliente_id, condicion_iva_id, punto_venta_id, tipo_moneda_id, lista_precio_id,
    condicion_venta, frecuencia, dia_emision, activo, proxima_fecha, observaciones,
    usuario_carga_id, usuario_modificacion_id
)
SELECT
    'Abono mantenimiento mensual',
    c.id,
    COALESCE(c.condicion_iva_id, (SELECT id FROM model.condiciones_iva ORDER BY id ASC LIMIT 1)),
    (SELECT id FROM model.puntos_venta WHERE fecha_baja IS NULL ORDER BY numero ASC LIMIT 1),
    (SELECT id FROM model.tipos_moneda ORDER BY id ASC LIMIT 1),
    (SELECT id FROM model.listas_precio WHERE fecha_baja IS NULL ORDER BY id ASC LIMIT 1),
    'CUENTA_CORRIENTE',
    'MENSUAL',
    5,
    TRUE,
    DATE_TRUNC('month', CURRENT_DATE)::DATE,
    'Facturación recurrente mensual de servicio.',
    1,
    1
FROM model.clientes c
WHERE c.fecha_baja IS NULL
ORDER BY c.id ASC
LIMIT 1;

INSERT INTO model.abono_detalle (abono_id, lista_precio_articulo_id, descripcion, cantidad, porcentaje_bonificacion, alicuota_iva)
SELECT
    ab.id,
    lpa.id,
    art.denominacion,
    1,
    0,
    COALESCE(art.alicuota_iva, 21.00)
FROM model.abonos_mensuales ab
CROSS JOIN LATERAL (
    SELECT l.id, l.articulo_id
    FROM model.lista_precio_articulo l
    WHERE l.fecha_baja IS NULL
    ORDER BY l.id ASC
    LIMIT 1
) lpa
JOIN model.articulos art ON art.id = lpa.articulo_id;
