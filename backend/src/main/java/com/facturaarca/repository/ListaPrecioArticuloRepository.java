package com.facturaarca.repository;

import com.facturaarca.dto.ListaPrecioArticuloDTO;
import com.facturaarca.entities.ListaPrecioArticulo;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ListaPrecioArticuloRepository extends JpaRepository<ListaPrecioArticulo, Long> {

    Optional<ListaPrecioArticulo> findFirstByArticuloIdAndFechaBajaIsNullOrderByIdAsc(Long articuloId);

    @EntityGraph(attributePaths = {"listaPrecio"})
    List<ListaPrecioArticulo> findByArticuloIdOrderByIdAsc(Long articuloId);

    @EntityGraph(attributePaths = {"articulo", "articulo.rubro", "articulo.marca", "listaPrecio"})
    @Query("SELECT lpa FROM ListaPrecioArticulo lpa " +
           "JOIN lpa.articulo a " +
           "WHERE lpa.fechaBaja IS NULL AND a.fechaBaja IS NULL " +
           "AND lpa.listaPrecio.id = :listaPrecioId " +
           "AND (:rubroId IS NULL OR a.rubro.id = :rubroId) " +
           "AND (:marcaId IS NULL OR a.marca.id = :marcaId) " +
           "ORDER BY a.denominacion ASC")
    List<ListaPrecioArticulo> buscarActivosPorListaYFiltros(
            @Param("listaPrecioId") Long listaPrecioId,
            @Param("rubroId") Long rubroId,
            @Param("marcaId") Long marcaId);

    @Query("SELECT new com.facturaarca.dto.ListaPrecioArticuloDTO(" +
           "   lpa.id, lp.id, lp.denominacion, lpa.precioVenta) " +
           "FROM ListaPrecioArticulo lpa " +
           "JOIN lpa.listaPrecio lp " +
           "WHERE lpa.articulo.id = :articuloId " +
           "AND lpa.fechaBaja IS NULL AND lp.fechaBaja IS NULL " +
           "ORDER BY lp.id ASC, lpa.id ASC")
    List<ListaPrecioArticuloDTO> buscarListasPrecioPorArticulo(@Param("articuloId") Long articuloId);

    @Query("SELECT lpa.articulo.id, lpa.id, lp.id, lp.denominacion, lpa.precioVenta " +
           "FROM ListaPrecioArticulo lpa " +
           "JOIN lpa.listaPrecio lp " +
           "WHERE lpa.articulo.id IN :articuloIds " +
           "AND lpa.fechaBaja IS NULL AND lp.fechaBaja IS NULL " +
           "ORDER BY lpa.articulo.id ASC, lp.id ASC, lpa.id ASC")
    List<Object[]> buscarPreciosActivosPorArticulos(@Param("articuloIds") List<Long> articuloIds);
}
