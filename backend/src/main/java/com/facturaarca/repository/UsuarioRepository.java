package com.facturaarca.repository;

import com.facturaarca.dto.UsuarioDTO;
import com.facturaarca.entities.Usuario;
import com.facturaarca.enums.RolUsuario;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    @EntityGraph(attributePaths = {"puntoVentaDefault", "listaPrecioDefault"})
    Optional<Usuario> findByUsuario(String usuario);

    boolean existsByUsuario(String usuario);

    boolean existsByUsuarioIgnoreCase(String usuario);

    boolean existsByEmail(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    @Query(
        value = "SELECT new com.facturaarca.dto.UsuarioDTO(" +
                "u.id, u.usuario, u.nombre, u.apellido, u.email, u.rol, u.activo, pv.id, lp.id) " +
                "FROM Usuario u LEFT JOIN u.puntoVentaDefault pv LEFT JOIN u.listaPrecioDefault lp " +
                "WHERE (:busqueda = '' " +
                "   OR LOWER(u.usuario) LIKE LOWER(CONCAT('%', :busqueda, '%')) ESCAPE '!' " +
                "   OR LOWER(u.nombre) LIKE LOWER(CONCAT('%', :busqueda, '%')) ESCAPE '!' " +
                "   OR LOWER(u.apellido) LIKE LOWER(CONCAT('%', :busqueda, '%')) ESCAPE '!' " +
                "   OR LOWER(COALESCE(u.email, '')) LIKE LOWER(CONCAT('%', :busqueda, '%')) ESCAPE '!') " +
                "AND (:rol IS NULL OR u.rol = :rol) " +
                "AND (:activo IS NULL OR u.activo = :activo) " +
                "ORDER BY u.id ASC",
        countQuery = "SELECT COUNT(u.id) FROM Usuario u " +
                "WHERE (:busqueda = '' " +
                "   OR LOWER(u.usuario) LIKE LOWER(CONCAT('%', :busqueda, '%')) ESCAPE '!' " +
                "   OR LOWER(u.nombre) LIKE LOWER(CONCAT('%', :busqueda, '%')) ESCAPE '!' " +
                "   OR LOWER(u.apellido) LIKE LOWER(CONCAT('%', :busqueda, '%')) ESCAPE '!' " +
                "   OR LOWER(COALESCE(u.email, '')) LIKE LOWER(CONCAT('%', :busqueda, '%')) ESCAPE '!') " +
                "AND (:rol IS NULL OR u.rol = :rol) " +
                "AND (:activo IS NULL OR u.activo = :activo)"
    )
    Page<UsuarioDTO> buscarPaginado(
            @Param("busqueda") String busqueda,
            @Param("rol") RolUsuario rol,
            @Param("activo") Boolean activo,
            Pageable pageable);
}
