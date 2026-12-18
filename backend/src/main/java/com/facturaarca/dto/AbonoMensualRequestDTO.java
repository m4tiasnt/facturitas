package com.facturaarca.dto;

import com.facturaarca.enums.CondicionVenta;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AbonoMensualRequestDTO {

    @NotBlank(message = "El nombre del abono es obligatorio")
    @Size(max = 160)
    private String nombre;

    @NotNull(message = "El cliente es obligatorio")
    private Long clienteId;

    @NotNull(message = "La condición frente al IVA es obligatoria")
    private Long condicionIvaId;

    @NotNull(message = "El punto de venta es obligatorio")
    private Long puntoVentaId;

    @NotNull(message = "La moneda es obligatoria")
    private Long tipoMonedaId;

    private Long listaPrecioId;

    private CondicionVenta condicionVenta;

    private String frecuencia;

    @Min(1)
    @Max(28)
    private Integer diaEmision;

    private LocalDate proximaFecha;

    private String observaciones;

    @NotEmpty(message = "Cargá al menos un artículo o servicio en el abono")
    @Valid
    private List<FacturaVentaDetalleRequestDTO> detalles;
}
