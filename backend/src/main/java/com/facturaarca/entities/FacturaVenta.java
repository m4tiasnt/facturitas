package com.facturaarca.entities;

import com.facturaarca.enums.ConceptoFactura;
import com.facturaarca.enums.CondicionVenta;
import com.facturaarca.enums.EstadoCobro;
import com.facturaarca.enums.EstadoFactura;
import com.facturaarca.enums.TipoComprobante;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Entity
@Table(name = "factura_venta", schema = "model")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = true, onlyExplicitlyIncluded = true)
@ToString(callSuper = true)
public class FacturaVenta extends AuditoriaApp {

    private Long numero;

    @Column(name = "fecha_emision")
    @Temporal(TemporalType.TIMESTAMP)
    private Date fechaEmision;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_comprobante", nullable = false, length = 30)
    @Builder.Default
    private TipoComprobante tipoComprobante = TipoComprobante.FACTURA_C;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    @Builder.Default
    private ConceptoFactura concepto = ConceptoFactura.PRODUCTOS;

    @Column(name = "fecha_servicio_desde")
    private LocalDate fechaServicioDesde;

    @Column(name = "fecha_servicio_hasta")
    private LocalDate fechaServicioHasta;

    @Column(name = "fecha_vencimiento_pago")
    private LocalDate fechaVencimientoPago;

