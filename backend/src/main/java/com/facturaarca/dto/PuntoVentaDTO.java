package com.facturaarca.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PuntoVentaDTO {
    private Long id;
    private int numero;
    private String descripcion;
    private String tipoEmision;
    private String domicilioComercial;
    private boolean activo;
    private Date fechaBaja;

    public PuntoVentaDTO(Long id, int numero, String descripcion) {
        this(id, numero, descripcion, null, null, true, null);
    }
}