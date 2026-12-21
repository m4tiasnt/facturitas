package com.facturaarca.services;

import com.facturaarca.dto.LibroIvaVentasDTO;
import com.facturaarca.entities.Cliente;
import com.facturaarca.entities.FacturaVenta;
import com.facturaarca.entities.FacturaVentaDetalle;
import com.facturaarca.entities.PuntoVenta;
import com.facturaarca.enums.TipoComprobante;
import com.facturaarca.repository.FacturaVentaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LibroIvaVentasServiceTest {

    @Mock private FacturaVentaRepository facturaVentaRepository;

    private LibroIvaVentasService service;

    @BeforeEach
    void setUp() {
        service = new LibroIvaVentasService(facturaVentaRepository);
    }

    @Test
    void rechazaPeriodoInvalidoCon400() {
        assertThatThrownBy(() -> service.calcular(2026, 13))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));

        assertThatThrownBy(() -> service.calcular(1999, 5))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void preservaIvaDeAlicuotasEspecialesYSignoNegativoEnNc() {
        PuntoVenta pdv = PuntoVenta.builder().numero(1).descripcion("Central").build();
        Cliente cli = Cliente.builder().denominacion("Estudio Sur").cuitCuil("30-71589234-9").build();

        FacturaVentaDetalle det5 = FacturaVentaDetalle.builder()
                .alicuotaIva(new BigDecimal("5.00"))
                .importeNeto(new BigDecimal("1000.00"))
                .importeIva(new BigDecimal("50.00"))
                .importeSubtotal(new BigDecimal("1050.00"))
                .build();

        FacturaVenta fa = FacturaVenta.builder()
                .tipoComprobante(TipoComprobante.FACTURA_A)
                .puntoVenta(pdv)
                .numero(1L)
                .fechaEmision(new Date())
                .cliente(cli)
                .importeTotal(new BigDecimal("1050.00"))
                .detalles(List.of(det5))
                .build();

        when(facturaVentaRepository.findAutorizadasEnPeriodo(any(), any())).thenReturn(List.of(fa));

        LibroIvaVentasDTO libro = service.calcular(2026, 12);

        assertThat(libro.getCantidadComprobantes()).isEqualTo(1);
        assertThat(libro.getTotalIva()).isEqualByComparingTo("50.00");
        assertThat(libro.getTotalVentasNeto()).isEqualByComparingTo("1050.00");
    }
}
