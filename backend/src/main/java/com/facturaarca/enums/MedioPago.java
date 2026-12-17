package com.facturaarca.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum MedioPago {
    EFECTIVO("Efectivo"),
    TRANSFERENCIA("Transferencia bancaria"),
    TARJETA_DEBITO("Tarjeta de débito"),
    TARJETA_CREDITO("Tarjeta de crédito"),
    MERCADOPAGO("Mercado Pago / QR"),
    CHEQUE("Cheque"),
    OTRO("Otro");

    private final String denominacion;
}
