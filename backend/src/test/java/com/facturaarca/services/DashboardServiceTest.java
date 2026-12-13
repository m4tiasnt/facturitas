package com.facturaarca.services;

import com.facturaarca.dto.DashboardResumenDTO;
import com.facturaarca.dto.FacturaVentaListadoDTO;
import com.facturaarca.dto.RespuestaPaginadaDTO;
import com.facturaarca.dto.TopClienteDTO;
import com.facturaarca.enums.EstadoFactura;
import com.facturaarca.repository.ArticuloRepository;
import com.facturaarca.repository.ClienteRepository;
import com.facturaarca.repository.FacturaRepository;
import com.facturaarca.repository.FacturaVentaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock private FacturaVentaRepository facturaVentaRepository;
    @Mock private FacturaRepository facturaRepository;
    @Mock private ClienteRepository clienteRepository;
    @Mock private ArticuloRepository articuloRepository;

    @InjectMocks
    private DashboardService dashboardService;

    @Test
    void obtenerResumenArmaKpisYCompletaLosUltimos6Meses() {
        YearMonth referencia = YearMonth.of(2026, 12);

        when(facturaVentaRepository.sumarImporteTotalPorEstadoEntre(eq(EstadoFactura.AUTORIZADA), any(), any()))
                .thenReturn(new BigDecimal("191000.0"));
        when(facturaVentaRepository.sumarImporteTotalPorEstado(EstadoFactura.AUTORIZADA))
                .thenReturn(new BigDecimal("850500.00"));
        when(facturaVentaRepository.countByFechaBajaIsNullAndEstado(EstadoFactura.AUTORIZADA)).thenReturn(18L);
        when(facturaVentaRepository.countByFechaBajaIsNullAndEstado(EstadoFactura.BORRADOR)).thenReturn(6L);
        when(facturaVentaRepository.countByFechaBajaIsNullAndEstado(EstadoFactura.RECHAZADA)).thenReturn(3L);
        when(facturaVentaRepository.countByFechaBajaIsNullAndEstado(EstadoFactura.ANULADA)).thenReturn(3L);
        when(clienteRepository.countByFechaBajaIsNull()).thenReturn(11L);
        when(articuloRepository.countByFechaBajaIsNull()).thenReturn(22L);

        when(facturaVentaRepository.obtenerFacturacionMensual(eq(EstadoFactura.AUTORIZADA), any(), any()))
                .thenReturn(List.of(
                        new Object[]{2026, 8, new BigDecimal("65000.00"), 2L},
                        new Object[]{2026, 12, new BigDecimal("191000.00"), 3L}
                ));

        when(facturaVentaRepository.obtenerTopClientes(EstadoFactura.AUTORIZADA, PageRequest.of(0, 5)))
                .thenReturn(List.of(new TopClienteDTO(1L, "Empresa Demo S.A.", "30-12345678-1", new BigDecimal("250000.00"), 5L)));

        FacturaVentaListadoDTO ultima = FacturaVentaListadoDTO.builder()
                .id(30L).clienteDenominacion("Electrohogar S.A.").estado(EstadoFactura.BORRADOR)
                .importeTotal(new BigDecimal("180000.00")).build();
        when(facturaRepository.buscarFacturasPaginadas(null, null, null, null, null, null, null, null, false, null, 0, 5))
                .thenReturn(RespuestaPaginadaDTO.<FacturaVentaListadoDTO>builder().contenido(List.of(ultima)).build());

        DashboardResumenDTO resumen = dashboardService.obtenerResumen(referencia);

        assertThat(resumen.getTotalFacturadoMesActual()).isEqualByComparingTo("191000.00");
        assertThat(resumen.getTotalFacturadoTotal()).isEqualByComparingTo("850500.00");
        assertThat(resumen.getCantidadAutorizadas()).isEqualTo(18L);
        assertThat(resumen.getCantidadBorradores()).isEqualTo(6L);
        assertThat(resumen.getCantidadRechazadas()).isEqualTo(3L);
        assertThat(resumen.getCantidadAnuladas()).isEqualTo(3L);
        assertThat(resumen.getCantidadClientesActivos()).isEqualTo(11L);
        assertThat(resumen.getCantidadArticulosActivos()).isEqualTo(22L);

        assertThat(resumen.getFacturacionMensual()).hasSize(6);
        assertThat(resumen.getFacturacionMensual().get(0).getMes()).isEqualTo("2026-07");
        assertThat(resumen.getFacturacionMensual().get(0).getTotalFacturado()).isEqualByComparingTo("0.00");
        assertThat(resumen.getFacturacionMensual().get(1).getMes()).isEqualTo("2026-08");
        assertThat(resumen.getFacturacionMensual().get(1).getTotalFacturado()).isEqualByComparingTo("65000.00");
        assertThat(resumen.getFacturacionMensual().get(5).getMes()).isEqualTo("2026-12");
        assertThat(resumen.getFacturacionMensual().get(5).getCantidadFacturas()).isEqualTo(3L);

        assertThat(resumen.getTopClientes()).hasSize(1);
        assertThat(resumen.getUltimasFacturas()).hasSize(1);
    }

    @Test
    void obtenerResumenDevuelveCerosCuandoNoHayDatos() {
        when(facturaVentaRepository.sumarImporteTotalPorEstadoEntre(any(), any(), any())).thenReturn(null);
        when(facturaVentaRepository.sumarImporteTotalPorEstado(any())).thenReturn(null);
        when(facturaVentaRepository.obtenerFacturacionMensual(any(), any(), any())).thenReturn(List.of());
        when(facturaVentaRepository.obtenerTopClientes(any(), any())).thenReturn(List.of());
        when(facturaRepository.buscarFacturasPaginadas(null, null, null, null, null, null, null, null, false, null, 0, 5))
                .thenReturn(RespuestaPaginadaDTO.<FacturaVentaListadoDTO>builder().contenido(List.of()).build());

        DashboardResumenDTO resumen = dashboardService.obtenerResumen(YearMonth.of(2026, 12));

        assertThat(resumen.getTotalFacturadoMesActual()).isEqualByComparingTo("0.00");
        assertThat(resumen.getTotalFacturadoTotal()).isEqualByComparingTo("0.00");
        assertThat(resumen.getFacturacionMensual()).hasSize(6);
    }
}
