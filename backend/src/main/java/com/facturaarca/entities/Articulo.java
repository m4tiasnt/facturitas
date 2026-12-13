package com.facturaarca.entities;

import jakarta.persistence.*;
import lombok.*;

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
    private Rubro rubro;

    @ManyToOne(fetch = FetchType.LAZY)
    private Marca marca;
}