package com.facturaarca.dto;

import com.facturaarca.enums.CondicionVenta;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AbonoMensualDTO {
    private Long id;
    private String nombre;
    private Long clienteId;
    private String clienteDenominacion;
    private String clienteCuitCuil;
    private Long condicionIvaId;
    private String condicionIva;
    private Long puntoVentaId;
    private Integer puntoVentaNumero;
    private String puntoVentaDescripcion;
    private Long tipoMonedaId;
    private String tipoMonedaSimbolo;
    private Long listaPrecioId;
    private String listaPrecioDenominacion;
    private CondicionVenta condicionVenta;
    private String frecuencia;
    private Integer diaEmision;
    private boolean activo;
    private String ultimoPeriodoGenerado;
    private LocalDate proximaFecha;
    private boolean pendientePeriodoActual;
    private BigDecimal importeEstimado;
    private String observaciones;
    private List<DetalleDTO> detalles;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DetalleDTO {
        private Long id;
        private Long articuloId;
        private String codigoArticulo;
        private Long listaPrecioArticuloId;
        private String descripcion;
        private double cantidad;
        private BigDecimal precioUnitario;
        private double porcentajeBonificacion;
        private BigDecimal alicuotaIva;
        private BigDecimal subtotalEstimado;
    }
}
