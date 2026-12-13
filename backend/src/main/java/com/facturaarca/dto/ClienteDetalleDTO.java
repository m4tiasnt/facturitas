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
public class ClienteDetalleDTO {
    private Long id;
    private String cuitCuil;
    private String denominacion;
    private Long condicionIvaId;
    private String condicionIvaDenominacion;
    private boolean activo;
    private Date fechaBaja;
    private ContactoDTO contacto;
    private DomicilioDTO domicilio;
}
