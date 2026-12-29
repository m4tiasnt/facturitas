-- =======================================================================================
-- V1: Esquema completo de Facturitas v2.0 (schema: model)
-- =======================================================================================

CREATE SCHEMA IF NOT EXISTS model;

-- 1. USUARIOS
CREATE TABLE model.usuarios (
    id                      BIGSERIAL    PRIMARY KEY,
    usuario                 VARCHAR(255) NOT NULL UNIQUE,
    clave                   VARCHAR(255) NOT NULL,
    nombre                  VARCHAR(255) NOT NULL,
    apellido                VARCHAR(255) NOT NULL,
    email                   VARCHAR(255) UNIQUE,
    rol                     VARCHAR(50)  NOT NULL,
    activo                  BOOLEAN      NOT NULL DEFAULT TRUE,
    punto_venta_default_id  BIGINT,
    lista_precio_default_id BIGINT
);

-- 2. CONTACTOS
CREATE TABLE model.contactos (
    id       BIGSERIAL    PRIMARY KEY,
    email    VARCHAR(255),
    telefono VARCHAR(255),
    celular  VARCHAR(255)
);

-- 3. DOMICILIOS
CREATE TABLE model.domicilios (
    id           BIGSERIAL    PRIMARY KEY,
    nombre_calle VARCHAR(255),
    numero_calle VARCHAR(255)
);

-- 4. CONDICIONES IVA
CREATE TABLE model.condiciones_iva (
    id                      BIGSERIAL    PRIMARY KEY,
    fecha_alta              TIMESTAMP    NOT NULL,
    fecha_baja              TIMESTAMP,
    fecha_modificacion      TIMESTAMP    NOT NULL,
    usuario_carga_id        BIGINT       NOT NULL REFERENCES model.usuarios(id),
    usuario_baja_id         BIGINT       REFERENCES model.usuarios(id),
    usuario_modificacion_id BIGINT       NOT NULL REFERENCES model.usuarios(id),
    codigo_afip             INTEGER      NOT NULL UNIQUE,
    denominacion            VARCHAR(255) NOT NULL
);

-- 5. TIPOS MONEDA
CREATE TABLE model.tipos_moneda (
    id                      BIGSERIAL    PRIMARY KEY,
    fecha_alta              TIMESTAMP    NOT NULL,
    fecha_baja              TIMESTAMP,
    fecha_modificacion      TIMESTAMP    NOT NULL,
    usuario_carga_id        BIGINT       NOT NULL REFERENCES model.usuarios(id),
    usuario_baja_id         BIGINT       REFERENCES model.usuarios(id),
    usuario_modificacion_id BIGINT       NOT NULL REFERENCES model.usuarios(id),
    codigo_afip             INTEGER      NOT NULL UNIQUE,
    denominacion            VARCHAR(255) NOT NULL,
    simbolo                 VARCHAR(255) NOT NULL
);

-- 6. PUNTOS DE VENTA
CREATE TABLE model.puntos_venta (
    id                      BIGSERIAL    PRIMARY KEY,
    fecha_alta              TIMESTAMP    NOT NULL,
    fecha_baja              TIMESTAMP,
    fecha_modificacion      TIMESTAMP    NOT NULL,
    usuario_carga_id        BIGINT       NOT NULL REFERENCES model.usuarios(id),
    usuario_baja_id         BIGINT       REFERENCES model.usuarios(id),
    usuario_modificacion_id BIGINT       NOT NULL REFERENCES model.usuarios(id),
    numero                  INTEGER      NOT NULL UNIQUE,
    descripcion             VARCHAR(255),
    tipo_emision            VARCHAR(255),
    domicilio_comercial     VARCHAR(255)
);

-- 7. RUBROS
CREATE TABLE model.rubros (
    id                      BIGSERIAL    PRIMARY KEY,
    fecha_alta              TIMESTAMP    NOT NULL,
    fecha_baja              TIMESTAMP,
    fecha_modificacion      TIMESTAMP    NOT NULL,
    usuario_carga_id        BIGINT       NOT NULL REFERENCES model.usuarios(id),
    usuario_baja_id         BIGINT       REFERENCES model.usuarios(id),
    usuario_modificacion_id BIGINT       NOT NULL REFERENCES model.usuarios(id),
    codigo                  INTEGER      NOT NULL,
    denominacion            VARCHAR(255) NOT NULL
);

