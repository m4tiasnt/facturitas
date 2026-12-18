package com.facturaarca.dto;

import com.facturaarca.enums.TipoMovimientoStock;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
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
public class AjusteStockRequestDTO {

    @NotNull(message = "El artículo es obligatorio")
    private Long articuloId;

    @NotNull(message = "El tipo de movimiento es obligatorio (INGRESO, EGRESO o AJUSTE)")
    private TipoMovimientoStock tipo;

    @NotNull(message = "La cantidad es obligatoria")
    @DecimalMin(value = "0.000", message = "La cantidad no puede ser negativa")
    private BigDecimal cantidad;

    @Size(max = 500, message = "El motivo no puede superar los 500 caracteres")
    private String motivo;
}
