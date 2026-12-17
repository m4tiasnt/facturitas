package com.facturaarca.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Tipos de comprobante electrónico soportados por WSFEv1 (ARCA / AFIP).
 */
@Getter
@RequiredArgsConstructor
public enum TipoComprobante {
    FACTURA_A(1, "A", "FC A", "Factura A", true, false, false),
    NOTA_DEBITO_A(2, "A", "ND A", "Nota de Débito A", false, false, true),
    NOTA_CREDITO_A(3, "A", "NC A", "Nota de Crédito A", false, true, false),

    FACTURA_B(6, "B", "FC B", "Factura B", true, false, false),
    NOTA_DEBITO_B(7, "B", "ND B", "Nota de Débito B", false, false, true),
    NOTA_CREDITO_B(8, "B", "NC B", "Nota de Crédito B", false, true, false),

    FACTURA_C(11, "C", "FC C", "Factura C", true, false, false),
    NOTA_DEBITO_C(12, "C", "ND C", "Nota de Débito C", false, false, true),
    NOTA_CREDITO_C(13, "C", "NC C", "Nota de Crédito C", false, true, false);

    private final int codigoAfip;
    private final String letra;
    private final String codigoCorto;
    private final String denominacion;
    private final boolean factura;
    private final boolean notaCredito;
    private final boolean notaDebito;

    public boolean discriminaIva() {
        return "A".equals(this.letra);
    }

    public boolean calculaIvaInterno() {
        return "A".equals(this.letra) || "B".equals(this.letra);
    }

    public boolean requiereComprobanteAsociado() {
        return this.notaCredito || this.notaDebito;
    }

    public int getSignoContable() {
        return this.notaCredito ? -1 : 1;
    }

    public TipoComprobante getNotaCreditoCorrespondiente() {
        return switch (this.letra) {
            case "A" -> NOTA_CREDITO_A;
            case "B" -> NOTA_CREDITO_B;
            default -> NOTA_CREDITO_C;
        };
    }

    public TipoComprobante getNotaDebitoCorrespondiente() {
        return switch (this.letra) {
            case "A" -> NOTA_DEBITO_A;
            case "B" -> NOTA_DEBITO_B;
            default -> NOTA_DEBITO_C;
        };
    }

    /**
     * Resuelve la letra oficial de Factura según condición IVA del emisor y del receptor.
     * - Emisor Monotributo / Exento -> siempre Factura C (COD. 011).
     * - Emisor Responsable Inscripto -> Factura A (COD. 001) a RI o Monotributista (RG 5003);
     *   Factura B (COD. 006) a Consumidor Final / Exento / otros.
     */
    public static TipoComprobante resolverFactura(String condicionIvaEmisor, Integer codigoAfipReceptor, String denomReceptor) {
        String emisor = condicionIvaEmisor != null ? condicionIvaEmisor.trim().toUpperCase() : "MONOTRIBUTO";
        boolean emisorRI = emisor.contains("INSCRIPTO") || "RESPONSABLE_INSCRIPTO".equals(emisor);
        if (!emisorRI) {
            return FACTURA_C;
        }
        if (codigoAfipReceptor != null && (codigoAfipReceptor == 1 || codigoAfipReceptor == 6)) {
            return FACTURA_A;
        }
        String rec = denomReceptor != null ? denomReceptor.toLowerCase() : "";
        if (rec.contains("inscripto") || rec.contains("monotribut")) {
            return FACTURA_A;
        }
        return FACTURA_B;
    }
}
