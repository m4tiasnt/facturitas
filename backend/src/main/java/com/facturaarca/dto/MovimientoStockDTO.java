package com.facturaarca.dto;

import com.facturaarca.enums.TipoMovimientoStock;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Date;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MovimientoStockDTO {
    private Long id;
    private Long articuloId;
    private String articuloCodigo;
    private String articuloDenominacion;
    private String unidadMedida;
    private TipoMovimientoStock tipo;
    private BigDecimal cantidad;
    private BigDecimal stockAnterior;
    private BigDecimal stockPosterior;
    private Long facturaVentaId;
    private String facturaNumero;
    private String motivo;
    private String usuario;
    private Date fecha;
}
