package com.facturaarca.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Date;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditoriaEventoDTO {
    private Long id;
    private Date fecha;
    private Long usuarioId;
    private String usuarioNombre;
    private String usuarioRol;
    private String modulo;
    private String accion;
    private String entidadTipo;
    private Long entidadId;
    private String referencia;
    private String resumen;
    private String detalleJson;
    private String severidad;
}
