package com.facturaarca.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConfiguracionEmisorRequestDTO {

    @NotBlank(message = "El nombre de fantasía es obligatorio")
    @Size(max = 255)
    private String nombreFantasia;

    @NotBlank(message = "La razón social es obligatoria")
    @Size(max = 255)
    private String razonSocial;

    @NotBlank(message = "El CUIT es obligatorio")
    @Size(max = 20)
    @Pattern(regexp = "^(\\d{2}-\\d{8}-\\d|\\d{11})$", message = "El CUIT debe tener 11 dígitos (ej. 20-30456781-4)")
    private String cuit;

    @NotBlank(message = "La condición frente al IVA es obligatoria")
    @Size(max = 60)
    private String condicionIva;

    @Size(max = 100)
    private String ingresosBrutos;

    @Size(max = 20)
    private String inicioActividades;

    @Size(max = 255)
    private String domicilioFiscal;

    @Size(max = 10)
    private String categoriaMonotributo;

    @DecimalMin(value = "0.00", message = "El tope anual no puede ser negativo")
    private BigDecimal topeAnualMonotributo;

    @Size(max = 120)
    private String aliasCbu;

    @Size(max = 180)
    private String titularCuenta;

    private Long puntoVentaDefaultId;
    private Long listaPrecioDefaultId;
}
