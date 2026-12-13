-- =======================================================================================
-- V1: Esquema inicial de Facturitas v2.0 (schema: model)
-- =======================================================================================

CREATE SCHEMA IF NOT EXISTS model;

-- 1. USUARIOS
CREATE TABLE model.usuarios (
    id          BIGSERIAL PRIMARY KEY,
    usuario     VARCHAR(255) NOT NULL UNIQUE,
    clave       VARCHAR(255) NOT NULL,
    nombre      VARCHAR(255) NOT NULL,
    apellido    VARCHAR(255) NOT NULL,
    email       VARCHAR(255) UNIQUE,
    rol         VARCHAR(50)  NOT NULL,
    activo      BOOLEAN      NOT NULL DEFAULT TRUE
);

-- 2. CONTACTOS
CREATE TABLE model.contactos (
    id          BIGSERIAL PRIMARY KEY,
    email       VARCHAR(255),
    telefono    VARCHAR(255),
    celular     VARCHAR(255)
);

-- 3. DOMICILIOS
CREATE TABLE model.domicilios (
    id           BIGSERIAL PRIMARY KEY,
    nombre_calle VARCHAR(255),
    numero_calle VARCHAR(255)
);

-- 4. CONDICIONES IVA
CREATE TABLE model.condiciones_iva (
    id                      BIGSERIAL PRIMARY KEY,
    fecha_alta              TIMESTAMP    NOT NULL,
    fecha_baja              TIMESTAMP,
    fecha_modificacion      TIMESTAMP    NOT NULL,
    usuario_carga_id        BIGINT       NOT NULL REFERENCES model.usuarios(id),
    usuario_baja_id         BIGINT       REFERENCES model.usuarios(id),
    usuario_modificacion_id BIGINT       NOT NULL REFERENCES model.usuarios(id),
    codigo_afip             INTEGER      NOT NULL UNIQUE,
    denominacion            VARCHAR(255) NOT NULL
);

-- 5. CLIENTES
CREATE TABLE model.clientes (
    id                      BIGSERIAL PRIMARY KEY,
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
    condicion_iva_id        BIGINT       REFERENCES model.condiciones_iva(id)
);

-- 6. TIPOS MONEDA
CREATE TABLE model.tipos_moneda (
    id                      BIGSERIAL PRIMARY KEY,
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

-- 7. PUNTOS DE VENTA
CREATE TABLE model.puntos_venta (
    id                      BIGSERIAL PRIMARY KEY,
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

-- 8. RUBROS
CREATE TABLE model.rubros (
    id                      BIGSERIAL PRIMARY KEY,
    fecha_alta              TIMESTAMP    NOT NULL,
    fecha_baja              TIMESTAMP,
    fecha_modificacion      TIMESTAMP    NOT NULL,
    usuario_carga_id        BIGINT       NOT NULL REFERENCES model.usuarios(id),
    usuario_baja_id         BIGINT       REFERENCES model.usuarios(id),
    usuario_modificacion_id BIGINT       NOT NULL REFERENCES model.usuarios(id),
    codigo                  INTEGER      NOT NULL,
    denominacion            VARCHAR(255) NOT NULL
);

-- 9. MARCAS
CREATE TABLE model.marcas (
    id                      BIGSERIAL PRIMARY KEY,
    fecha_alta              TIMESTAMP    NOT NULL,
    fecha_baja              TIMESTAMP,
    fecha_modificacion      TIMESTAMP    NOT NULL,
    usuario_carga_id        BIGINT       NOT NULL REFERENCES model.usuarios(id),
    usuario_baja_id         BIGINT       REFERENCES model.usuarios(id),
    usuario_modificacion_id BIGINT       NOT NULL REFERENCES model.usuarios(id),
    codigo                  INTEGER      NOT NULL,
    denominacion            VARCHAR(255) NOT NULL
);

-- 10. ARTÍCULOS
CREATE TABLE model.articulos (
    id                      BIGSERIAL PRIMARY KEY,
    fecha_alta              TIMESTAMP    NOT NULL,
    fecha_baja              TIMESTAMP,
    fecha_modificacion      TIMESTAMP    NOT NULL,
    usuario_carga_id        BIGINT       NOT NULL REFERENCES model.usuarios(id),
    usuario_baja_id         BIGINT       REFERENCES model.usuarios(id),
    usuario_modificacion_id BIGINT       NOT NULL REFERENCES model.usuarios(id),
    codigo                  VARCHAR(255) NOT NULL UNIQUE,
    denominacion            VARCHAR(255) NOT NULL,
    rubro_id                BIGINT       REFERENCES model.rubros(id),
    marca_id                BIGINT       REFERENCES model.marcas(id)
);

-- 11. LISTAS DE PRECIOS
CREATE TABLE model.listas_precio (
    id                      BIGSERIAL PRIMARY KEY,
    fecha_alta              TIMESTAMP    NOT NULL,
    fecha_baja              TIMESTAMP,
    fecha_modificacion      TIMESTAMP    NOT NULL,
    usuario_carga_id        BIGINT       NOT NULL REFERENCES model.usuarios(id),
    usuario_baja_id         BIGINT       REFERENCES model.usuarios(id),
    usuario_modificacion_id BIGINT       NOT NULL REFERENCES model.usuarios(id),
    codigo                  VARCHAR(255) NOT NULL,
    denominacion            VARCHAR(255) NOT NULL
);

-- 12. LISTA PRECIO ARTÍCULO
CREATE TABLE model.lista_precio_articulo (
    id                      BIGSERIAL PRIMARY KEY,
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

-- 13. FACTURA VENTA
CREATE TABLE model.factura_venta (
    id                      BIGSERIAL PRIMARY KEY,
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

-- 14. FACTURA VENTA DETALLE
CREATE TABLE model.factura_venta_detalle (
    id                       BIGSERIAL PRIMARY KEY,
    factura_venta_id         BIGINT           NOT NULL REFERENCES model.factura_venta(id),
    lista_precio_articulo_id BIGINT           NOT NULL REFERENCES model.lista_precio_articulo(id),
    descripcion              VARCHAR(255),
    cantidad                 DOUBLE PRECISION NOT NULL,
    precio_unitario          NUMERIC(14, 2)   NOT NULL,
    porcentaje_bonificacion  DOUBLE PRECISION NOT NULL DEFAULT 0,
    importe_neto             NUMERIC(14, 2),
    importe_iva              NUMERIC(14, 2),
    importe_subtotal         NUMERIC(14, 2)   NOT NULL
);

-- ÍNDICES
CREATE INDEX idx_clientes_denominacion ON model.clientes (denominacion);
CREATE INDEX idx_clientes_condicion_iva ON model.clientes (condicion_iva_id);
CREATE INDEX idx_articulos_denominacion ON model.articulos (denominacion);
CREATE INDEX idx_lpa_articulo_lista ON model.lista_precio_articulo (articulo_id, lista_precio_id);
CREATE INDEX idx_factura_venta_estado ON model.factura_venta (estado);
CREATE INDEX idx_factura_venta_fecha_emision ON model.factura_venta (fecha_emision);
CREATE INDEX idx_factura_venta_cliente ON model.factura_venta (cliente_id);
CREATE INDEX idx_factura_venta_pv_numero ON model.factura_venta (punto_venta_id, numero);
CREATE INDEX idx_factura_detalle_factura ON model.factura_venta_detalle (factura_venta_id);
