package com.facturaarca.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ClienteDTO {
    private Long id;
    private String cuitCuil;
    private String denominacion;
    private Long condicionIvaId;
    private String condicionIvaDenominacion;
    private Long listaPrecioDefaultId;
    private String listaPrecioDefaultDenominacion;

    public ClienteDTO(Long id, String cuitCuil, String denominacion) {
        this(id, cuitCuil, denominacion, null, null, null, null);
    }

    public ClienteDTO(Long id, String cuitCuil, String denominacion,
                      Long condicionIvaId, String condicionIvaDenominacion) {
        this(id, cuitCuil, denominacion, condicionIvaId, condicionIvaDenominacion, null, null);
    }
}
