package com.facturaarca.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TopClienteDTO {
    private Long clienteId;
    private String denominacion;
    private String cuitCuil;
    private BigDecimal totalFacturado;
    private Long cantidadFacturas;
}
