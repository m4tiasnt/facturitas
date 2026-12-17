package com.facturaarca.repository;

import com.facturaarca.dto.TopClienteDTO;
import com.facturaarca.entities.FacturaVenta;
import com.facturaarca.entities.Usuario;
import com.facturaarca.enums.EstadoCobro;
import com.facturaarca.enums.EstadoFactura;
import com.facturaarca.enums.TipoComprobante;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.Optional;

@Repository
public interface FacturaVentaRepository extends JpaRepository<FacturaVenta, Long> {

    @EntityGraph(attributePaths = {
            "cliente",
            "cliente.domicilio",
            "cliente.contacto",
            "condicionIva",
            "puntoVenta",
            "tipoMoneda",
            "comprobanteAsociado",
            "comprobanteAsociado.puntoVenta",
            "detalles",
            "detalles.listaPrecioArticulo",
            "detalles.listaPrecioArticulo.articulo",
            "detalles.listaPrecioArticulo.listaPrecio"
    })
    @Query("SELECT f FROM FacturaVenta f WHERE f.id = :id AND f.fechaBaja IS NULL")
    Optional<FacturaVenta> buscarConDetalles(@Param("id") Long id);

    @EntityGraph(attributePaths = {
            "cliente",
            "cliente.domicilio",
            "cliente.contacto",
            "condicionIva",
            "puntoVenta",
            "tipoMoneda",
            "comprobanteAsociado",
            "comprobanteAsociado.puntoVenta",
            "detalles",
            "detalles.listaPrecioArticulo",
            "detalles.listaPrecioArticulo.articulo",
            "detalles.listaPrecioArticulo.listaPrecio"
    })
    @Query("SELECT f FROM FacturaVenta f WHERE f.tokenPublico = :token AND f.fechaBaja IS NULL")
    Optional<FacturaVenta> buscarConDetallesPorTokenPublico(@Param("token") String token);

    boolean existsByTokenPublico(String tokenPublico);

    boolean existsByPuntoVentaIdAndFechaBajaIsNull(Long puntoVentaId);

