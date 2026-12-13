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

    public ClienteDTO(Long id, String cuitCuil, String denominacion) {
        this(id, cuitCuil, denominacion, null, null);
    }
}