-- 8. MARCAS
CREATE TABLE model.marcas (
    id                      BIGSERIAL    PRIMARY KEY,
    fecha_alta              TIMESTAMP    NOT NULL,
    fecha_baja              TIMESTAMP,
    fecha_modificacion      TIMESTAMP    NOT NULL,
    usuario_carga_id        BIGINT       NOT NULL REFERENCES model.usuarios(id),
    usuario_baja_id         BIGINT       REFERENCES model.usuarios(id),
    usuario_modificacion_id BIGINT       NOT NULL REFERENCES model.usuarios(id),
    codigo                  INTEGER      NOT NULL,
    denominacion            VARCHAR(255) NOT NULL
);

-- 9. LISTAS DE PRECIOS
CREATE TABLE model.listas_precio (
    id                      BIGSERIAL    PRIMARY KEY,
    fecha_alta              TIMESTAMP    NOT NULL,
    fecha_baja              TIMESTAMP,
    fecha_modificacion      TIMESTAMP    NOT NULL,
    usuario_carga_id        BIGINT       NOT NULL REFERENCES model.usuarios(id),
    usuario_baja_id         BIGINT       REFERENCES model.usuarios(id),
    usuario_modificacion_id BIGINT       NOT NULL REFERENCES model.usuarios(id),
    codigo                  VARCHAR(255) NOT NULL,
    denominacion            VARCHAR(255) NOT NULL
);

-- 10. CLIENTES
CREATE TABLE model.clientes (
    id                      BIGSERIAL    PRIMARY KEY,
    fecha_alta              TIMESTAMP    NOT NULL,
    fecha_baja              TIMESTAMP,
    fecha_modificacion      TIMESTAMP    NOT NULL,
    usuario_carga_id        BIGINT       NOT NULL REFERENCES model.usuarios(id),
    usuario_baja_id         BIGINT       REFERENCES model.usuarios(id),
    usuario_modificacion_id BIGINT       NOT NULL REFERENCES model.usuarios(id),
    cuit_cuil               VARCHAR(255) NOT NULL UNIQUE,
    denominacion            VARCHAR(255) NOT NULL,
    contacto_id             BIGINT       NOT NULL UNIQUE REFERENCES model.contactos(id),
    domicilio_id            BIGINT       NOT NULL UNIQUE REFERENCES model.domicilios(id),
    condicion_iva_id        BIGINT       REFERENCES model.condiciones_iva(id),
    lista_precio_default_id BIGINT       REFERENCES model.listas_precio(id)
);

-- 11. ARTÍCULOS Y SERVICIOS
CREATE TABLE model.articulos (
    id                      BIGSERIAL      PRIMARY KEY,
    fecha_alta              TIMESTAMP      NOT NULL,
    fecha_baja              TIMESTAMP,
    fecha_modificacion      TIMESTAMP      NOT NULL,
    usuario_carga_id        BIGINT         NOT NULL REFERENCES model.usuarios(id),
    usuario_baja_id         BIGINT         REFERENCES model.usuarios(id),
    usuario_modificacion_id BIGINT         NOT NULL REFERENCES model.usuarios(id),
    codigo                  VARCHAR(255)   NOT NULL UNIQUE,
    denominacion            VARCHAR(255)   NOT NULL,
    rubro_id                BIGINT         REFERENCES model.rubros(id),
    marca_id                BIGINT         REFERENCES model.marcas(id),
    tipo                    VARCHAR(20)    NOT NULL DEFAULT 'PRODUCTO',
    controla_stock          BOOLEAN        NOT NULL DEFAULT TRUE,
    stock_actual            NUMERIC(14, 3) NOT NULL DEFAULT 0.000,
    stock_minimo            NUMERIC(14, 3) NOT NULL DEFAULT 5.000,
    unidad_medida           VARCHAR(30)    NOT NULL DEFAULT 'u.',
    costo                   NUMERIC(14, 2),
    alicuota_iva            NUMERIC(5, 2)  NOT NULL DEFAULT 21.00
);

-- 12. LISTA PRECIO ARTÍCULO
CREATE TABLE model.lista_precio_articulo (
    id                      BIGSERIAL      PRIMARY KEY,
    fecha_alta              TIMESTAMP      NOT NULL,
    fecha_baja              TIMESTAMP,
    fecha_modificacion      TIMESTAMP      NOT NULL,
    usuario_carga_id        BIGINT         NOT NULL REFERENCES model.usuarios(id),
    usuario_baja_id         BIGINT         REFERENCES model.usuarios(id),
    usuario_modificacion_id BIGINT         NOT NULL REFERENCES model.usuarios(id),
    lista_precio_id         BIGINT         NOT NULL REFERENCES model.listas_precio(id),
    articulo_id             BIGINT         NOT NULL REFERENCES model.articulos(id),
    precio_venta            NUMERIC(14, 2) NOT NULL
);

