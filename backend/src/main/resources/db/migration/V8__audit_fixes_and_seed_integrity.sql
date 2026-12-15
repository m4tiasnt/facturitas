-- =======================================================================================
-- V8: Integridad fiscal, correcciones de seed, constraints únicos e índices FK faltantes
-- =======================================================================================

-- 1. Permitir categoria_monotributo y tope_anual_monotributo nulos para RESPONSABLE_INSCRIPTO / EXENTO
ALTER TABLE model.configuracion_emisor
    ALTER COLUMN categoria_monotributo DROP NOT NULL,
    ALTER COLUMN tope_anual_monotributo DROP NOT NULL;

-- Corregir CUIT emisor seed inválido (20-12345678-9 falla Módulo 11 -> 20-30456781-4 válido)
-- y reemplazar dirección placeholder y tope desactualizado de Categoría E
UPDATE model.configuracion_emisor
SET cuit = CASE WHEN cuit = '20-12345678-9' THEN '20-30456781-4' ELSE cuit END,
    domicilio_fiscal = CASE
        WHEN domicilio_fiscal = 'Av. Siempre Viva 123, Mendoza' THEN 'Av. San Martín 1140, Mendoza'
        ELSE domicilio_fiscal
    END,
    tope_anual_monotributo = CASE
        WHEN condicion_iva = 'MONOTRIBUTO' AND categoria_monotributo = 'E' AND tope_anual_monotributo = 24500000.00
        THEN 26977793.00
        ELSE tope_anual_monotributo
    END;

UPDATE model.puntos_venta
SET domicilio_comercial = 'Av. San Martín 1140, Mendoza'
WHERE domicilio_comercial = 'Av. Siempre Viva 123';

-- 2. Corregir inconsistencias en facturas seed no autorizadas (BORRADOR / RECHAZADA / ANULADA no pueden estar cobradas)
UPDATE model.factura_venta
SET importe_cobrado = 0.00,
    importe_saldo   = 0.00,
    estado_cobro    = 'NO_APLICA'
WHERE estado IN ('BORRADOR', 'RECHAZADA', 'ANULADA')
  AND (COALESCE(importe_cobrado, 0) <> 0 OR COALESCE(importe_saldo, 0) <> 0 OR estado_cobro <> 'NO_APLICA');

-- 3. Asegurar que exista un servicio real para abonos mensuales y corregir el abono seed de V6
INSERT INTO model.articulos (
    fecha_alta, fecha_modificacion, codigo, denominacion,
    usuario_carga_id, usuario_modificacion_id, marca_id, rubro_id,
    tipo, controla_stock, stock_actual, stock_minimo, unidad_medida, costo, alicuota_iva
)
SELECT
    CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'SRV001', 'Soporte y mantenimiento mensual',
    1, 1, 1, 7,
    'SERVICIO', FALSE, 0.000, 0.000, 'mes', NULL, 0.00
WHERE NOT EXISTS (SELECT 1 FROM model.articulos WHERE codigo = 'SRV001');

INSERT INTO model.lista_precio_articulo (
    fecha_alta, fecha_modificacion, precio_venta,
    usuario_carga_id, usuario_modificacion_id, articulo_id, lista_precio_id
)
SELECT
    CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 48000.00,
    1, 1, a.id, lp.id
FROM model.articulos a
CROSS JOIN model.listas_precio lp
WHERE a.codigo = 'SRV001'
  AND lp.codigo = 'LP001'
  AND NOT EXISTS (
      SELECT 1 FROM model.lista_precio_articulo lpa
      WHERE lpa.articulo_id = a.id AND lpa.lista_precio_id = lp.id AND lpa.fecha_baja IS NULL
  );

-- Corregir el detalle del abono seed de V6 si quedó apuntando a ART001 (Mouse Inalámbrico)
UPDATE model.abono_detalle ad
SET lista_precio_articulo_id = srv_lpa.id,
    descripcion = 'Soporte y mantenimiento mensual',
    alicuota_iva = 0.00
FROM model.abonos_mensuales ab,
     (
         SELECT lpa.id
         FROM model.lista_precio_articulo lpa
         JOIN model.articulos a ON a.id = lpa.articulo_id
         JOIN model.listas_precio lp ON lp.id = lpa.lista_precio_id
         WHERE a.codigo = 'SRV001' AND lp.codigo = 'LP001' AND lpa.fecha_baja IS NULL
         LIMIT 1
     ) srv_lpa
