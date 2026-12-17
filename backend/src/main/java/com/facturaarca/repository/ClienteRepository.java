package com.facturaarca.repository;

import com.facturaarca.dto.ClienteDTO;
import com.facturaarca.entities.Cliente;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ClienteRepository extends JpaRepository<Cliente, Long> {

    long countByFechaBajaIsNull();

    boolean existsByCuitCuil(String cuitCuil);

    boolean existsByCuitCuilAndIdNot(String cuitCuil, Long id);

    @EntityGraph(attributePaths = {"contacto", "domicilio", "condicionIva", "listaPrecioDefault"})
    @Query("SELECT c FROM Cliente c WHERE c.id = :id")
    Optional<Cliente> buscarDetallePorId(@Param("id") Long id);

    @EntityGraph(attributePaths = {"contacto", "domicilio", "condicionIva", "listaPrecioDefault"})
    @Query(
        value = "SELECT c FROM Cliente c " +
                "WHERE (:incluirInactivos = true OR c.fechaBaja IS NULL) " +
                "AND (:busqueda = '' " +
                "     OR LOWER(c.denominacion) LIKE LOWER(CONCAT('%', :busqueda, '%')) ESCAPE '!' " +
                "     OR c.cuitCuil LIKE CONCAT('%', :busqueda, '%') ESCAPE '!' " +
                "     OR (:busquedaSinGuiones <> '' AND REPLACE(c.cuitCuil, '-', '') LIKE CONCAT('%', :busquedaSinGuiones, '%') ESCAPE '!')) " +
                "ORDER BY c.denominacion ASC, c.id ASC",
        countQuery = "SELECT COUNT(c.id) FROM Cliente c " +
                "WHERE (:incluirInactivos = true OR c.fechaBaja IS NULL) " +
                "AND (:busqueda = '' " +
                "     OR LOWER(c.denominacion) LIKE LOWER(CONCAT('%', :busqueda, '%')) ESCAPE '!' " +
                "     OR c.cuitCuil LIKE CONCAT('%', :busqueda, '%') ESCAPE '!' " +
                "     OR (:busquedaSinGuiones <> '' AND REPLACE(c.cuitCuil, '-', '') LIKE CONCAT('%', :busquedaSinGuiones, '%') ESCAPE '!'))"
    )
    Page<Cliente> buscarGestion(
            @Param("busqueda") String busqueda,
            @Param("busquedaSinGuiones") String busquedaSinGuiones,
            @Param("incluirInactivos") boolean incluirInactivos,
            Pageable pageable);

    @Query("SELECT new com.facturaarca.dto.ClienteDTO(c.id, c.cuitCuil, c.denominacion, ci.id, ci.denominacion, lp.id, lp.denominacion) " +
           "FROM Cliente c LEFT JOIN c.condicionIva ci LEFT JOIN c.listaPrecioDefault lp " +
           "WHERE c.fechaBaja IS NULL ORDER BY c.denominacion ASC")
    List<ClienteDTO> listarActivos();

    @Query(
        value = "SELECT new com.facturaarca.dto.ClienteDTO(c.id, c.cuitCuil, c.denominacion, ci.id, ci.denominacion, lp.id, lp.denominacion) " +
                "FROM Cliente c LEFT JOIN c.condicionIva ci LEFT JOIN c.listaPrecioDefault lp WHERE c.fechaBaja IS NULL AND " +
                "(:razonSocial = '' OR LOWER(c.denominacion) LIKE LOWER(CONCAT('%', :razonSocial, '%')) ESCAPE '!') AND " +
                "(:cuit = '' OR c.cuitCuil LIKE CONCAT('%', :cuit, '%') ESCAPE '!' OR " +
                " (:cuitSinGuiones <> '' AND REPLACE(c.cuitCuil, '-', '') LIKE CONCAT('%', :cuitSinGuiones, '%') ESCAPE '!'))",
        countQuery = "SELECT COUNT(c.id) FROM Cliente c WHERE c.fechaBaja IS NULL AND " +
                "(:razonSocial = '' OR LOWER(c.denominacion) LIKE LOWER(CONCAT('%', :razonSocial, '%')) ESCAPE '!') AND " +
                "(:cuit = '' OR c.cuitCuil LIKE CONCAT('%', :cuit, '%') ESCAPE '!' OR " +
                " (:cuitSinGuiones <> '' AND REPLACE(c.cuitCuil, '-', '') LIKE CONCAT('%', :cuitSinGuiones, '%') ESCAPE '!'))"
    )
    Page<ClienteDTO> buscarPorCuitYRazonSocial(
            @Param("cuit") String cuit,
            @Param("cuitSinGuiones") String cuitSinGuiones,
            @Param("razonSocial") String razonSocial,
            Pageable pageable);
}
