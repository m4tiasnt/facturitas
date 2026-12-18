package com.facturaarca.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardResumenDTO {
    private BigDecimal totalFacturadoMesActual;
    private BigDecimal totalCobradoMesActual;
    private BigDecimal totalPendienteCobro;
    private BigDecimal totalFacturadoTotal;
    private BigDecimal facturadoUltimos12Meses;
    private String categoriaMonotributo;
    private BigDecimal topeAnualMonotributo;
    private String condicionIvaEmisor;

    private long cantidadAutorizadas;
    private long cantidadBorradores;
    private long cantidadRechazadas;
    private long cantidadAnuladas;
    private long cantidadPendientesCobro;
    private long cantidadPresupuestosActivos;
    private long cantidadArticulosStockBajo;
    private long cantidadClientesActivos;
    private long cantidadArticulosActivos;

    private List<FacturacionMensualDTO> facturacionMensual;
    private List<TopClienteDTO> topClientes;
    private List<FacturaVentaListadoDTO> ultimasFacturas;
}
