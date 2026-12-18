package com.facturaarca.dto;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmitirNotaCreditoRequestDTO {
    @Size(max = 300, message = "El motivo no puede superar los 300 caracteres")
    private String motivo;
    @Builder.Default
    private boolean autorizarInmediatamente = true;
}
