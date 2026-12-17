package com.facturaarca.entities;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.Date;

@Entity
@Table(name = "configuracion_emisor", schema = "model")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ConfiguracionEmisor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nombre_fantasia", nullable = false)
    @Builder.Default
    private String nombreFantasia = "Facturitas";

    @Column(name = "razon_social", nullable = false)
    @Builder.Default
    private String razonSocial = "Martín Alejandro Gómez";

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String cuit = "20-30456781-4";

    @Column(name = "condicion_iva", nullable = false, length = 60)
    @Builder.Default
    private String condicionIva = "MONOTRIBUTO";

    @Column(name = "ingresos_brutos", nullable = false, length = 100)
    @Builder.Default
    private String ingresosBrutos = "Exento";

    @Column(name = "inicio_actividades", nullable = false, length = 20)
    @Builder.Default
    private String inicioActividades = "01/01/2024";

    @Column(name = "domicilio_fiscal", nullable = false)
    @Builder.Default
    private String domicilioFiscal = "Av. San Martín 1140, Mendoza";

    @Column(name = "categoria_monotributo", length = 10)
    @Builder.Default
    private String categoriaMonotributo = "E";

    @Column(name = "tope_anual_monotributo", precision = 14, scale = 2)
    @Builder.Default
    private BigDecimal topeAnualMonotributo = new BigDecimal("26977793.00");

    @Column(name = "alias_cbu", length = 120)
    private String aliasCbu;

    @Column(name = "titular_cuenta", length = 180)
    private String titularCuenta;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "punto_venta_default_id")
    @ToString.Exclude
    private PuntoVenta puntoVentaDefault;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lista_precio_default_id")
    @ToString.Exclude
    private ListaPrecio listaPrecioDefault;

    @Column(name = "fecha_modificacion", nullable = false)
    @Temporal(TemporalType.TIMESTAMP)
    @Builder.Default
    private Date fechaModificacion = new Date();
}
