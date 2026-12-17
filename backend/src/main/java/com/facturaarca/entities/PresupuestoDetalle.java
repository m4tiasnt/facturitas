package com.facturaarca.entities;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Entity
@Table(name = "presupuesto_detalle", schema = "model")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = true, onlyExplicitlyIncluded = true)
@ToString(callSuper = true)
public class PresupuestoDetalle extends EntityId {

    private static final BigDecimal CIEN = new BigDecimal("100");

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "presupuesto_id", nullable = false)
    @ToString.Exclude
    private Presupuesto presupuesto;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lista_precio_articulo_id", nullable = false)
    @ToString.Exclude
    private ListaPrecioArticulo listaPrecioArticulo;

    private String descripcion;

    @Column(nullable = false)
    private double cantidad;

    @Column(name = "precio_unitario", nullable = false, precision = 14, scale = 2)
    private BigDecimal precioUnitario;

    @Column(name = "porcentaje_bonificacion", nullable = false)
    @Builder.Default
    private double porcentajeBonificacion = 0.0;

    @Column(name = "alicuota_iva", nullable = false, precision = 5, scale = 2)
    @Builder.Default
    private BigDecimal alicuotaIva = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    @Column(name = "importe_subtotal", nullable = false, precision = 14, scale = 2)
    private BigDecimal importeSubtotal;

    public void calcularSubtotal() {
        double cant = this.cantidad > 0 ? this.cantidad : 1.0;
        this.cantidad = cant;
        if ((this.precioUnitario == null || this.precioUnitario.compareTo(BigDecimal.ZERO) <= 0)
                && this.listaPrecioArticulo != null) {
            this.precioUnitario = this.listaPrecioArticulo.getPrecioVenta();
        }
        BigDecimal precio = this.precioUnitario != null
                ? this.precioUnitario.setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        this.precioUnitario = precio;
        double bonif = Math.max(0.0, Math.min(100.0, this.porcentajeBonificacion));
        this.porcentajeBonificacion = bonif;
        BigDecimal factor = BigDecimal.ONE.subtract(
                BigDecimal.valueOf(bonif).divide(CIEN, 6, RoundingMode.HALF_UP));
        this.importeSubtotal = BigDecimal.valueOf(cant)
                .multiply(precio)
                .multiply(factor)
                .setScale(2, RoundingMode.HALF_UP);
    }
}
