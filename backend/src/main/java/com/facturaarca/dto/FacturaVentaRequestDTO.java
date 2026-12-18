package com.facturaarca.dto;

import com.facturaarca.enums.ConceptoFactura;
import com.facturaarca.enums.CondicionVenta;
import com.facturaarca.enums.TipoComprobante;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FacturaVentaRequestDTO {

    private Long clienteId;
    private Long condicionIvaId;
    private Long puntoVentaId;
    private Long tipoMonedaId;
    private TipoComprobante tipoComprobante;
    private ConceptoFactura concepto;
    private LocalDate fechaServicioDesde;
    private LocalDate fechaServicioHasta;
    private LocalDate fechaVencimientoPago;
    private CondicionVenta condicionVenta;
    private Long comprobanteAsociadoId;
    private String observaciones;

    @Builder.Default
    private List<@NotNull(message = "Cada detalle es obligatorio") @Valid FacturaVentaDetalleRequestDTO> detalles =
            new ArrayList<>();
}
