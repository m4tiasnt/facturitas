package com.facturaarca.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Date;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConfiguracionEmisorDTO {
    private String modoArca;
    private String nombreFantasia;
    private String razonSocial;
    private String cuit;
    private String condicionIva;
    private String ingresosBrutos;
    private String inicioActividades;
    private String domicilioFiscal;
    private String categoriaMonotributo;
    private BigDecimal topeAnualMonotributo;
    private String aliasCbu;
    private String titularCuenta;
    private Long puntoVentaDefaultId;
    private Long listaPrecioDefaultId;
    private Date fechaModificacion;
}
