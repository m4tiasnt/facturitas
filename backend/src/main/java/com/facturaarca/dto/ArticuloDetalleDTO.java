package com.facturaarca.dto;

import com.facturaarca.enums.TipoArticulo;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ArticuloDetalleDTO {
    private Long id;
    private String codigo;
    private String denominacion;
    private Long rubroId;
    private String rubroDenominacion;
    private Long marcaId;
    private String marcaDenominacion;
    private TipoArticulo tipo;
    private boolean controlaStock;
    private BigDecimal stockActual;
    private BigDecimal stockMinimo;
    private boolean stockBajo;
    private String unidadMedida;
    private BigDecimal costo;
    private BigDecimal alicuotaIva;
    private boolean activo;
    private Date fechaBaja;

    @Builder.Default
    private List<ListaPrecioArticuloDTO> precios = new ArrayList<>();
}
