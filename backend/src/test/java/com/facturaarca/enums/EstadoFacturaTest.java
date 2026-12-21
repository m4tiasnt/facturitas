package com.facturaarca.enums;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;

class EstadoFacturaTest {

    @Test
    void borradorPermiteTodasLasTransiciones() {
        assertThat(EstadoFactura.BORRADOR.esEditable()).isTrue();
        assertThat(EstadoFactura.BORRADOR.esInformable()).isTrue();
        assertThat(EstadoFactura.BORRADOR.esAnulable()).isTrue();
        assertThat(EstadoFactura.BORRADOR.esEliminable()).isTrue();
    }

    @Test
    void rechazadaEsEditableInformableYAnulablePeroNoEliminable() {
        assertThat(EstadoFactura.RECHAZADA.esEditable()).isTrue();
        assertThat(EstadoFactura.RECHAZADA.esInformable()).isTrue();
        assertThat(EstadoFactura.RECHAZADA.esAnulable()).isTrue();
        assertThat(EstadoFactura.RECHAZADA.esEliminable()).isFalse();
    }

    @Test
    void autorizadaEsInmutableFiscalmente() {
        assertThat(EstadoFactura.AUTORIZADA.esEditable()).isFalse();
        assertThat(EstadoFactura.AUTORIZADA.esInformable()).isFalse();
        assertThat(EstadoFactura.AUTORIZADA.esAnulable()).isFalse();
        assertThat(EstadoFactura.AUTORIZADA.esEliminable()).isFalse();
    }

    @ParameterizedTest
    @EnumSource(value = EstadoFactura.class, names = {"EN_PROCESO", "ANULADA"})
    void enProcesoYAnuladaNoPermitenNingunaTransicion(EstadoFactura estado) {
        assertThat(estado.esEditable()).isFalse();
        assertThat(estado.esInformable()).isFalse();
        assertThat(estado.esAnulable()).isFalse();
        assertThat(estado.esEliminable()).isFalse();
    }
}
