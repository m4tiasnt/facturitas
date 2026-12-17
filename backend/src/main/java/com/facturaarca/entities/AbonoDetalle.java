package com.facturaarca.entities;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "abono_detalle", schema = "model")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AbonoDetalle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "abono_id", nullable = false)
    private AbonoMensual abono;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lista_precio_articulo_id", nullable = false)
    private ListaPrecioArticulo listaPrecioArticulo;

    @Column(length = 255)
    private String descripcion;

    @Column(nullable = false)
    @Builder.Default
    private double cantidad = 1.0;

    @Column(name = "porcentaje_bonificacion", nullable = false)
    @Builder.Default
    private double porcentajeBonificacion = 0.0;

    @Column(name = "alicuota_iva", nullable = false, precision = 5, scale = 2)
    @Builder.Default
    private BigDecimal alicuotaIva = new BigDecimal("21.00");
}
