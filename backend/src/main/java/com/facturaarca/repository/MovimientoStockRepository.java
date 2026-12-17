package com.facturaarca.repository;

import com.facturaarca.entities.MovimientoStock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface MovimientoStockRepository extends JpaRepository<MovimientoStock, Long> {

    @EntityGraph(attributePaths = {"articulo", "usuario", "facturaVenta", "facturaVenta.puntoVenta"})
    @Query(
        value = "SELECT m FROM MovimientoStock m " +
                "WHERE (:articuloId IS NULL OR m.articulo.id = :articuloId) " +
                "ORDER BY m.fecha DESC, m.id DESC",
        countQuery = "SELECT COUNT(m.id) FROM MovimientoStock m " +
                     "WHERE (:articuloId IS NULL OR m.articulo.id = :articuloId)"
    )
    Page<MovimientoStock> buscarPorArticulo(@Param("articuloId") Long articuloId, Pageable pageable);
}
