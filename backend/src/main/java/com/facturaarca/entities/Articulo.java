package com.facturaarca.entities;

import com.facturaarca.enums.TipoArticulo;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Entity
@Table(name = "articulos", schema = "model")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = true, onlyExplicitlyIncluded = true)
@ToString(callSuper = true)
public class Articulo extends AuditoriaApp {

    @Column(nullable = false)
    private String denominacion;

    @Column(nullable = false, unique = true)
    @EqualsAndHashCode.Include
    private String codigo;

    @ManyToOne(fetch = FetchType.LAZY)
    @ToString.Exclude
    private Rubro rubro;

    @ManyToOne(fetch = FetchType.LAZY)
    @ToString.Exclude
    private Marca marca;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private TipoArticulo tipo = TipoArticulo.PRODUCTO;

    @Column(name = "controla_stock", nullable = false)
    @Builder.Default
    private boolean controlaStock = true;

    @Column(name = "stock_actual", nullable = false, precision = 14, scale = 3)
    @Builder.Default
    private BigDecimal stockActual = BigDecimal.ZERO.setScale(3, RoundingMode.HALF_UP);

    @Column(name = "stock_minimo", nullable = false, precision = 14, scale = 3)
    @Builder.Default
    private BigDecimal stockMinimo = new BigDecimal("5.000");

    @Column(name = "unidad_medida", nullable = false, length = 30)
    @Builder.Default
    private String unidadMedida = "u.";

    @Column(precision = 14, scale = 2)
    private BigDecimal costo;

    @Column(name = "alicuota_iva", nullable = false, precision = 5, scale = 2)
    @Builder.Default
    private BigDecimal alicuotaIva = new BigDecimal("21.00");

    public boolean tieneStockBajo() {
        return controlaStock && stockActual != null && stockMinimo != null
                && stockActual.compareTo(stockMinimo) <= 0;
    }
}
