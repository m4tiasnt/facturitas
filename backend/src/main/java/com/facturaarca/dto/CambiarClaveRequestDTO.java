package com.facturaarca.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CambiarClaveRequestDTO {

    @NotBlank(message = "Ingresá tu contraseña actual")
    private String claveActual;

    @NotBlank(message = "Ingresá la nueva contraseña")
    @Size(min = 6, max = 100, message = "La nueva contraseña debe tener entre 6 y 100 caracteres")
    private String claveNueva;
}
