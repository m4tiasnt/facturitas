package com.facturaarca.entities;

import com.facturaarca.enums.RolUsuario;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "usuarios", schema = "model")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = true, onlyExplicitlyIncluded = true)
@ToString(callSuper = true)
public class Usuario extends EntityId {

    @Column(nullable = false, unique = true)
    @EqualsAndHashCode.Include
    private String usuario;

    @Column(nullable = false)
    @ToString.Exclude
    private String clave;

    @Column(nullable = false)
    private String nombre;

    @Column(nullable = false)
    private String apellido;

    @Column(unique = true)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RolUsuario rol;

    @Column(nullable = false)
    @Builder.Default
    private boolean activo = true;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "punto_venta_default_id")
    @ToString.Exclude
    private PuntoVenta puntoVentaDefault;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lista_precio_default_id")
    @ToString.Exclude
    private ListaPrecio listaPrecioDefault;
}
