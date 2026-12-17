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

    private static final BigDecimal CIEN = new BigDecimal("100");
    private static final BigDecimal ZERO_2 = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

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

    @Column(name = "alicuota_iva", nullable = false, precision = 5, scale = 2)
    @Builder.Default
    private BigDecimal alicuotaIva = ZERO_2;

    @Column(name = "importe_neto", precision = 14, scale = 2)
    private BigDecimal importeNeto;

    @Column(name = "importe_iva", precision = 14, scale = 2)
    private BigDecimal importeIva;

    @Column(name = "importe_subtotal", nullable = false, precision = 14, scale = 2)
    private BigDecimal importeSubtotal;

    public void calcularImportes() {
        boolean calculaIva = this.factura != null
                && this.factura.getTipoComprobante() != null
                && this.factura.getTipoComprobante().calculaIvaInterno();
        calcularImportes(calculaIva);
    }

    public void calcularImportes(boolean calculaIvaInterno) {
        double cant = this.cantidad > 0 ? this.cantidad : 1.0;
        this.cantidad = cant;

        if ((this.precioUnitario == null || this.precioUnitario.compareTo(BigDecimal.ZERO) <= 0)
                && this.listaPrecioArticulo != null) {
            this.precioUnitario = this.listaPrecioArticulo.getPrecioVenta();
        }
        BigDecimal precio = this.precioUnitario != null
                ? this.precioUnitario.setScale(2, RoundingMode.HALF_UP)
                : ZERO_2;
        this.precioUnitario = precio;

        double bonif = this.porcentajeBonificacion > 0 ? Math.min(100.0, this.porcentajeBonificacion) : 0.0;
        this.porcentajeBonificacion = bonif;

        BigDecimal factorDescuento = BigDecimal.ONE.subtract(
                BigDecimal.valueOf(bonif).divide(CIEN, 6, RoundingMode.HALF_UP));

        BigDecimal subtotal = BigDecimal.valueOf(cant)
                .multiply(precio)
                .multiply(factorDescuento)
                .setScale(2, RoundingMode.HALF_UP);

        this.importeSubtotal = subtotal;

        if (!calculaIvaInterno) {
            this.alicuotaIva = ZERO_2;
            this.importeNeto = subtotal;
            this.importeIva = ZERO_2;
            return;
        }

        BigDecimal alicuota = this.alicuotaIva != null && this.alicuotaIva.compareTo(BigDecimal.ZERO) >= 0
                ? this.alicuotaIva.setScale(2, RoundingMode.HALF_UP)
                : new BigDecimal("21.00");
        this.alicuotaIva = alicuota;

        if (alicuota.compareTo(BigDecimal.ZERO) <= 0) {
            this.importeNeto = subtotal;
            this.importeIva = ZERO_2;
        } else {
            BigDecimal divisor = BigDecimal.ONE.add(alicuota.divide(CIEN, 6, RoundingMode.HALF_UP));
            BigDecimal neto = subtotal.divide(divisor, 2, RoundingMode.HALF_UP);
            BigDecimal iva = subtotal.subtract(neto).setScale(2, RoundingMode.HALF_UP);
            this.importeNeto = neto;
            this.importeIva = iva;
        }
    }

    public static FacturaVentaDetalle crear(ListaPrecioArticulo lpa, String descripcion,
                                            double cantidad, Double porcentajeBonificacion) {
        return crear(lpa, descripcion, cantidad, porcentajeBonificacion, null, false);
    }

    public static FacturaVentaDetalle crear(ListaPrecioArticulo lpa, String descripcion,
                                            double cantidad, Double porcentajeBonificacion,
                                            BigDecimal alicuotaOverride, boolean calculaIvaInterno) {
        return crear(lpa, descripcion, cantidad, null, porcentajeBonificacion, alicuotaOverride, calculaIvaInterno);
    }

    public static FacturaVentaDetalle crear(ListaPrecioArticulo lpa, String descripcion,
                                            double cantidad, BigDecimal precioUnitarioOverride,
                                            Double porcentajeBonificacion,
                                            BigDecimal alicuotaOverride, boolean calculaIvaInterno) {
        FacturaVentaDetalle detalle = new FacturaVentaDetalle();
        detalle.setListaPrecioArticulo(lpa);
        detalle.setDescripcion(descripcion != null && !descripcion.trim().isEmpty()
                ? descripcion
                : (lpa.getArticulo() != null ? lpa.getArticulo().getDenominacion() : "Detalle"));
        detalle.setCantidad(cantidad > 0 ? cantidad : 1.0);
        BigDecimal precio = (precioUnitarioOverride != null && precioUnitarioOverride.compareTo(BigDecimal.ZERO) > 0)
                ? precioUnitarioOverride
                : lpa.getPrecioVenta();
        detalle.setPrecioUnitario(precio);
        detalle.setPorcentajeBonificacion(porcentajeBonificacion != null ? porcentajeBonificacion : 0.0);
        if (calculaIvaInterno) {
            BigDecimal artAlic = lpa.getArticulo() != null && lpa.getArticulo().getAlicuotaIva() != null
                    ? lpa.getArticulo().getAlicuotaIva()
                    : new BigDecimal("21.00");
            detalle.setAlicuotaIva(alicuotaOverride != null ? alicuotaOverride : artAlic);
        } else {
            detalle.setAlicuotaIva(ZERO_2);
        }
        detalle.calcularImportes(calculaIvaInterno);
        return detalle;
    }
}
