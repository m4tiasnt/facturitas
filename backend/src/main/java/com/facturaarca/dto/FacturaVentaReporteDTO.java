package com.facturaarca.dto;

import com.facturaarca.enums.EstadoFactura;
import com.facturaarca.enums.TipoComprobante;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Date;

/**
 * DTO liviano utilizado para los reportes consolidados en PDF y Excel.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FacturaVentaReporteDTO {
    private Long id;
    private Long numeroFactura;
    private Date fechaEmision;
    private TipoComprobante tipoComprobante;
    private String clienteDenominacion;
    private String condicionIva;
    private Integer puntoVentaNumero;
    private String puntoVentaDescripcion;
    private BigDecimal importeTotal;
    private Long cantidadItems;
    private EstadoFactura estado;

    public FacturaVentaReporteDTO(
            Long id, Long numeroFactura, Date fechaEmision,
            String clienteDenominacion, String condicionIva,
            Integer puntoVentaNumero, String puntoVentaDescripcion,
            BigDecimal importeTotal, Long cantidadItems, EstadoFactura estado) {
        this(id, numeroFactura, fechaEmision, TipoComprobante.FACTURA_C,
                clienteDenominacion, condicionIva, puntoVentaNumero,
                puntoVentaDescripcion, importeTotal, cantidadItems, estado);
    }
}