-- 13. CONFIGURACIÓN DEL EMISOR (singleton administrable desde /api/config/emisor)
CREATE TABLE model.configuracion_emisor (
    id                      BIGSERIAL      PRIMARY KEY,
    nombre_fantasia         VARCHAR(255)   NOT NULL DEFAULT 'Facturitas',
    razon_social            VARCHAR(255)   NOT NULL DEFAULT 'Martín Alejandro Gómez',
    cuit                    VARCHAR(20)    NOT NULL DEFAULT '20-30456781-4',
    condicion_iva           VARCHAR(60)    NOT NULL DEFAULT 'MONOTRIBUTO',
    ingresos_brutos         VARCHAR(100)   NOT NULL DEFAULT 'Exento',
    inicio_actividades      VARCHAR(20)    NOT NULL DEFAULT '01/01/2024',
    domicilio_fiscal        VARCHAR(255)   NOT NULL DEFAULT 'Av. San Martín 1140, Mendoza',
    categoria_monotributo   VARCHAR(10),
    tope_anual_monotributo  NUMERIC(14, 2),
    alias_cbu               VARCHAR(120),
    titular_cuenta          VARCHAR(180),
    punto_venta_default_id  BIGINT         REFERENCES model.puntos_venta(id),
    lista_precio_default_id BIGINT         REFERENCES model.listas_precio(id),
    fecha_modificacion      TIMESTAMP      NOT NULL DEFAULT NOW()
);

-- 14. FACTURA VENTA (Facturas A/B/C, Notas de Crédito y Notas de Débito)
CREATE TABLE model.factura_venta (
    id                      BIGSERIAL      PRIMARY KEY,
    fecha_alta              TIMESTAMP      NOT NULL,
    fecha_baja              TIMESTAMP,
    fecha_modificacion      TIMESTAMP      NOT NULL,
    usuario_carga_id        BIGINT         NOT NULL REFERENCES model.usuarios(id),
    usuario_baja_id         BIGINT         REFERENCES model.usuarios(id),
    usuario_modificacion_id BIGINT         NOT NULL REFERENCES model.usuarios(id),
    numero                  BIGINT,
    fecha_emision           TIMESTAMP,
    cliente_id              BIGINT         REFERENCES model.clientes(id),
    condicion_iva_id        BIGINT         NOT NULL REFERENCES model.condiciones_iva(id),
    tipo_moneda_id          BIGINT         NOT NULL REFERENCES model.tipos_moneda(id),
    punto_venta_id          BIGINT         NOT NULL REFERENCES model.puntos_venta(id),
    tipo_comprobante        VARCHAR(30)    NOT NULL DEFAULT 'FACTURA_C',
    concepto                VARCHAR(30)    NOT NULL DEFAULT 'PRODUCTOS',
    fecha_servicio_desde    DATE,
    fecha_servicio_hasta    DATE,
    fecha_vencimiento_pago  DATE,
    condicion_venta         VARCHAR(30)    NOT NULL DEFAULT 'CONTADO',
    estado_cobro            VARCHAR(30)    NOT NULL DEFAULT 'COBRADA',
    comprobante_asociado_id BIGINT         REFERENCES model.factura_venta(id),
    presupuesto_origen_id   BIGINT,
    token_publico           VARCHAR(64),
    importe_cobrado         NUMERIC(14, 2),
    importe_saldo           NUMERIC(14, 2),
    importe_total           NUMERIC(14, 2) NOT NULL,
    cae                     VARCHAR(255),
    cae_fecha_vencimiento   DATE,
    resultado_afip          VARCHAR(255),
    motivo_rechazo          TEXT,
    estado                  VARCHAR(50)    NOT NULL,
    fecha_anulacion         TIMESTAMP,
    observaciones           TEXT
);

