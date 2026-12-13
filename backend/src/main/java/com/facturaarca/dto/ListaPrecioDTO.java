package com.facturaarca.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ListaPrecioDTO {
    private Long id;
    private String codigo;
    private String denominacion;
    private boolean activo;

    public ListaPrecioDTO(Long id, String codigo, String denominacion) {
        this(id, codigo, denominacion, true);
    }
}