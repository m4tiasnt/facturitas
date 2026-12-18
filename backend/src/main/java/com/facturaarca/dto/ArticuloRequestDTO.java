package com.facturaarca.dto;

import com.facturaarca.enums.TipoArticulo;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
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

    private TipoArticulo tipo;
    private Boolean controlaStock;

    @DecimalMin(value = "0.000", message = "El stock inicial no puede ser negativo")
    private BigDecimal stockActual;

    @DecimalMin(value = "0.000", message = "El stock mínimo no puede ser negativo")
    private BigDecimal stockMinimo;

    @Size(max = 30, message = "La unidad de medida no puede superar los 30 caracteres")
    private String unidadMedida;

    @DecimalMin(value = "0.00", message = "El costo no puede ser negativo")
    private BigDecimal costo;

    @DecimalMin(value = "0.00", message = "La alícuota de IVA no puede ser negativa")
    @DecimalMax(value = "27.00", message = "La alícuota de IVA no puede superar 27%")
    private BigDecimal alicuotaIva;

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