-- 15. FACTURA VENTA DETALLE
CREATE TABLE model.factura_venta_detalle (
    id                       BIGSERIAL        PRIMARY KEY,
    factura_venta_id         BIGINT           NOT NULL REFERENCES model.factura_venta(id),
    lista_precio_articulo_id BIGINT           NOT NULL REFERENCES model.lista_precio_articulo(id),
    descripcion              VARCHAR(255),
    cantidad                 DOUBLE PRECISION NOT NULL,
    precio_unitario          NUMERIC(14, 2)   NOT NULL,
    porcentaje_bonificacion  DOUBLE PRECISION NOT NULL DEFAULT 0,
    alicuota_iva             NUMERIC(5, 2)    NOT NULL DEFAULT 0.00,
    importe_neto             NUMERIC(14, 2),
    importe_iva              NUMERIC(14, 2),
    importe_subtotal         NUMERIC(14, 2)   NOT NULL
);

-- 16. MOVIMIENTOS DE STOCK (ledger append-only)
CREATE TABLE model.movimientos_stock (
    id               BIGSERIAL      PRIMARY KEY,
    articulo_id      BIGINT         NOT NULL REFERENCES model.articulos(id),
    tipo             VARCHAR(30)    NOT NULL,
    cantidad         NUMERIC(14, 3) NOT NULL,
    stock_anterior   NUMERIC(14, 3) NOT NULL,
    stock_posterior  NUMERIC(14, 3) NOT NULL,
    factura_venta_id BIGINT         REFERENCES model.factura_venta(id),
    motivo           VARCHAR(500),
    usuario_id       BIGINT         REFERENCES model.usuarios(id),
    fecha            TIMESTAMP      NOT NULL DEFAULT NOW()
);

-- 17. COBROS (pagos totales o parciales sobre comprobantes)
CREATE TABLE model.cobros (
    id               BIGSERIAL      PRIMARY KEY,
    factura_venta_id BIGINT         NOT NULL REFERENCES model.factura_venta(id),
    cliente_id       BIGINT         REFERENCES model.clientes(id),
    fecha            TIMESTAMP      NOT NULL DEFAULT NOW(),
    monto            NUMERIC(14, 2) NOT NULL CHECK (monto > 0),
    medio_pago       VARCHAR(30)    NOT NULL DEFAULT 'EFECTIVO',
    referencia       VARCHAR(255),
    observaciones    TEXT,
    usuario_id       BIGINT         REFERENCES model.usuarios(id),
    fecha_baja       TIMESTAMP
);

-- 18. PRESUPUESTOS / COTIZACIONES
CREATE TABLE model.presupuestos (
    id                      BIGSERIAL      PRIMARY KEY,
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
    factura_generada_id     BIGINT         REFERENCES model.factura_venta(id),
    token_publico           VARCHAR(64),
    fecha_respuesta_cliente TIMESTAMP,
    comentario_cliente      TEXT
);

-- 19. PRESUPUESTO DETALLE
CREATE TABLE model.presupuesto_detalle (
    id                       BIGSERIAL        PRIMARY KEY,
    presupuesto_id           BIGINT           NOT NULL REFERENCES model.presupuestos(id) ON DELETE CASCADE,
    lista_precio_articulo_id BIGINT           NOT NULL REFERENCES model.lista_precio_articulo(id),
    descripcion              VARCHAR(255),
    cantidad                 DOUBLE PRECISION NOT NULL,
    precio_unitario          NUMERIC(14, 2)   NOT NULL,
    porcentaje_bonificacion  DOUBLE PRECISION NOT NULL DEFAULT 0,
    alicuota_iva             NUMERIC(5, 2)    NOT NULL DEFAULT 0.00,
    importe_subtotal         NUMERIC(14, 2)   NOT NULL
);

-- 20. ABONOS MENSUALES (facturación recurrente)
CREATE TABLE model.abonos_mensuales (
    id                      BIGSERIAL    PRIMARY KEY,
    fecha_alta              TIMESTAMP    NOT NULL DEFAULT NOW(),
    fecha_baja              TIMESTAMP,
    fecha_modificacion      TIMESTAMP    NOT NULL DEFAULT NOW(),
    usuario_carga_id        BIGINT       NOT NULL REFERENCES model.usuarios(id),
    usuario_baja_id         BIGINT       REFERENCES model.usuarios(id),
    usuario_modificacion_id BIGINT       NOT NULL REFERENCES model.usuarios(id),
    nombre                  VARCHAR(160) NOT NULL,
    cliente_id              BIGINT       NOT NULL REFERENCES model.clientes(id),
    condicion_iva_id        BIGINT       NOT NULL REFERENCES model.condiciones_iva(id),
    punto_venta_id          BIGINT       NOT NULL REFERENCES model.puntos_venta(id),
    tipo_moneda_id          BIGINT       NOT NULL REFERENCES model.tipos_moneda(id),
    lista_precio_id         BIGINT       REFERENCES model.listas_precio(id),
    condicion_venta         VARCHAR(30)  NOT NULL DEFAULT 'CUENTA_CORRIENTE',
    frecuencia              VARCHAR(20)  NOT NULL DEFAULT 'MENSUAL',
    dia_emision             INTEGER      NOT NULL DEFAULT 1 CHECK (dia_emision BETWEEN 1 AND 28),
    activo                  BOOLEAN      NOT NULL DEFAULT TRUE,
    ultimo_periodo_generado VARCHAR(7),
    proxima_fecha           DATE         NOT NULL DEFAULT CURRENT_DATE,
    observaciones           TEXT
);

