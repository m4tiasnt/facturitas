package com.facturaarca.services;

import com.facturaarca.dto.CobroDTO;
import com.facturaarca.dto.CobroRequestDTO;
import com.facturaarca.entities.Cobro;
import com.facturaarca.entities.FacturaVenta;
import com.facturaarca.entities.Usuario;
import com.facturaarca.enums.CondicionVenta;
import com.facturaarca.enums.EstadoCobro;
import com.facturaarca.enums.EstadoFactura;
import com.facturaarca.enums.MedioPago;
import com.facturaarca.enums.TipoComprobante;
import com.facturaarca.repository.ClienteRepository;
import com.facturaarca.repository.CobroRepository;
import com.facturaarca.repository.FacturaVentaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.AuditorAware;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CobroServiceTest {

    @Mock private CobroRepository cobroRepository;
    @Mock private FacturaVentaRepository facturaVentaRepository;
    @Mock private ClienteRepository clienteRepository;
    @Mock private AuditorAware<Usuario> auditorAware;

    private CobroService cobroService;

    @BeforeEach
    void setUp() {
        cobroService = new CobroService(cobroRepository, facturaVentaRepository, clienteRepository, auditorAware);
    }

    @Test
    void cobroParcialYTotalActualizanSaldoYEstadoCobro() {
        FacturaVenta f = FacturaVenta.builder()
                .tipoComprobante(TipoComprobante.FACTURA_C)
                .estado(EstadoFactura.AUTORIZADA)
                .condicionVenta(CondicionVenta.CUENTA_CORRIENTE)
                .estadoCobro(EstadoCobro.PENDIENTE)
                .importeTotal(new BigDecimal("10000.00"))
                .importeCobrado(new BigDecimal("0.00"))
                .importeSaldo(new BigDecimal("10000.00"))
                .build();
        f.setId(10L);

        when(facturaVentaRepository.buscarConDetalles(10L)).thenReturn(Optional.of(f));
        when(cobroRepository.save(any(Cobro.class))).thenAnswer(inv -> {
            Cobro c = inv.getArgument(0);
            c.setId(1L);
            return c;
        });

        CobroDTO c1 = cobroService.registrarCobro(CobroRequestDTO.builder()
                .facturaVentaId(10L).monto(new BigDecimal("4000.00")).medioPago(MedioPago.TRANSFERENCIA).build());

        assertThat(c1.getMonto()).isEqualByComparingTo("4000.00");
        assertThat(f.getImporteSaldo()).isEqualByComparingTo("6000.00");
        assertThat(f.getEstadoCobro()).isEqualTo(EstadoCobro.PARCIAL);

        cobroService.registrarCobro(CobroRequestDTO.builder()
                .facturaVentaId(10L).monto(new BigDecimal("6000.00")).medioPago(MedioPago.EFECTIVO).build());

        assertThat(f.getImporteSaldo()).isEqualByComparingTo("0.00");
        assertThat(f.getEstadoCobro()).isEqualTo(EstadoCobro.COBRADA);
    }

    @Test
    void rechazaCobroQueSuperaSaldoPendiente() {
        FacturaVenta f = FacturaVenta.builder()
                .tipoComprobante(TipoComprobante.FACTURA_C)
                .estado(EstadoFactura.AUTORIZADA)
                .importeTotal(new BigDecimal("5000.00"))
                .importeSaldo(new BigDecimal("2000.00"))
                .build();
        f.setId(11L);
        when(facturaVentaRepository.buscarConDetalles(11L)).thenReturn(Optional.of(f));

        assertThatThrownBy(() -> cobroService.registrarCobro(CobroRequestDTO.builder()
                .facturaVentaId(11L).monto(new BigDecimal("2500.00")).medioPago(MedioPago.EFECTIVO).build()))
                .isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void anularCobroPreservaDescuentoDeNotaDeCreditoAutorizada() {
        FacturaVenta f = FacturaVenta.builder()
                .tipoComprobante(TipoComprobante.FACTURA_C)
                .estado(EstadoFactura.AUTORIZADA)
                .condicionVenta(CondicionVenta.CUENTA_CORRIENTE)
                .estadoCobro(EstadoCobro.COBRADA)
                .importeTotal(new BigDecimal("10000.00"))
                .importeCobrado(new BigDecimal("6000.00"))
                .importeSaldo(new BigDecimal("0.00"))
                .build();
        f.setId(12L);

        Cobro cobro = Cobro.builder()
                .facturaVenta(f)
                .monto(new BigDecimal("6000.00"))
                .medioPago(MedioPago.TRANSFERENCIA)
                .build();
        cobro.setId(99L);

        when(cobroRepository.findById(99L)).thenReturn(Optional.of(cobro));
        when(facturaVentaRepository.sumarNotasCreditoPorComprobanteAsociado(
                org.mockito.ArgumentMatchers.eq(12L), any()))
                .thenReturn(new BigDecimal("4000.00"));

        cobroService.anularCobro(99L);

        // Total 10000 - NC 4000 = saldo pendiente 6000 (no 10000!)
        assertThat(f.getImporteCobrado()).isEqualByComparingTo("0.00");
        assertThat(f.getImporteSaldo()).isEqualByComparingTo("6000.00");
        assertThat(f.getEstadoCobro()).isEqualTo(EstadoCobro.PENDIENTE);
    }
}
