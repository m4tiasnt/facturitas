-- =======================================================================================
-- V5: Auditoría y Trazabilidad de Actividad (Append-Only Event Ledger)
-- =======================================================================================

CREATE TABLE model.auditoria_eventos (
    id              BIGSERIAL    PRIMARY KEY,
    fecha           TIMESTAMP    NOT NULL DEFAULT NOW(),
    usuario_id      BIGINT       REFERENCES model.usuarios(id),
    usuario_nombre  VARCHAR(120) NOT NULL DEFAULT 'sistema',
    usuario_rol     VARCHAR(30),
    modulo          VARCHAR(40)  NOT NULL,
    accion          VARCHAR(50)  NOT NULL,
    entidad_tipo    VARCHAR(50),
    entidad_id      BIGINT,
    referencia      VARCHAR(160),
    resumen         VARCHAR(500) NOT NULL,
    detalle_json    TEXT,
    severidad       VARCHAR(20)  NOT NULL DEFAULT 'INFO'
);

-- Índices diseñados para los patrones de consulta reales (PostgreSQL B-Tree compuestos)
CREATE INDEX idx_auditoria_fecha_desc
    ON model.auditoria_eventos (fecha DESC, id DESC);

CREATE INDEX idx_auditoria_modulo_fecha
    ON model.auditoria_eventos (modulo, fecha DESC);

CREATE INDEX idx_auditoria_usuario_fecha
    ON model.auditoria_eventos (usuario_id, fecha DESC);

CREATE INDEX idx_auditoria_entidad_fecha
    ON model.auditoria_eventos (entidad_tipo, entidad_id, fecha DESC);

CREATE INDEX idx_auditoria_severidad_fecha
    ON model.auditoria_eventos (severidad, fecha DESC);

-- Backfill inicial desde comprobantes existentes para que el historial arranque poblado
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
LEFT JOIN model.puntos_venta pv ON pv.id = f.punto_venta_id
WHERE f.fecha_baja IS NULL;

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
LEFT JOIN model.clientes cl ON cl.id = c.cliente_id
WHERE c.fecha_baja IS NULL;
