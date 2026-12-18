package com.facturaarca.dto;

import com.facturaarca.enums.CondicionVenta;
import com.facturaarca.enums.EstadoCobro;
import com.facturaarca.enums.EstadoFactura;
import com.facturaarca.enums.TipoComprobante;
import com.facturaarca.util.FormatoComprobante;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Date;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FacturaVentaListadoDTO {

    private Long id;
    private Long numero;
    private String numeroComprobante;
    private Date fechaEmision;
    private TipoComprobante tipoComprobante;
    private String tipoComprobanteCodigoCorto;
    private String clienteDenominacion;
    private String clienteCuitCuil;
    private String condicionIva;
    private Integer puntoVentaNumero;
    private String puntoVentaDescripcion;
    private BigDecimal importeTotal;
    private BigDecimal importeSaldo;
    private Long cantidadItems;
    private EstadoFactura estado;
    private CondicionVenta condicionVenta;
    private EstadoCobro estadoCobro;
    private String cae;
    private Long comprobanteAsociadoId;
    private String comprobanteAsociadoNumero;

    /**
     * Constructor JPQL extendido v2.0.
     */
    public FacturaVentaListadoDTO(Long id, Long numero, Date fechaEmision,
                                  TipoComprobante tipoComprobante,
                                  String clienteDenominacion, String clienteCuitCuil, String condicionIva,
                                  Integer puntoVentaNumero, String puntoVentaDescripcion,
                                  BigDecimal importeTotal, BigDecimal importeSaldo,
                                  Long cantidadItems, EstadoFactura estado,
                                  CondicionVenta condicionVenta, EstadoCobro estadoCobro,
                                  String cae, Long comprobanteAsociadoId,
                                  Integer compAsocPv, Long compAsocNum) {
        this.id = id;
        this.numero = numero;
        this.fechaEmision = fechaEmision;
        this.tipoComprobante = tipoComprobante != null ? tipoComprobante : TipoComprobante.FACTURA_C;
        this.tipoComprobanteCodigoCorto = this.tipoComprobante.getCodigoCorto();
        this.clienteDenominacion = clienteDenominacion;
        this.clienteCuitCuil = clienteCuitCuil;
        this.condicionIva = condicionIva;
        this.puntoVentaNumero = puntoVentaNumero;
        this.puntoVentaDescripcion = puntoVentaDescripcion;
        this.importeTotal = importeTotal;
        this.importeSaldo = importeSaldo != null ? importeSaldo : BigDecimal.ZERO;
        this.cantidadItems = cantidadItems;
        this.estado = estado;
        this.condicionVenta = condicionVenta != null ? condicionVenta : CondicionVenta.CONTADO;
        this.estadoCobro = estadoCobro != null ? estadoCobro : EstadoCobro.NO_APLICA;
        this.cae = cae;
        this.comprobanteAsociadoId = comprobanteAsociadoId;
        this.numeroComprobante = (puntoVentaNumero != null && numero != null)
                ? FormatoComprobante.formatearNumeroComprobante(puntoVentaNumero, numero)
                : null;
        this.comprobanteAsociadoNumero = (compAsocPv != null && compAsocNum != null)
                ? FormatoComprobante.formatearNumeroComprobante(compAsocPv, compAsocNum)
                : null;
    }

    /**
     * Constructor compatible con versiones anteriores y pruebas unitarias.
     */
    public FacturaVentaListadoDTO(Long id, Long numero, Date fechaEmision,
                                  String clienteDenominacion, String condicionIva,
                                  Integer puntoVentaNumero, String puntoVentaDescripcion,
                                  BigDecimal importeTotal, Long cantidadItems, EstadoFactura estado) {
        this(id, numero, fechaEmision, TipoComprobante.FACTURA_C, clienteDenominacion, null, condicionIva,
                puntoVentaNumero, puntoVentaDescripcion, importeTotal, BigDecimal.ZERO, cantidadItems,
                estado, CondicionVenta.CONTADO,
                estado == EstadoFactura.AUTORIZADA ? EstadoCobro.COBRADA : EstadoCobro.NO_APLICA,
                null, null, null, null);
    }
}
