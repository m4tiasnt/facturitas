package com.facturaarca.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum CondicionVenta {
    CONTADO("Contado"),
    CUENTA_CORRIENTE("Cuenta Corriente");

    private final String denominacion;
}
