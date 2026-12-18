package com.facturaarca.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ActualizacionMasivaPreciosResponseDTO {
    private Long listaPrecioId;
    private String listaPrecioDenominacion;
    private BigDecimal porcentajeAplicado;
    private Integer redondeoMultiplo;
    private boolean aplicado;
    private int cantidadArticulosAfectados;
    private List<ItemCambioDTO> items;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ItemCambioDTO {
        private Long listaPrecioArticuloId;
        private Long articuloId;
        private String codigo;
        private String denominacion;
        private BigDecimal precioAnterior;
        private BigDecimal precioNuevo;
        private BigDecimal diferencia;
    }
}