WHERE ad.abono_id = ab.id
  AND ab.nombre = 'Abono mantenimiento mensual'
  AND ad.descripcion = 'Mouse Inalámbrico';

-- 4. Poblar datos realistas iniciales en cobros, cuenta corriente, movimientos de stock y presupuestos (solo si están vacíos)
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM model.cobros) THEN
        -- Dejar 3 facturas recientes con saldo real en Cuenta Corriente (#20 pendiente, #21 parcial, #24 pendiente)
        UPDATE model.factura_venta
        SET condicion_venta = 'CUENTA_CORRIENTE',
            importe_cobrado = 0.00,
            importe_saldo   = importe_total,
            estado_cobro    = 'PENDIENTE'
        WHERE id IN (20, 24) AND estado = 'AUTORIZADA';

        UPDATE model.factura_venta
        SET condicion_venta = 'CUENTA_CORRIENTE',
            importe_cobrado = 15000.00,
            importe_saldo   = GREATEST(0.00, importe_total - 15000.00),
            estado_cobro    = CASE WHEN importe_total > 15000.00 THEN 'PARCIAL' ELSE 'COBRADA' END
        WHERE id = 21 AND estado = 'AUTORIZADA';

        -- Registrar cobros coherentes para facturas recientes cobradas y el pago parcial de #21
        INSERT INTO model.cobros (factura_venta_id, cliente_id, fecha, monto, medio_pago, referencia, observaciones, usuario_id)
        SELECT f.id, f.cliente_id, COALESCE(f.fecha_emision, CURRENT_TIMESTAMP), f.importe_total, 'TRANSFERENCIA',
               'TRF-' || LPAD(f.id::TEXT, 5, '0'), 'Cobro registrado en apertura de período', 1
        FROM model.factura_venta f
        WHERE f.id IN (13, 14, 18, 19) AND f.estado = 'AUTORIZADA';

        INSERT INTO model.cobros (factura_venta_id, cliente_id, fecha, monto, medio_pago, referencia, observaciones, usuario_id)
        SELECT f.id, f.cliente_id, COALESCE(f.fecha_emision, CURRENT_TIMESTAMP) + INTERVAL '2 days', 15000.00, 'TRANSFERENCIA',
               'TRF-00021-A', 'Anticipo 50% en cuenta corriente', 1
        FROM model.factura_venta f
        WHERE f.id = 21 AND f.estado = 'AUTORIZADA';
    END IF;

    IF NOT EXISTS (SELECT 1 FROM model.movimientos_stock) THEN
        INSERT INTO model.movimientos_stock (articulo_id, tipo, cantidad, stock_anterior, stock_posterior, motivo, usuario_id, fecha)
        SELECT a.id, 'INGRESO', a.stock_actual, 0.000, a.stock_actual,
               'Stock inicial de inventario', 1, CURRENT_TIMESTAMP - INTERVAL '30 days'
        FROM model.articulos a
        WHERE a.fecha_baja IS NULL AND a.controla_stock = TRUE AND a.stock_actual > 0
        ORDER BY a.id ASC
        LIMIT 12;
    END IF;

    IF NOT EXISTS (SELECT 1 FROM model.presupuestos)
       AND EXISTS (SELECT 1 FROM model.clientes WHERE id = 5 AND fecha_baja IS NULL)
       AND EXISTS (SELECT 1 FROM model.lista_precio_articulo WHERE id IN (13, 19, 23)) THEN
        INSERT INTO model.presupuestos (
            fecha_alta, fecha_modificacion, usuario_carga_id, usuario_modificacion_id,
            numero, cliente_id, condicion_iva_id, punto_venta_id, tipo_moneda_id, lista_precio_id,
            condicion_venta, fecha_emision, fecha_validez, importe_total, estado, observaciones
        ) VALUES
        (
            CURRENT_TIMESTAMP - INTERVAL '3 days', CURRENT_TIMESTAMP - INTERVAL '3 days', 1, 1,
            1, 5, 1, 1, 1, 1,
            'CUENTA_CORRIENTE', CURRENT_DATE - 3, CURRENT_DATE + 12, 195000.00, 'ENVIADO',
            'Cotización de equipamiento informático. Validez 15 días.'
        ),
        (
            CURRENT_TIMESTAMP - INTERVAL '1 day', CURRENT_TIMESTAMP - INTERVAL '1 day', 1, 1,
            2, 9, 2, 1, 1, 1,
            'CONTADO', CURRENT_DATE - 1, CURRENT_DATE + 14, 120000.00, 'ACEPTADO',
            'Aceptado por el cliente, listo para convertir a factura.'
        );

        INSERT INTO model.presupuesto_detalle (
            presupuesto_id, lista_precio_articulo_id, descripcion, cantidad,
            precio_unitario, porcentaje_bonificacion, alicuota_iva, importe_subtotal
        )
        SELECT p.id, 13, 'Notebook HP 15', 1, 150000.00, 0, 0.00, 150000.00
        FROM model.presupuestos p WHERE p.numero = 1;

        INSERT INTO model.presupuesto_detalle (
            presupuesto_id, lista_precio_articulo_id, descripcion, cantidad,
            precio_unitario, porcentaje_bonificacion, alicuota_iva, importe_subtotal
        )
        SELECT p.id, 19, 'Impresora HP Laser', 1, 45000.00, 0, 0.00, 45000.00
        FROM model.presupuestos p WHERE p.numero = 1;

        INSERT INTO model.presupuesto_detalle (
            presupuesto_id, lista_precio_articulo_id, descripcion, cantidad,
            precio_unitario, porcentaje_bonificacion, alicuota_iva, importe_subtotal
        )
        SELECT p.id, 23, 'Monitor Samsung 24', 1, 120000.00, 0, 0.00, 120000.00
        FROM model.presupuestos p WHERE p.numero = 2;
    END IF;
END $$;

-- 5. Alinear nullability de auditoría en abonos_mensuales con AuditoriaApp
UPDATE model.abonos_mensuales SET usuario_carga_id = 1 WHERE usuario_carga_id IS NULL;
UPDATE model.abonos_mensuales SET usuario_modificacion_id = 1 WHERE usuario_modificacion_id IS NULL;

ALTER TABLE model.abonos_mensuales
    ALTER COLUMN usuario_carga_id SET NOT NULL,
    ALTER COLUMN usuario_modificacion_id SET NOT NULL;

-- 6. Constraints únicos faltantes y protección contra duplicación fiscal
CREATE UNIQUE INDEX IF NOT EXISTS uq_factura_pv_tipo_numero
    ON model.factura_venta (punto_venta_id, tipo_comprobante, numero)
    WHERE numero IS NOT NULL AND fecha_baja IS NULL;

CREATE UNIQUE INDEX IF NOT EXISTS uq_rubros_codigo
    ON model.rubros (codigo)
    WHERE fecha_baja IS NULL;

CREATE UNIQUE INDEX IF NOT EXISTS uq_marcas_codigo
    ON model.marcas (codigo)
    WHERE fecha_baja IS NULL;

CREATE UNIQUE INDEX IF NOT EXISTS uq_listas_precio_codigo
    ON model.listas_precio (LOWER(codigo))
    WHERE fecha_baja IS NULL;

CREATE UNIQUE INDEX IF NOT EXISTS uq_lpa_articulo_lista_activo
    ON model.lista_precio_articulo (articulo_id, lista_precio_id)
    WHERE fecha_baja IS NULL;

-- 7. Índices de claves foráneas faltantes para consultas paginadas y actualizaciones masivas
CREATE INDEX IF NOT EXISTS idx_articulos_rubro
    ON model.articulos (rubro_id)
    WHERE fecha_baja IS NULL;

CREATE INDEX IF NOT EXISTS idx_articulos_marca
    ON model.articulos (marca_id)
    WHERE fecha_baja IS NULL;

CREATE INDEX IF NOT EXISTS idx_lpa_lista_precio
    ON model.lista_precio_articulo (lista_precio_id)
    WHERE fecha_baja IS NULL;

CREATE INDEX IF NOT EXISTS idx_factura_presupuesto_origen
    ON model.factura_venta (presupuesto_origen_id)
    WHERE presupuesto_origen_id IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_presupuestos_factura_generada
    ON model.presupuestos (factura_generada_id)
    WHERE factura_generada_id IS NOT NULL;
