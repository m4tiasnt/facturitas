package com.facturaarca.enums;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TipoComprobanteTest {

    @Test
    void monotributoSiempreEmiteFacturaC() {
        assertThat(TipoComprobante.resolverFactura("MONOTRIBUTO", 1, "Responsable Inscripto"))
                .isEqualTo(TipoComprobante.FACTURA_C);
        assertThat(TipoComprobante.resolverFactura("MONOTRIBUTO", 5, "Consumidor Final"))
                .isEqualTo(TipoComprobante.FACTURA_C);
    }

    @Test
    void responsableInscriptoEmiteFacturaAaRiYMonotributoYFacturaBaConsumidorFinal() {
        assertThat(TipoComprobante.resolverFactura("RESPONSABLE_INSCRIPTO", 1, "Responsable Inscripto"))
                .isEqualTo(TipoComprobante.FACTURA_A);
        assertThat(TipoComprobante.resolverFactura("RESPONSABLE_INSCRIPTO", 6, "Responsable Monotributo"))
                .isEqualTo(TipoComprobante.FACTURA_A);
        assertThat(TipoComprobante.resolverFactura("RESPONSABLE_INSCRIPTO", 5, "Consumidor Final"))
                .isEqualTo(TipoComprobante.FACTURA_B);
    }

    @Test
    void notaCreditoCorrespondienteMantieneLetra() {
        assertThat(TipoComprobante.FACTURA_A.getNotaCreditoCorrespondiente()).isEqualTo(TipoComprobante.NOTA_CREDITO_A);
        assertThat(TipoComprobante.FACTURA_B.getNotaCreditoCorrespondiente()).isEqualTo(TipoComprobante.NOTA_CREDITO_B);
        assertThat(TipoComprobante.FACTURA_C.getNotaCreditoCorrespondiente()).isEqualTo(TipoComprobante.NOTA_CREDITO_C);
        assertThat(TipoComprobante.NOTA_CREDITO_C.getCodigoAfip()).isEqualTo(13);
        assertThat(TipoComprobante.NOTA_CREDITO_C.getSignoContable()).isEqualTo(-1);
    }
}
