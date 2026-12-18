package com.facturaarca.dto;

import com.facturaarca.enums.ConceptoFactura;
import com.facturaarca.enums.CondicionVenta;
import com.facturaarca.enums.EstadoCobro;
import com.facturaarca.enums.EstadoFactura;
import com.facturaarca.enums.TipoComprobante;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Date;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FacturaVentaDTO {

    private Long id;
    private Long numero;
    private String numeroComprobante;
    private Date fechaEmision;

    private TipoComprobante tipoComprobante;
    private String tipoComprobanteCodigoCorto;
    private String tipoComprobanteLetra;
    private Integer tipoComprobanteCodigoAfip;

    private ConceptoFactura concepto;
    private LocalDate fechaServicioDesde;
    private LocalDate fechaServicioHasta;
    private LocalDate fechaVencimientoPago;

    private CondicionVenta condicionVenta;
    private EstadoCobro estadoCobro;

    private Long comprobanteAsociadoId;
    private String comprobanteAsociadoNumero;
    private Long presupuestoOrigenId;

    private Long clienteId;
    private String clienteDenominacion;
    private String clienteCuitCuil;
    private String clienteEmail;
    private String clienteTelefono;

    private Long condicionIvaId;
    private String condicionIva;

    private Long puntoVentaId;
    private Integer puntoVentaNumero;
    private String puntoVentaDescripcion;

    private Long tipoMonedaId;
    private String tipoMoneda;
    private String tipoMonedaSimbolo;

    private BigDecimal importeNeto;
    private BigDecimal importeIva;
    private BigDecimal importeTotal;
    private BigDecimal importeCobrado;
    private BigDecimal importeSaldo;

    private EstadoFactura estado;
    private String cae;
    private Date caeFechaVencimiento;
    private String resultadoAfip;
    private String motivoRechazo;
    private String observaciones;
    private String tokenPublico;

    private Date fechaAlta;
    private Date fechaModificacion;
    private Date fechaAnulacion;
    private String usuarioCargaNombre;
    private String usuarioModificacionNombre;

    private List<FacturaVentaDetalleDTO> detalles;
}
