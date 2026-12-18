package com.facturaarca.dto;

import com.facturaarca.enums.MedioPago;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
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
public class CobroRequestDTO {

    @NotNull(message = "El comprobante es obligatorio")
    private Long facturaVentaId;

    @NotNull(message = "El monto es obligatorio")
    @Positive(message = "El monto del cobro debe ser mayor a cero")
    private BigDecimal monto;

    @NotNull(message = "El medio de pago es obligatorio")
    private MedioPago medioPago;

    @Size(max = 255)
    private String referencia;

    private String observaciones;
}
