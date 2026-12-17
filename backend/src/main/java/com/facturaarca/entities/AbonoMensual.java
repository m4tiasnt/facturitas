package com.facturaarca.entities;

import com.facturaarca.enums.CondicionVenta;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "abonos_mensuales", schema = "model")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AbonoMensual extends AuditoriaApp {

    @Column(nullable = false, length = 160)
    private String nombre;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cliente_id", nullable = false)
    private Cliente cliente;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "condicion_iva_id", nullable = false)
    private CondicionIva condicionIva;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "punto_venta_id", nullable = false)
    private PuntoVenta puntoVenta;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tipo_moneda_id", nullable = false)
    private TipoMoneda tipoMoneda;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lista_precio_id")
    private ListaPrecio listaPrecio;

    @Enumerated(EnumType.STRING)
    @Column(name = "condicion_venta", nullable = false, length = 30)
    @Builder.Default
    private CondicionVenta condicionVenta = CondicionVenta.CUENTA_CORRIENTE;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String frecuencia = "MENSUAL";

    @Column(name = "dia_emision", nullable = false)
    @Builder.Default
    private Integer diaEmision = 1;

    @Column(nullable = false)
    @Builder.Default
    private boolean activo = true;

    @Column(name = "ultimo_periodo_generado", length = 7)
    private String ultimoPeriodoGenerado;

    @Column(name = "proxima_fecha", nullable = false)
    private LocalDate proximaFecha;

    @Column(columnDefinition = "TEXT")
    private String observaciones;

    @OneToMany(mappedBy = "abono", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    @Builder.Default
    private List<AbonoDetalle> detalles = new ArrayList<>();

    public void addDetalle(AbonoDetalle d) {
        d.setAbono(this);
        this.detalles.add(d);
    }

    public void clearDetalles() {
        this.detalles.clear();
    }
}
