package com.facturaarca.entities;

import com.facturaarca.enums.TipoMovimientoStock;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.Date;

@Entity
@Table(name = "movimientos_stock", schema = "model")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MovimientoStock {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "articulo_id", nullable = false)
    @ToString.Exclude
    private Articulo articulo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TipoMovimientoStock tipo;

    @Column(nullable = false, precision = 14, scale = 3)
    private BigDecimal cantidad;

    @Column(name = "stock_anterior", nullable = false, precision = 14, scale = 3)
    private BigDecimal stockAnterior;

    @Column(name = "stock_posterior", nullable = false, precision = 14, scale = 3)
    private BigDecimal stockPosterior;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "factura_venta_id")
    @ToString.Exclude
    private FacturaVenta facturaVenta;

    @Column(length = 500)
    private String motivo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id")
    @ToString.Exclude
    private Usuario usuario;

    @Column(nullable = false)
    @Temporal(TemporalType.TIMESTAMP)
    @Builder.Default
    private Date fecha = new Date();
}
