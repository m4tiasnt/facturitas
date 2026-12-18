package com.facturaarca.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ActualizacionMasivaPreciosRequestDTO {

    @NotNull(message = "La lista de precios es obligatoria")
    private Long listaPrecioId;

    private Long rubroId;
    private Long marcaId;

    @NotNull(message = "El porcentaje de ajuste es obligatorio")
    @DecimalMin(value = "-90.00", message = "El descuento no puede superar el 90%")
    @DecimalMax(value = "500.00", message = "El aumento no puede superar el 500%")
    private BigDecimal porcentaje;

    /**
     * Múltiplo de redondeo opcional (ej.: 1, 10, 50, 100, 500). Por defecto 1 (sin redondeo grueso).
     */
    @Builder.Default
    private Integer redondeoMultiplo = 1;

    @Builder.Default
    private boolean aplicar = false;
}
