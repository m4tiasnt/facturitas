package com.facturaarca.repository;

import com.facturaarca.entities.Presupuesto;
import com.facturaarca.enums.EstadoPresupuesto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PresupuestoRepository extends JpaRepository<Presupuesto, Long> {

    @EntityGraph(attributePaths = {
            "cliente", "cliente.domicilio", "condicionIva", "puntoVenta",
            "tipoMoneda", "listaPrecio", "facturaGenerada",
            "detalles", "detalles.listaPrecioArticulo",
            "detalles.listaPrecioArticulo.articulo", "detalles.listaPrecioArticulo.listaPrecio"
    })
    @Query("SELECT p FROM Presupuesto p WHERE p.id = :id AND p.fechaBaja IS NULL")
    Optional<Presupuesto> buscarConDetalles(@Param("id") Long id);

    @EntityGraph(attributePaths = {
            "cliente", "cliente.domicilio", "condicionIva", "puntoVenta",
            "tipoMoneda", "listaPrecio", "facturaGenerada",
            "detalles", "detalles.listaPrecioArticulo",
            "detalles.listaPrecioArticulo.articulo", "detalles.listaPrecioArticulo.listaPrecio"
    })
    @Query("SELECT p FROM Presupuesto p WHERE p.tokenPublico = :token AND p.fechaBaja IS NULL")
    Optional<Presupuesto> buscarConDetallesPorTokenPublico(@Param("token") String token);

    boolean existsByTokenPublico(String tokenPublico);

    @Query("SELECT COALESCE(MAX(p.numero), 0) FROM Presupuesto p")
    Long findMaxNumero();

    long countByFechaBajaIsNullAndEstadoIn(java.util.List<EstadoPresupuesto> estados);

    @EntityGraph(attributePaths = {"cliente", "condicionIva", "puntoVenta", "tipoMoneda", "listaPrecio", "facturaGenerada"})
    @Query(
        value = "SELECT p FROM Presupuesto p LEFT JOIN p.cliente c " +
                "WHERE p.fechaBaja IS NULL " +
                "AND (:estado IS NULL OR p.estado = :estado) " +
                "AND (:clienteId IS NULL OR c.id = :clienteId) " +
                "AND (:busqueda = '' " +
                "     OR CAST(p.numero AS string) LIKE CONCAT('%', :busqueda, '%') ESCAPE '!' " +
                "     OR LOWER(COALESCE(c.denominacion, 'Consumidor Final')) LIKE LOWER(CONCAT('%', :busqueda, '%')) ESCAPE '!' " +
                "     OR LOWER(COALESCE(c.cuitCuil, '')) LIKE LOWER(CONCAT('%', :busqueda, '%')) ESCAPE '!') " +
                "ORDER BY p.id DESC",
        countQuery = "SELECT COUNT(p.id) FROM Presupuesto p LEFT JOIN p.cliente c " +
                     "WHERE p.fechaBaja IS NULL " +
                     "AND (:estado IS NULL OR p.estado = :estado) " +
                     "AND (:clienteId IS NULL OR c.id = :clienteId) " +
                     "AND (:busqueda = '' " +
                     "     OR CAST(p.numero AS string) LIKE CONCAT('%', :busqueda, '%') ESCAPE '!' " +
                     "     OR LOWER(COALESCE(c.denominacion, 'Consumidor Final')) LIKE LOWER(CONCAT('%', :busqueda, '%')) ESCAPE '!' " +
                     "     OR LOWER(COALESCE(c.cuitCuil, '')) LIKE LOWER(CONCAT('%', :busqueda, '%')) ESCAPE '!')"
    )
    Page<Presupuesto> buscarPaginado(
            @Param("estado") EstadoPresupuesto estado,
            @Param("clienteId") Long clienteId,
            @Param("busqueda") String busqueda,
            Pageable pageable);
}
