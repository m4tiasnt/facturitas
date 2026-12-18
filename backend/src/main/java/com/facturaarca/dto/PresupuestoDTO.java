package com.facturaarca.dto;

import com.facturaarca.enums.CondicionVenta;
import com.facturaarca.enums.EstadoPresupuesto;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Date;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PresupuestoDTO {
    private Long id;
    private Long numero;
    private String numeroFormateado;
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
    private LocalDate fechaEmision;
    private LocalDate fechaValidez;
    private BigDecimal importeTotal;
    private EstadoPresupuesto estado;
    private String observaciones;
    private String tokenPublico;
    private Date fechaRespuestaCliente;
    private String comentarioCliente;
    private Long facturaGeneradaId;
    private Date fechaAlta;
    private List<DetalleDTO> detalles;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DetalleDTO {
        private Long id;
        private Long articuloId;
        private String codigoArticulo;
        private String denominacionArticulo;
        private Long listaPrecioArticuloId;
        private String descripcion;
        private double cantidad;
        private BigDecimal precioUnitario;
        private double porcentajeBonificacion;
        private BigDecimal alicuotaIva;
        private BigDecimal importeSubtotal;
    }
}
