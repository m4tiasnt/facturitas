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

/**
 * Vista pública curada de un presupuesto para compartir por enlace (sin costos ni IDs internos).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PresupuestoPublicoDTO {

    private String numeroFormateado;
    private LocalDate fechaEmision;
    private LocalDate fechaValidez;
    private boolean vencido;
    private EstadoPresupuesto estado;
    private boolean puedeResponder;
    private Date fechaRespuestaCliente;
    private String comentarioCliente;

    private CondicionVenta condicionVenta;
    private String tipoMonedaSimbolo;
    private BigDecimal importeTotal;
    private String observaciones;
    private String facturaGeneradaTokenPublico;

    private EmisorPublicoDTO emisor;
    private ClientePublicoDTO cliente;
    private List<ItemPublicoDTO> detalles;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class EmisorPublicoDTO {
        private String nombreFantasia;
        private String razonSocial;
        private String cuit;
        private String condicionIva;
        private String domicilioFiscal;
        private String aliasCbu;
        private String titularCuenta;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ClientePublicoDTO {
        private String denominacion;
        private String cuitCuil;
        private String condicionIva;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ItemPublicoDTO {
        private String descripcion;
        private double cantidad;
        private BigDecimal precioUnitario;
        private double porcentajeBonificacion;
        private BigDecimal importeSubtotal;
    }
}
