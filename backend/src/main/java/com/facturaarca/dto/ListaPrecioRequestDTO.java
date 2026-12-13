package com.facturaarca.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ListaPrecioRequestDTO {

    @NotBlank(message = "El código de la lista de precios es obligatorio")
    @Size(max = 255, message = "El código no puede superar los 255 caracteres")
    private String codigo;

    @NotBlank(message = "La denominación de la lista de precios es obligatoria")
    @Size(max = 255, message = "La denominación no puede superar los 255 caracteres")
    private String denominacion;
}
