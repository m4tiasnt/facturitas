package com.facturaarca.entities;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Entity
@Table(name = "factura_venta_detalle", schema = "model")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = true, onlyExplicitlyIncluded = true)
@ToString(callSuper = true)
public class FacturaVentaDetalle extends EntityId {

    private static final BigDecimal DIVISOR_IVA_21 = new BigDecimal("1.21");
    private static final BigDecimal CIEN = new BigDecimal("100");

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "factura_venta_id", nullable = false)
    @ToString.Exclude
    private FacturaVenta factura;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lista_precio_articulo_id", nullable = false)
    @ToString.Exclude
    private ListaPrecioArticulo listaPrecioArticulo;

    private String descripcion;

    @Column(nullable = false)
    private double cantidad;

    @Column(name = "precio_unitario", nullable = false, precision = 14, scale = 2)
    private BigDecimal precioUnitario;

    @Column(name = "porcentaje_bonificacion")
    private double porcentajeBonificacion;

    @Column(name = "importe_neto", precision = 14, scale = 2)
    private BigDecimal importeNeto;

    @Column(name = "importe_iva", precision = 14, scale = 2)
    private BigDecimal importeIva;

    @Column(name = "importe_subtotal", nullable = false, precision = 14, scale = 2)
    private BigDecimal importeSubtotal;

    public void calcularImportes() {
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

        double bonif = this.porcentajeBonificacion > 0 ? this.porcentajeBonificacion : 0.0;
        this.porcentajeBonificacion = bonif;

        BigDecimal factorDescuento = BigDecimal.ONE.subtract(
                BigDecimal.valueOf(bonif).divide(CIEN, 6, RoundingMode.HALF_UP));

        BigDecimal subtotal = BigDecimal.valueOf(cant)
                .multiply(precio)
                .multiply(factorDescuento)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal neto = subtotal.divide(DIVISOR_IVA_21, 2, RoundingMode.HALF_UP);
        BigDecimal iva = subtotal.subtract(neto).setScale(2, RoundingMode.HALF_UP);

        this.importeSubtotal = subtotal;
        this.importeNeto = neto;
        this.importeIva = iva;
    }

    public static FacturaVentaDetalle crear(ListaPrecioArticulo lpa, String descripcion, double cantidad, Double porcentajeBonificacion) {
        FacturaVentaDetalle detalle = new FacturaVentaDetalle();
        detalle.setListaPrecioArticulo(lpa);
        detalle.setDescripcion(descripcion != null && !descripcion.trim().isEmpty()
                ? descripcion
                : (lpa.getArticulo() != null ? lpa.getArticulo().getDenominacion() : "Detalle"));
        detalle.setCantidad(cantidad > 0 ? cantidad : 1.0);
        detalle.setPrecioUnitario(lpa.getPrecioVenta());
        detalle.setPorcentajeBonificacion(porcentajeBonificacion != null ? porcentajeBonificacion : 0.0);
        detalle.calcularImportes();
        return detalle;
    }
}
