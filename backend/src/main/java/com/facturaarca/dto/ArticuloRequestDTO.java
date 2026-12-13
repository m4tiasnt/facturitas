package com.facturaarca.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ArticuloRequestDTO {

    @NotBlank(message = "El código del artículo es obligatorio")
    @Size(max = 255, message = "El código no puede superar los 255 caracteres")
    private String codigo;

    @NotBlank(message = "La denominación del artículo es obligatoria")
    @Size(max = 255, message = "La denominación no puede superar los 255 caracteres")
    private String denominacion;

    private Long rubroId;
    private Long marcaId;

    @NotNull(message = "La lista de precios del artículo es obligatoria")
    @Builder.Default
    private List<@NotNull(message = "Cada entrada de precio es obligatoria") @Valid PrecioItemRequestDTO> precios =
            new ArrayList<>();

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PrecioItemRequestDTO {
        @NotNull(message = "La lista de precios es obligatoria")
        private Long listaPrecioId;

        @NotNull(message = "El precio de venta es obligatorio")
        @Positive(message = "El precio de venta debe ser mayor a cero")
        private BigDecimal precioVenta;
    }
}
