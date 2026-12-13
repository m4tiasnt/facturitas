package com.facturaarca.repository;

import com.facturaarca.dto.ArticuloPrecioDTO;
import com.facturaarca.entities.Articulo;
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
public interface ArticuloRepository extends JpaRepository<Articulo, Long> {

    boolean existsByIdAndFechaBajaIsNull(Long id);

    long countByFechaBajaIsNull();

    boolean existsByCodigoIgnoreCase(String codigo);

    boolean existsByCodigoIgnoreCaseAndIdNot(String codigo, Long id);

    @EntityGraph(attributePaths = {"rubro", "marca"})
    @Query("SELECT a FROM Articulo a WHERE a.id = :id")
    Optional<Articulo> buscarDetallePorId(@Param("id") Long id);

    @EntityGraph(attributePaths = {"rubro", "marca"})
    @Query(
        value = "SELECT a FROM Articulo a " +
                "WHERE (:incluirInactivos = true OR a.fechaBaja IS NULL) " +
                "AND (:rubroId IS NULL OR a.rubro.id = :rubroId) " +
                "AND (:marcaId IS NULL OR a.marca.id = :marcaId) " +
                "AND (:busqueda = '' " +
                "     OR LOWER(a.codigo) LIKE LOWER(CONCAT('%', :busqueda, '%')) ESCAPE '!' " +
                "     OR LOWER(a.denominacion) LIKE LOWER(CONCAT('%', :busqueda, '%')) ESCAPE '!') " +
                "ORDER BY a.denominacion ASC, a.id ASC",
        countQuery = "SELECT COUNT(a.id) FROM Articulo a " +
                "WHERE (:incluirInactivos = true OR a.fechaBaja IS NULL) " +
                "AND (:rubroId IS NULL OR a.rubro.id = :rubroId) " +
                "AND (:marcaId IS NULL OR a.marca.id = :marcaId) " +
                "AND (:busqueda = '' " +
                "     OR LOWER(a.codigo) LIKE LOWER(CONCAT('%', :busqueda, '%')) ESCAPE '!' " +
                "     OR LOWER(a.denominacion) LIKE LOWER(CONCAT('%', :busqueda, '%')) ESCAPE '!')"
    )
    Page<Articulo> buscarGestion(
            @Param("busqueda") String busqueda,
            @Param("rubroId") Long rubroId,
            @Param("marcaId") Long marcaId,
            @Param("incluirInactivos") boolean incluirInactivos,
            Pageable pageable);

    /**
     * Busca artículos activos por código, denominación o marca, devolviendo
     * aquellos que tengan precio vigente en la lista indicada.
     */
    @Query("SELECT DISTINCT new com.facturaarca.dto.ArticuloPrecioDTO(" +
            "a.id, a.codigo, a.denominacion, COALESCE(m.denominacion, ''), " +
            "lpa.precioVenta, lpa.id, lp.id, lp.denominacion) " +
            "FROM Articulo a " +
            "LEFT JOIN a.marca m " +
            "JOIN ListaPrecioArticulo lpa ON lpa.articulo.id = a.id " +
            "JOIN lpa.listaPrecio lp " +
            "WHERE a.fechaBaja IS NULL AND lpa.fechaBaja IS NULL AND lp.fechaBaja IS NULL " +
            "AND lp.id = :listaPrecioId " +
            "AND (LOWER(a.codigo) LIKE LOWER(CONCAT('%', :q, '%')) ESCAPE '!' " +
            "   OR LOWER(a.denominacion) LIKE LOWER(CONCAT('%', :q, '%')) ESCAPE '!' " +
            "   OR LOWER(COALESCE(m.denominacion, '')) LIKE LOWER(CONCAT('%', :q, '%')) ESCAPE '!') " +
            "ORDER BY a.denominacion")
    List<ArticuloPrecioDTO> buscarPorTermino(@Param("q") String q,
                                               @Param("listaPrecioId") Long listaPrecioId,
                                               Pageable pageable);

    /**
     * Búsqueda paginada (LIMIT/OFFSET) de artículos para el Explorer modal.
     * Filtra por lista de precios y opcionalmente por código y/o denominación/marca.
     */
    @Query(
        value = "SELECT new com.facturaarca.dto.ArticuloPrecioDTO(" +
                "a.id, a.codigo, a.denominacion, COALESCE(m.denominacion, ''), " +
                "lpa.precioVenta, lpa.id, lp.id, lp.denominacion) " +
                "FROM Articulo a " +
                "LEFT JOIN a.marca m " +
                "JOIN ListaPrecioArticulo lpa ON lpa.articulo.id = a.id " +
                "JOIN lpa.listaPrecio lp " +
                "WHERE a.fechaBaja IS NULL AND lpa.fechaBaja IS NULL " +
                "AND lp.id = :listaPrecioId " +
                "AND (:codigo = '' OR LOWER(a.codigo) LIKE LOWER(CONCAT('%', :codigo, '%')) ESCAPE '!') " +
                "AND (:termino = '' OR LOWER(a.denominacion) LIKE LOWER(CONCAT('%', :termino, '%')) ESCAPE '!' " +
                "     OR LOWER(COALESCE(m.denominacion, '')) LIKE LOWER(CONCAT('%', :termino, '%')) ESCAPE '!') " +
                "ORDER BY a.denominacion ASC, a.id ASC",
        countQuery = "SELECT COUNT(lpa.id) " +
                "FROM Articulo a " +
                "LEFT JOIN a.marca m " +
                "JOIN ListaPrecioArticulo lpa ON lpa.articulo.id = a.id " +
                "JOIN lpa.listaPrecio lp " +
                "WHERE a.fechaBaja IS NULL AND lpa.fechaBaja IS NULL " +
                "AND lp.id = :listaPrecioId " +
                "AND (:codigo = '' OR LOWER(a.codigo) LIKE LOWER(CONCAT('%', :codigo, '%')) ESCAPE '!') " +
                "AND (:termino = '' OR LOWER(a.denominacion) LIKE LOWER(CONCAT('%', :termino, '%')) ESCAPE '!' " +
                "     OR LOWER(COALESCE(m.denominacion, '')) LIKE LOWER(CONCAT('%', :termino, '%')) ESCAPE '!')"
    )
    Page<ArticuloPrecioDTO> buscarPaginadoPorListaPrecio(
            @Param("codigo") String codigo,
            @Param("termino") String termino,
            @Param("listaPrecioId") Long listaPrecioId,
            Pageable pageable);
}
