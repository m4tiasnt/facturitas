package com.facturaarca.dto;

import com.facturaarca.enums.CondicionVenta;
import com.facturaarca.enums.EstadoPresupuesto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PresupuestoRequestDTO {
    private Long clienteId;

    @NotNull(message = "La condición frente al IVA es obligatoria")
    private Long condicionIvaId;

    @NotNull(message = "El punto de venta es obligatorio")
    private Long puntoVentaId;

    @NotNull(message = "La moneda es obligatoria")
    private Long tipoMonedaId;

    private Long listaPrecioId;
    private CondicionVenta condicionVenta;
    private LocalDate fechaValidez;
    private EstadoPresupuesto estado;
    private String observaciones;

    @NotEmpty(message = "El presupuesto debe incluir al menos un artículo")
    @Builder.Default
    private List<@NotNull @Valid FacturaVentaDetalleRequestDTO> detalles = new ArrayList<>();
}
