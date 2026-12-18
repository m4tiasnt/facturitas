package com.facturaarca.dto;

import com.facturaarca.enums.TipoArticulo;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FacturaVentaDetalleDTO {

    private Long id;
    private Long articuloId;
    private String codigoArticulo;
    private String denominacionArticulo;
    private Long listaPrecioArticuloId;
    private String listaPrecio;
    private String descripcion;
    private double cantidad;
    private BigDecimal precioUnitario;
    private double porcentajeBonificacion;
    private BigDecimal alicuotaIva;
    private BigDecimal importeNeto;
    private BigDecimal importeIva;
    private BigDecimal importeSubtotal;
    private boolean controlaStock;
    private TipoArticulo articuloTipo;
    private BigDecimal stockActual;
    private String unidadMedida;
}
