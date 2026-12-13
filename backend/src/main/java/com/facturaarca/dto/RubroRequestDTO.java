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
public class RubroRequestDTO {

    @NotNull(message = "El código del rubro es obligatorio")
    @Positive(message = "El código del rubro debe ser mayor a cero")
    private Integer codigo;

    @NotBlank(message = "La denominación del rubro es obligatoria")
    @Size(max = 255, message = "La denominación no puede superar los 255 caracteres")
    private String denominacion;
}
