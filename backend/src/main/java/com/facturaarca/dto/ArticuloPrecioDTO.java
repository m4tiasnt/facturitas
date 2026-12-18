package com.facturaarca.dto;

import com.facturaarca.enums.TipoArticulo;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ArticuloPrecioDTO {

    private Long id;
    private String codigo;
    private String denominacion;
    private String marca;
    private BigDecimal precioVenta;
    private Long listaPrecioArticuloId;
    private Long listaPrecioId;
    private String listaPrecioDenominacion;

    private TipoArticulo tipo;
    private boolean controlaStock;
    private BigDecimal stockActual;
    private BigDecimal stockMinimo;
    private String unidadMedida;
    private BigDecimal alicuotaIva;

    public ArticuloPrecioDTO(Long id, String codigo, String denominacion, String marca,
                             BigDecimal precioVenta, Long listaPrecioArticuloId,
                             Long listaPrecioId, String listaPrecioDenominacion) {
        this(id, codigo, denominacion, marca, precioVenta, listaPrecioArticuloId,
                listaPrecioId, listaPrecioDenominacion, TipoArticulo.PRODUCTO, true,
                BigDecimal.ZERO, new BigDecimal("5.000"), "u.", new BigDecimal("21.00"));
    }
}
