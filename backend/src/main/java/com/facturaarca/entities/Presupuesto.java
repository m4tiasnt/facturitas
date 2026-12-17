package com.facturaarca.entities;

import com.facturaarca.enums.CondicionVenta;
import com.facturaarca.enums.EstadoPresupuesto;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "presupuestos", schema = "model")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = true, onlyExplicitlyIncluded = true)
@ToString(callSuper = true)
public class Presupuesto extends AuditoriaApp {

    @Column(nullable = false, unique = true)
    private Long numero;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cliente_id")
    @ToString.Exclude
    private Cliente cliente;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "condicion_iva_id", nullable = false)
    @ToString.Exclude
    private CondicionIva condicionIva;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "punto_venta_id", nullable = false)
    @ToString.Exclude
    private PuntoVenta puntoVenta;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tipo_moneda_id", nullable = false)
    @ToString.Exclude
    private TipoMoneda tipoMoneda;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lista_precio_id")
    @ToString.Exclude
    private ListaPrecio listaPrecio;

    @Enumerated(EnumType.STRING)
    @Column(name = "condicion_venta", nullable = false, length = 30)
    @Builder.Default
    private CondicionVenta condicionVenta = CondicionVenta.CONTADO;

    @Column(name = "fecha_emision", nullable = false)
    @Builder.Default
    private LocalDate fechaEmision = LocalDate.now();

    @Column(name = "fecha_validez")
    private LocalDate fechaValidez;

    @Column(name = "importe_total", nullable = false, precision = 14, scale = 2)
    @Builder.Default
    private BigDecimal importeTotal = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    @Builder.Default
    private EstadoPresupuesto estado = EstadoPresupuesto.BORRADOR;

    @Column(columnDefinition = "TEXT")
    private String observaciones;

    @Column(name = "token_publico", length = 64, unique = true)
    private String tokenPublico;

    @Column(name = "fecha_respuesta_cliente")
    @Temporal(TemporalType.TIMESTAMP)
    private java.util.Date fechaRespuestaCliente;

    @Column(name = "comentario_cliente", columnDefinition = "TEXT")
    private String comentarioCliente;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "factura_generada_id")
    @ToString.Exclude
    private FacturaVenta facturaGenerada;

    @OneToMany(mappedBy = "presupuesto", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    @ToString.Exclude
    @Builder.Default
    private List<PresupuestoDetalle> detalles = new ArrayList<>();

    public void addDetalle(PresupuestoDetalle detalle) {
        detalles.add(detalle);
        detalle.setPresupuesto(this);
    }

    public void clearDetalles() {
        for (PresupuestoDetalle d : new ArrayList<>(this.detalles)) {
            d.setPresupuesto(null);
            this.detalles.remove(d);
        }
    }

    public void recalcularTotal() {
        BigDecimal total = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        for (PresupuestoDetalle d : this.detalles) {
            d.calcularSubtotal();
            if (d.getImporteSubtotal() != null) {
                total = total.add(d.getImporteSubtotal());
            }
        }
        this.importeTotal = total.setScale(2, RoundingMode.HALF_UP);
    }
}
