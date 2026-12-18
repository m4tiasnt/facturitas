package com.facturaarca.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LibroIvaVentasDTO {
    private int anio;
    private int mes;
    private String periodoLabel;
    private int cantidadComprobantes;
    private int cantidadNotasCredito;
    private BigDecimal netoGravado21;
    private BigDecimal iva21;
    private BigDecimal netoGravado105;
    private BigDecimal iva105;
    private BigDecimal netoGravado27;
    private BigDecimal iva27;
    private BigDecimal exentoNoGravado;
    private BigDecimal totalIva;
    private BigDecimal totalVentasNeto;
    private List<FilaDTO> filas;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class FilaDTO {
        private Long facturaId;
        private Date fechaEmision;
        private String tipoComprobanteCodigoCorto;
        private int codigoAfip;
        private int puntoVentaNumero;
        private Long numero;
        private String numeroComprobante;
        private String clienteDenominacion;
        private String clienteCuitCuil;
        private String condicionIva;
        private String cae;
        private boolean esNotaCredito;
        private BigDecimal netoGravado;
        private BigDecimal exentoNoGravado;
        private BigDecimal iva21;
        private BigDecimal iva105;
        private BigDecimal iva27;
        private BigDecimal totalIva;
        private BigDecimal importeTotal;
    }
}
