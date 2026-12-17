package com.facturaarca.repository;

import com.facturaarca.entities.AbonoMensual;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AbonoMensualRepository extends JpaRepository<AbonoMensual, Long> {

    @EntityGraph(attributePaths = {
            "cliente",
            "condicionIva",
            "puntoVenta",
            "tipoMoneda",
            "listaPrecio",
            "detalles",
            "detalles.listaPrecioArticulo",
            "detalles.listaPrecioArticulo.articulo"
    })
    @Query("SELECT a FROM AbonoMensual a WHERE a.fechaBaja IS NULL ORDER BY a.activo DESC, a.proximaFecha ASC, a.id DESC")
    List<AbonoMensual> listarActivosYPausados();

    @EntityGraph(attributePaths = {
            "cliente",
            "condicionIva",
            "puntoVenta",
            "tipoMoneda",
            "listaPrecio",
            "detalles",
            "detalles.listaPrecioArticulo",
            "detalles.listaPrecioArticulo.articulo"
    })
    @Query("SELECT a FROM AbonoMensual a WHERE a.id = :id AND a.fechaBaja IS NULL")
    Optional<AbonoMensual> buscarConDetalles(@Param("id") Long id);
}
