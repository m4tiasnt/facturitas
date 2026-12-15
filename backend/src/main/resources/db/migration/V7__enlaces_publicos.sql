-- =======================================================================================
-- V7: Enlaces públicos compartibles (capability URLs) para Presupuestos y Comprobantes
-- =======================================================================================

ALTER TABLE model.presupuestos
    ADD COLUMN token_publico           VARCHAR(64),
    ADD COLUMN fecha_respuesta_cliente TIMESTAMP,
    ADD COLUMN comentario_cliente      TEXT;

CREATE UNIQUE INDEX idx_presupuestos_token_publico
    ON model.presupuestos (token_publico)
    WHERE token_publico IS NOT NULL;

ALTER TABLE model.factura_venta
    ADD COLUMN token_publico VARCHAR(64);

CREATE UNIQUE INDEX idx_factura_venta_token_publico
    ON model.factura_venta (token_publico)
    WHERE token_publico IS NOT NULL;