-- 21. ABONO DETALLE
CREATE TABLE model.abono_detalle (
    id                       BIGSERIAL        PRIMARY KEY,
    abono_id                 BIGINT           NOT NULL REFERENCES model.abonos_mensuales(id) ON DELETE CASCADE,
    lista_precio_articulo_id BIGINT           NOT NULL REFERENCES model.lista_precio_articulo(id),
    descripcion              VARCHAR(255),
    cantidad                 DOUBLE PRECISION NOT NULL DEFAULT 1,
    porcentaje_bonificacion  DOUBLE PRECISION NOT NULL DEFAULT 0,
    alicuota_iva             NUMERIC(5, 2)    NOT NULL DEFAULT 21.00
);

-- 22. AUDITORÍA DE EVENTOS (ledger append-only)
CREATE TABLE model.auditoria_eventos (
    id             BIGSERIAL    PRIMARY KEY,
    fecha          TIMESTAMP    NOT NULL DEFAULT NOW(),
    usuario_id     BIGINT       REFERENCES model.usuarios(id),
    usuario_nombre VARCHAR(120) NOT NULL DEFAULT 'sistema',
    usuario_rol    VARCHAR(30),
    modulo         VARCHAR(40)  NOT NULL,
    accion         VARCHAR(50)  NOT NULL,
    entidad_tipo   VARCHAR(50),
    entidad_id     BIGINT,
    referencia     VARCHAR(160),
    resumen        VARCHAR(500) NOT NULL,
    detalle_json   TEXT,
    severidad      VARCHAR(20)  NOT NULL DEFAULT 'INFO'
);

-- FKs DIFERIDAS (dependencias circulares)
ALTER TABLE model.usuarios
    ADD CONSTRAINT fk_usuarios_pv_default
        FOREIGN KEY (punto_venta_default_id) REFERENCES model.puntos_venta(id),
    ADD CONSTRAINT fk_usuarios_lp_default
        FOREIGN KEY (lista_precio_default_id) REFERENCES model.listas_precio(id);

ALTER TABLE model.factura_venta
    ADD CONSTRAINT fk_factura_presupuesto_origen
        FOREIGN KEY (presupuesto_origen_id) REFERENCES model.presupuestos(id);

-- =======================================================================================
-- ÍNDICES Y CONSTRAINTS ÚNICOS
-- =======================================================================================

-- Usuarios
CREATE INDEX idx_usuarios_pv_default ON model.usuarios (punto_venta_default_id);
CREATE INDEX idx_usuarios_lp_default ON model.usuarios (lista_precio_default_id);

-- Clientes
CREATE INDEX idx_clientes_denominacion  ON model.clientes (denominacion);
CREATE INDEX idx_clientes_condicion_iva ON model.clientes (condicion_iva_id);
CREATE INDEX idx_clientes_lp_default    ON model.clientes (lista_precio_default_id);

-- Catálogo y stock
CREATE INDEX idx_articulos_denominacion ON model.articulos (denominacion);
CREATE INDEX idx_articulos_stock_bajo   ON model.articulos (controla_stock, stock_actual, stock_minimo) WHERE fecha_baja IS NULL;
CREATE INDEX idx_articulos_rubro        ON model.articulos (rubro_id) WHERE fecha_baja IS NULL;
CREATE INDEX idx_articulos_marca        ON model.articulos (marca_id) WHERE fecha_baja IS NULL;
CREATE INDEX idx_lpa_articulo_lista     ON model.lista_precio_articulo (articulo_id, lista_precio_id);
CREATE INDEX idx_lpa_lista_precio       ON model.lista_precio_articulo (lista_precio_id) WHERE fecha_baja IS NULL;

