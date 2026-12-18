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
public class ResponderPresupuestoPublicoRequestDTO {

    @NotBlank(message = "Indicá si aceptás o rechazás el presupuesto")
    private String accion; // ACEPTAR | RECHAZAR

    @Size(max = 500, message = "El comentario no puede superar los 500 caracteres")
    private String comentario;
}
