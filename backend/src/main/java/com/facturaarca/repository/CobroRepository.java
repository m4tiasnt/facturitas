package com.facturaarca.repository;

import com.facturaarca.entities.Cobro;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.Optional;

@Repository
public interface CobroRepository extends JpaRepository<Cobro, Long> {

    @EntityGraph(attributePaths = {"facturaVenta", "facturaVenta.puntoVenta", "facturaVenta.tipoMoneda", "cliente", "cliente.contacto", "usuario"})
    @Query("SELECT c FROM Cobro c WHERE c.id = :id AND c.fechaBaja IS NULL")
    Optional<Cobro> findByIdConRelaciones(@Param("id") Long id);

    @EntityGraph(attributePaths = {"facturaVenta", "facturaVenta.puntoVenta", "cliente", "cliente.contacto", "usuario"})
    @Query("SELECT c FROM Cobro c WHERE c.fechaBaja IS NULL AND c.facturaVenta.id = :facturaId ORDER BY c.fecha DESC, c.id DESC")
    List<Cobro> findActivosByFacturaId(@Param("facturaId") Long facturaId);

    @EntityGraph(attributePaths = {"facturaVenta", "facturaVenta.puntoVenta", "cliente", "cliente.contacto", "usuario"})
    @Query(
        value = "SELECT c FROM Cobro c WHERE c.fechaBaja IS NULL " +
                "AND (:clienteId IS NULL OR c.cliente.id = :clienteId) " +
                "ORDER BY c.fecha DESC, c.id DESC",
        countQuery = "SELECT COUNT(c.id) FROM Cobro c WHERE c.fechaBaja IS NULL " +
                     "AND (:clienteId IS NULL OR c.cliente.id = :clienteId)"
    )
    Page<Cobro> buscarActivos(@Param("clienteId") Long clienteId, Pageable pageable);

    @EntityGraph(attributePaths = {"facturaVenta", "facturaVenta.puntoVenta", "cliente", "cliente.contacto", "usuario"})
    @Query("SELECT c FROM Cobro c WHERE c.fechaBaja IS NULL AND c.cliente.id = :clienteId ORDER BY c.fecha DESC, c.id DESC")
    List<Cobro> findAllActivosByClienteId(@Param("clienteId") Long clienteId);

    @Query("SELECT COALESCE(SUM(c.monto), 0) FROM Cobro c " +
           "WHERE c.fechaBaja IS NULL AND c.facturaVenta.id = :facturaId")
    BigDecimal sumarActivosPorFactura(@Param("facturaId") Long facturaId);

    @Query("SELECT COALESCE(SUM(c.monto), 0) FROM Cobro c " +
           "WHERE c.fechaBaja IS NULL AND c.fecha >= :desde AND c.fecha < :hasta")
    BigDecimal sumarActivosEntre(@Param("desde") Date desde, @Param("hasta") Date hasta);
}
