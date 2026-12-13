package com.facturaarca.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MarcaRequestDTO {

    @NotNull(message = "El código de la marca es obligatorio")
    @Positive(message = "El código de la marca debe ser mayor a cero")
    private Integer codigo;

    @NotBlank(message = "La denominación de la marca es obligatoria")
    @Size(max = 255, message = "La denominación no puede superar los 255 caracteres")
    private String denominacion;
}