CREATE UNIQUE INDEX uq_rubros_codigo            ON model.rubros (codigo) WHERE fecha_baja IS NULL;
CREATE UNIQUE INDEX uq_marcas_codigo            ON model.marcas (codigo) WHERE fecha_baja IS NULL;
CREATE UNIQUE INDEX uq_listas_precio_codigo     ON model.listas_precio (LOWER(codigo)) WHERE fecha_baja IS NULL;
CREATE UNIQUE INDEX uq_lpa_articulo_lista_activo ON model.lista_precio_articulo (articulo_id, lista_precio_id) WHERE fecha_baja IS NULL;

-- Comprobantes
CREATE INDEX idx_factura_venta_estado            ON model.factura_venta (estado);
CREATE INDEX idx_factura_venta_fecha_emision     ON model.factura_venta (fecha_emision);
CREATE INDEX idx_factura_venta_cliente           ON model.factura_venta (cliente_id);
CREATE INDEX idx_factura_venta_pv_numero         ON model.factura_venta (punto_venta_id, numero);
CREATE INDEX idx_factura_venta_tipo_comp         ON model.factura_venta (tipo_comprobante);
CREATE INDEX idx_factura_venta_estado_cobro      ON model.factura_venta (estado_cobro) WHERE fecha_baja IS NULL;
CREATE INDEX idx_factura_venta_comp_asoc         ON model.factura_venta (comprobante_asociado_id);
CREATE INDEX idx_factura_presupuesto_origen      ON model.factura_venta (presupuesto_origen_id) WHERE presupuesto_origen_id IS NOT NULL;
CREATE UNIQUE INDEX idx_factura_venta_token_publico ON model.factura_venta (token_publico) WHERE token_publico IS NOT NULL;
CREATE UNIQUE INDEX uq_factura_pv_tipo_numero    ON model.factura_venta (punto_venta_id, tipo_comprobante, numero) WHERE numero IS NOT NULL AND fecha_baja IS NULL;
CREATE INDEX idx_factura_detalle_factura         ON model.factura_venta_detalle (factura_venta_id);

-- Movimientos de stock y cobros
CREATE INDEX idx_mov_stock_articulo_fecha ON model.movimientos_stock (articulo_id, fecha DESC);
CREATE INDEX idx_mov_stock_factura        ON model.movimientos_stock (factura_venta_id);
CREATE INDEX idx_cobros_factura           ON model.cobros (factura_venta_id) WHERE fecha_baja IS NULL;
CREATE INDEX idx_cobros_cliente_fecha     ON model.cobros (cliente_id, fecha DESC) WHERE fecha_baja IS NULL;

-- Presupuestos
CREATE INDEX idx_presupuestos_estado           ON model.presupuestos (estado) WHERE fecha_baja IS NULL;
CREATE INDEX idx_presupuestos_cliente          ON model.presupuestos (cliente_id) WHERE fecha_baja IS NULL;
CREATE INDEX idx_presupuestos_factura_generada ON model.presupuestos (factura_generada_id) WHERE factura_generada_id IS NOT NULL;
CREATE UNIQUE INDEX idx_presupuestos_token_publico ON model.presupuestos (token_publico) WHERE token_publico IS NOT NULL;
CREATE INDEX idx_presupuesto_detalle_presupuesto   ON model.presupuesto_detalle (presupuesto_id);

-- Abonos
CREATE INDEX idx_abonos_activo_proxima ON model.abonos_mensuales (activo, proxima_fecha) WHERE fecha_baja IS NULL;
CREATE INDEX idx_abonos_cliente        ON model.abonos_mensuales (cliente_id) WHERE fecha_baja IS NULL;
CREATE INDEX idx_abono_detalle_abono   ON model.abono_detalle (abono_id);

-- Auditoría
CREATE INDEX idx_auditoria_fecha_desc      ON model.auditoria_eventos (fecha DESC, id DESC);
CREATE INDEX idx_auditoria_modulo_fecha    ON model.auditoria_eventos (modulo, fecha DESC);
CREATE INDEX idx_auditoria_usuario_fecha   ON model.auditoria_eventos (usuario_id, fecha DESC);
CREATE INDEX idx_auditoria_entidad_fecha   ON model.auditoria_eventos (entidad_tipo, entidad_id, fecha DESC);
CREATE INDEX idx_auditoria_severidad_fecha ON model.auditoria_eventos (severidad, fecha DESC);
