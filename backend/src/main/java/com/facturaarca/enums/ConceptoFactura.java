package com.facturaarca.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Concepto fiscal obligatorio en WSFEv1 (1 = Productos, 2 = Servicios, 3 = Productos y Servicios).
 */
@Getter
@RequiredArgsConstructor
public enum ConceptoFactura {
    PRODUCTOS(1, "Productos"),
    SERVICIOS(2, "Servicios"),
    PRODUCTOS_Y_SERVICIOS(3, "Productos y Servicios");

    private final int codigoAfip;
    private final String denominacion;

    public boolean requiereFechasServicio() {
        return this == SERVICIOS || this == PRODUCTOS_Y_SERVICIOS;
    }
}