    @Query("SELECT COALESCE(SUM(f.importeTotal), 0) FROM FacturaVenta f " +
           "WHERE f.fechaBaja IS NULL " +
           "AND f.comprobanteAsociado.id = :originalId " +
           "AND f.tipoComprobante IN ('NOTA_CREDITO_A', 'NOTA_CREDITO_B', 'NOTA_CREDITO_C') " +
           "AND f.estado IN :estados")
    BigDecimal sumarNotasCreditoPorComprobanteAsociado(
            @Param("originalId") Long originalId,
            @Param("estados") List<EstadoFactura> estados);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE FacturaVenta f SET f.estado = :enProceso, f.fechaModificacion = :fecha, f.usuarioModificacion = :usuario " +
           "WHERE f.id = :id AND f.fechaBaja IS NULL AND f.estado IN :estadosInformables")
    int marcarEnProceso(
            @Param("id") Long id,
            @Param("enProceso") EstadoFactura enProceso,
            @Param("estadosInformables") List<EstadoFactura> estadosInformables,
            @Param("fecha") Date fecha,
            @Param("usuario") Usuario usuario);

    @Query("SELECT COALESCE(MAX(f.numero), 0) FROM FacturaVenta f WHERE f.puntoVenta.numero = :puntoVentaNumero")
    Long findMaxNumeroByPuntoVentaNumero(@Param("puntoVentaNumero") int puntoVentaNumero);

    @Query("SELECT COALESCE(MAX(f.numero), 0) FROM FacturaVenta f " +
           "WHERE f.puntoVenta.numero = :puntoVentaNumero AND f.tipoComprobante = :tipoComprobante")
    Long findMaxNumeroByPuntoVentaNumeroAndTipoComprobante(
            @Param("puntoVentaNumero") int puntoVentaNumero,
            @Param("tipoComprobante") TipoComprobante tipoComprobante);

    long countByFechaBajaIsNullAndEstado(EstadoFactura estado);

    long countByFechaBajaIsNullAndEstadoAndEstadoCobroIn(EstadoFactura estado, List<EstadoCobro> estadosCobro);

    @Query("SELECT COALESCE(SUM(f.importeSaldo), 0) FROM FacturaVenta f " +
           "WHERE f.fechaBaja IS NULL AND f.estado = :estado AND f.estadoCobro IN :estadosCobro")
    BigDecimal sumarSaldoPendiente(@Param("estado") EstadoFactura estado,
                                   @Param("estadosCobro") List<EstadoCobro> estadosCobro);

    @Query("SELECT COALESCE(SUM(f.importeSaldo), 0) FROM FacturaVenta f " +
           "WHERE f.fechaBaja IS NULL AND f.estado = 'AUTORIZADA' " +
           "AND f.cliente.id = :clienteId AND f.estadoCobro IN ('PENDIENTE', 'PARCIAL')")
    BigDecimal sumarSaldoPendientePorCliente(@Param("clienteId") Long clienteId);

    @Query("SELECT f.cliente.id, COALESCE(SUM(f.importeSaldo), 0) FROM FacturaVenta f " +
           "WHERE f.fechaBaja IS NULL AND f.estado = 'AUTORIZADA' " +
           "AND f.cliente.id IN :clienteIds AND f.estadoCobro IN ('PENDIENTE', 'PARCIAL') " +
           "GROUP BY f.cliente.id")
    List<Object[]> sumarSaldoPendientePorClientes(@Param("clienteIds") List<Long> clienteIds);

    @Query("SELECT f FROM FacturaVenta f LEFT JOIN FETCH f.puntoVenta " +
           "WHERE f.fechaBaja IS NULL AND f.estado = 'AUTORIZADA' AND f.cliente.id = :clienteId " +
           "ORDER BY f.fechaEmision DESC, f.id DESC")
    List<FacturaVenta> findAutorizadasPorCliente(@Param("clienteId") Long clienteId);

    @EntityGraph(attributePaths = {
            "cliente",
            "condicionIva",
            "puntoVenta",
            "detalles"
    })
    @Query("SELECT f FROM FacturaVenta f " +
           "WHERE f.fechaBaja IS NULL AND f.estado = 'AUTORIZADA' " +
           "AND f.fechaEmision >= :desde AND f.fechaEmision < :hasta " +
           "ORDER BY f.fechaEmision ASC, f.puntoVenta.numero ASC, f.numero ASC")
    List<FacturaVenta> findAutorizadasEnPeriodo(@Param("desde") Date desde, @Param("hasta") Date hasta);

    @Query("SELECT SUM(CASE WHEN f.tipoComprobante IN ('NOTA_CREDITO_A', 'NOTA_CREDITO_B', 'NOTA_CREDITO_C') " +
           "THEN -f.importeTotal ELSE f.importeTotal END) " +
           "FROM FacturaVenta f WHERE f.fechaBaja IS NULL AND f.estado = :estado")
    BigDecimal sumarImporteTotalPorEstado(@Param("estado") EstadoFactura estado);

    @Query("SELECT SUM(CASE WHEN f.tipoComprobante IN ('NOTA_CREDITO_A', 'NOTA_CREDITO_B', 'NOTA_CREDITO_C') " +
           "THEN -f.importeTotal ELSE f.importeTotal END) " +
           "FROM FacturaVenta f " +
           "WHERE f.fechaBaja IS NULL AND f.estado = :estado " +
           "AND f.fechaEmision >= :desde AND f.fechaEmision < :hasta")
    BigDecimal sumarImporteTotalPorEstadoEntre(
            @Param("estado") EstadoFactura estado,
            @Param("desde") Date desde,
            @Param("hasta") Date hasta);

    @Query("SELECT YEAR(f.fechaEmision), MONTH(f.fechaEmision), " +
           "SUM(CASE WHEN f.tipoComprobante IN ('NOTA_CREDITO_A', 'NOTA_CREDITO_B', 'NOTA_CREDITO_C') " +
           "    THEN -f.importeTotal ELSE f.importeTotal END), COUNT(f.id) " +
           "FROM FacturaVenta f " +
           "WHERE f.fechaBaja IS NULL AND f.estado = :estado " +
           "AND f.fechaEmision >= :desde AND f.fechaEmision < :hasta " +
           "GROUP BY YEAR(f.fechaEmision), MONTH(f.fechaEmision)")
    List<Object[]> obtenerFacturacionMensual(
            @Param("estado") EstadoFactura estado,
            @Param("desde") Date desde,
            @Param("hasta") Date hasta);

    @Query("SELECT new com.facturaarca.dto.TopClienteDTO(" +
           "   c.id, c.denominacion, c.cuitCuil, " +
           "   SUM(CASE WHEN f.tipoComprobante IN ('NOTA_CREDITO_A', 'NOTA_CREDITO_B', 'NOTA_CREDITO_C') " +
           "       THEN -f.importeTotal ELSE f.importeTotal END), COUNT(f.id)) " +
           "FROM FacturaVenta f " +
           "JOIN f.cliente c " +
           "WHERE f.fechaBaja IS NULL AND c.fechaBaja IS NULL AND f.estado = :estado " +
           "GROUP BY c.id, c.denominacion, c.cuitCuil " +
           "ORDER BY SUM(CASE WHEN f.tipoComprobante IN ('NOTA_CREDITO_A', 'NOTA_CREDITO_B', 'NOTA_CREDITO_C') " +
           "       THEN -f.importeTotal ELSE f.importeTotal END) DESC, COUNT(f.id) DESC")
    List<TopClienteDTO> obtenerTopClientes(@Param("estado") EstadoFactura estado, Pageable pageable);
}