    @Enumerated(EnumType.STRING)
    @Column(name = "condicion_venta", nullable = false, length = 30)
    @Builder.Default
    private CondicionVenta condicionVenta = CondicionVenta.CONTADO;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_cobro", nullable = false, length = 30)
    @Builder.Default
    private EstadoCobro estadoCobro = EstadoCobro.NO_APLICA;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "comprobante_asociado_id")
    @ToString.Exclude
    private FacturaVenta comprobanteAsociado;

    @Column(name = "presupuesto_origen_id")
    private Long presupuestoOrigenId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cliente_id", nullable = true)
    @ToString.Exclude
    private Cliente cliente;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "condicion_iva_id", nullable = false)
    @ToString.Exclude
    private CondicionIva condicionIva;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tipo_moneda_id", nullable = false)
    @ToString.Exclude
    private TipoMoneda tipoMoneda;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "punto_venta_id", nullable = false)
    @ToString.Exclude
    private PuntoVenta puntoVenta;

    @Column(name = "importe_cobrado", precision = 14, scale = 2)
    private BigDecimal importeCobrado;

    @Column(name = "importe_saldo", precision = 14, scale = 2)
    private BigDecimal importeSaldo;

    @Column(name = "importe_total", nullable = false, precision = 14, scale = 2)
    private BigDecimal importeTotal;

    private String cae;

    @Column(name = "cae_fecha_vencimiento")
    @Temporal(TemporalType.DATE)
    private Date caeFechaVencimiento;

    @Column(name = "resultado_afip")
    private String resultadoAfip;

    @Column(name = "motivo_rechazo", columnDefinition = "TEXT")
    private String motivoRechazo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoFactura estado;

    @Column(name = "fecha_anulacion")
    @Temporal(TemporalType.TIMESTAMP)
    private Date fechaAnulacion;

    @Column(columnDefinition = "TEXT")
    private String observaciones;

    @Column(name = "token_publico", length = 64, unique = true)
    private String tokenPublico;

    @OneToMany(mappedBy = "factura", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    @ToString.Exclude
    @Builder.Default
    private List<FacturaVentaDetalle> detalles = new ArrayList<>();

    public void addDetalle(FacturaVentaDetalle detalle) {
        detalles.add(detalle);
        detalle.setFactura(this);
    }

    public void removeDetalle(FacturaVentaDetalle detalle) {
        detalles.remove(detalle);
        detalle.setFactura(null);
    }

    public void clearDetalles() {
        for (FacturaVentaDetalle detalle : new ArrayList<>(this.detalles)) {
            removeDetalle(detalle);
        }
    }

    public void recalcularTotales() {
        BigDecimal total = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        boolean calculaIva = this.tipoComprobante != null && this.tipoComprobante.calculaIvaInterno();
        if (detalles != null) {
            for (FacturaVentaDetalle detalle : detalles) {
                detalle.calcularImportes(calculaIva);
                if (detalle.getImporteSubtotal() != null) {
                    total = total.add(detalle.getImporteSubtotal());
                }
            }
        }
        this.importeTotal = total.setScale(2, RoundingMode.HALF_UP);

        if (this.tipoComprobante != null && this.tipoComprobante.isNotaCredito()) {
            this.importeCobrado = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            this.importeSaldo = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            this.estadoCobro = this.estado == EstadoFactura.AUTORIZADA ? EstadoCobro.ACREDITADA : EstadoCobro.NO_APLICA;
        } else if (this.estado == EstadoFactura.AUTORIZADA) {
            if (this.condicionVenta == CondicionVenta.CUENTA_CORRIENTE) {
                BigDecimal cobrado = this.importeCobrado != null ? this.importeCobrado.setScale(2, RoundingMode.HALF_UP)
                        : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
                this.importeCobrado = cobrado;
                this.importeSaldo = this.importeTotal.subtract(cobrado).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
                actualizarEstadoCobroPorSaldo();
            } else {
                this.importeCobrado = this.importeTotal;
                this.importeSaldo = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
                this.estadoCobro = EstadoCobro.COBRADA;
            }
        } else {
            this.importeCobrado = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            this.importeSaldo = this.condicionVenta == CondicionVenta.CUENTA_CORRIENTE
                    ? this.importeTotal
                    : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            this.estadoCobro = EstadoCobro.NO_APLICA;
        }
    }

    public void actualizarEstadoCobroPorSaldo() {
        if (this.estado != EstadoFactura.AUTORIZADA) {
            this.estadoCobro = EstadoCobro.NO_APLICA;
            return;
        }
        if (this.tipoComprobante != null && this.tipoComprobante.isNotaCredito()) {
            this.estadoCobro = EstadoCobro.ACREDITADA;
            return;
        }
        BigDecimal saldo = this.importeSaldo != null ? this.importeSaldo : BigDecimal.ZERO;
        BigDecimal cobrado = this.importeCobrado != null ? this.importeCobrado : BigDecimal.ZERO;
        if (saldo.compareTo(BigDecimal.ZERO) <= 0) {
            this.estadoCobro = EstadoCobro.COBRADA;
        } else if (cobrado.compareTo(BigDecimal.ZERO) > 0) {
            this.estadoCobro = EstadoCobro.PARCIAL;
        } else {
            this.estadoCobro = EstadoCobro.PENDIENTE;
        }
    }

    public void actualizarDatos(String nuevasObservaciones, Cliente nuevoCliente,
                                CondicionIva nuevaCondicionIva, PuntoVenta nuevoPuntoVenta,
                                TipoMoneda nuevoTipoMoneda, Usuario usuarioModificacion) {
        this.observaciones = (nuevasObservaciones != null && !nuevasObservaciones.isBlank())
                ? nuevasObservaciones.trim()
                : null;
        this.cliente = nuevoCliente;
        if (nuevaCondicionIva != null) {
            this.condicionIva = nuevaCondicionIva;
        }
        if (nuevoPuntoVenta != null) {
            this.puntoVenta = nuevoPuntoVenta;
        }
        if (nuevoTipoMoneda != null) {
            this.tipoMoneda = nuevoTipoMoneda;
        }
        this.fechaModificacion = new Date();
        if (usuarioModificacion != null) {
            this.usuarioModificacion = usuarioModificacion;
        }
    }

    public void autorizar(Long numero, Date fechaEmision, String cae, Date caeFechaVencimiento,
                          Usuario usuarioModificacion) {
        this.numero = numero;
        this.fechaEmision = fechaEmision;
        this.cae = cae;
        this.caeFechaVencimiento = caeFechaVencimiento;
        this.resultadoAfip = "A";
        this.motivoRechazo = null;
        this.estado = EstadoFactura.AUTORIZADA;
        if (this.tipoComprobante != null && this.tipoComprobante.isNotaCredito()) {
            this.importeCobrado = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            this.importeSaldo = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            this.estadoCobro = EstadoCobro.ACREDITADA;
        } else if (this.condicionVenta == CondicionVenta.CUENTA_CORRIENTE) {
            this.importeCobrado = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            this.importeSaldo = this.importeTotal != null ? this.importeTotal : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            this.estadoCobro = EstadoCobro.PENDIENTE;
        } else {
            this.importeCobrado = this.importeTotal != null ? this.importeTotal : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            this.importeSaldo = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            this.estadoCobro = EstadoCobro.COBRADA;
        }
        this.fechaModificacion = new Date();
        if (usuarioModificacion != null) {
            this.usuarioModificacion = usuarioModificacion;
        }
    }

    public void rechazar(String motivo, Usuario usuarioModificacion) {
        this.motivoRechazo = motivo;
        this.resultadoAfip = "R";
        this.estado = EstadoFactura.RECHAZADA;
        this.estadoCobro = EstadoCobro.NO_APLICA;
        this.fechaModificacion = new Date();
        if (usuarioModificacion != null) {
            this.usuarioModificacion = usuarioModificacion;
        }
    }

    public void anular(Usuario usuarioModificacion) {
        this.estado = EstadoFactura.ANULADA;
        this.estadoCobro = EstadoCobro.NO_APLICA;
        this.importeSaldo = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        this.fechaAnulacion = new Date();
        this.fechaModificacion = new Date();
        if (usuarioModificacion != null) {
            this.usuarioModificacion = usuarioModificacion;
        }
    }
}
