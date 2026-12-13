package com.facturaarca.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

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
    private boolean activo;
    private Date fechaBaja;

    @Builder.Default
    private List<ListaPrecioArticuloDTO> precios = new ArrayList<>();
}
