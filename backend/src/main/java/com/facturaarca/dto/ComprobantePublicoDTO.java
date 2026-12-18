package com.facturaarca.dto;

import com.facturaarca.enums.CondicionVenta;
import com.facturaarca.enums.EstadoCobro;
import com.facturaarca.enums.TipoComprobante;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Date;
import java.util.List;

/**
 * Vista pública curada de un comprobante fiscal AUTORIZADO para compartir por enlace.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ComprobantePublicoDTO {

    private TipoComprobante tipoComprobante;
    private String tipoComprobanteCodigoCorto;
    private String tipoComprobanteLetra;
    private String numeroComprobante;
    private Date fechaEmision;
    private LocalDate fechaVencimientoPago;
    private CondicionVenta condicionVenta;
    private EstadoCobro estadoCobro;

    private String cae;
    private Date caeFechaVencimiento;
    private String modoArca;
    private String comprobanteAsociadoNumero;

    private String tipoMonedaSimbolo;
    private boolean discriminaIva;
    private BigDecimal importeNeto;
    private BigDecimal importeIva;
    private BigDecimal importeTotal;
    private BigDecimal importeCobrado;
    private BigDecimal importeSaldo;
    private String observaciones;

    private EmisorFiscalPublicoDTO emisor;
    private ClientePublicoDTO cliente;
    private List<ItemPublicoDTO> detalles;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class EmisorFiscalPublicoDTO {
        private String nombreFantasia;
        private String razonSocial;
        private String cuit;
        private String condicionIva;
        private String ingresosBrutos;
        private String inicioActividades;
        private String domicilioFiscal;
        private Integer puntoVentaNumero;
        private String puntoVentaDescripcion;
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
        private BigDecimal alicuotaIva;
        private BigDecimal importeNeto;
        private BigDecimal importeIva;
        private BigDecimal importeSubtotal;
    }
}
