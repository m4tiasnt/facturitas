package com.facturaarca.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PuntoVentaRequestDTO {

    @NotNull(message = "El número de punto de venta es obligatorio")
    @Min(value = 1, message = "El número de punto de venta debe ser al menos 1")
    @Max(value = 99999, message = "El número de punto de venta no puede superar 99999")
    private Integer numero;

    @NotBlank(message = "La descripción del punto de venta es obligatoria")
    @Size(max = 255, message = "La descripción no puede superar los 255 caracteres")
    private String descripcion;

    @Size(max = 255, message = "El tipo de emisión no puede superar los 255 caracteres")
    private String tipoEmision;

    @Size(max = 255, message = "El domicilio comercial no puede superar los 255 caracteres")
    private String domicilioComercial;
}
