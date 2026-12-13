package com.facturaarca.entities;

import com.facturaarca.enums.EstadoFactura;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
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
        if (detalles != null) {
            for (FacturaVentaDetalle detalle : detalles) {
                detalle.calcularImportes();
                if (detalle.getImporteSubtotal() != null) {
                    total = total.add(detalle.getImporteSubtotal());
                }
            }
        }
        this.importeTotal = total.setScale(2, RoundingMode.HALF_UP);
        this.importeCobrado = this.importeTotal;
        this.importeSaldo = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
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
        this.fechaModificacion = new Date();
        if (usuarioModificacion != null) {
            this.usuarioModificacion = usuarioModificacion;
        }
    }

    public void rechazar(String motivo, Usuario usuarioModificacion) {
        this.motivoRechazo = motivo;
        this.resultadoAfip = "R";
        this.estado = EstadoFactura.RECHAZADA;
        this.fechaModificacion = new Date();
        if (usuarioModificacion != null) {
            this.usuarioModificacion = usuarioModificacion;
        }
    }

    public void anular(Usuario usuarioModificacion) {
        this.estado = EstadoFactura.ANULADA;
        this.fechaAnulacion = new Date();
        this.fechaModificacion = new Date();
        if (usuarioModificacion != null) {
            this.usuarioModificacion = usuarioModificacion;
        }
    }
}
