package com.facturaarca.repository;

import com.facturaarca.dto.FacturaVentaListadoDTO;
import com.facturaarca.dto.FacturaVentaReporteDTO;
import com.facturaarca.dto.RespuestaPaginadaDTO;
import com.facturaarca.enums.EstadoCobro;
import com.facturaarca.enums.EstadoFactura;
import com.facturaarca.enums.TipoComprobante;
import com.facturaarca.util.SqlUtils;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class FacturaRepository {

    @PersistenceContext
    private EntityManager em;

    public List<FacturaVentaReporteDTO> buscarFacturasFiltradas(
            LocalDate fechaDesde, LocalDate fechaHasta, EstadoFactura estado, BigDecimal montoMinimo,
            Long clienteId, Long idBuscado, Integer puntoVentaBuscado, Long numeroBuscado,
            boolean soloSinNumero, Boolean informadaArca) {
        return buscarFacturasFiltradas(
                fechaDesde, fechaHasta, estado, montoMinimo, null,
                clienteId, null, null, null, null,
                idBuscado, puntoVentaBuscado, numeroBuscado, soloSinNumero, null, informadaArca);
    }

    public List<FacturaVentaReporteDTO> buscarFacturasFiltradas(
            LocalDate fechaDesde, LocalDate fechaHasta, EstadoFactura estado,
            BigDecimal montoMinimo, BigDecimal montoMaximo,
            Long clienteId, Long puntoVentaId, TipoComprobante tipoComprobante,
            EstadoCobro estadoCobro, Long usuarioCargaId,
            Long idBuscado, Integer puntoVentaBuscado, Long numeroBuscado,
            boolean soloSinNumero, String textoLibre, Boolean informadaArca) {
        StringBuilder jpql = buildReportSelectJpql();
        Map<String, Object> parametros = new HashMap<>();
        appendFiltros(jpql, parametros, fechaDesde, fechaHasta, estado, montoMinimo, montoMaximo,
                clienteId, puntoVentaId, tipoComprobante, estadoCobro, usuarioCargaId,
                idBuscado, puntoVentaBuscado, numeroBuscado, soloSinNumero, textoLibre, informadaArca);
        appendReportGroupByOrderBy(jpql);

        TypedQuery<FacturaVentaReporteDTO> query = em.createQuery(jpql.toString(), FacturaVentaReporteDTO.class);
        parametros.forEach(query::setParameter);
        return query.getResultList();
    }

    public RespuestaPaginadaDTO<FacturaVentaListadoDTO> buscarFacturasPaginadas(
            LocalDate fechaDesde, LocalDate fechaHasta, EstadoFactura estado, BigDecimal montoMinimo,
            Long clienteId, Long idBuscado, Integer puntoVentaBuscado, Long numeroBuscado,
            boolean soloSinNumero, Boolean informadaArca,
            int pagina, int tamanio) {
        return buscarFacturasPaginadas(
                fechaDesde, fechaHasta, estado, montoMinimo, null,
                clienteId, null, null, null, null,
                idBuscado, puntoVentaBuscado, numeroBuscado, soloSinNumero, null, informadaArca,
                pagina, tamanio);
    }

    public RespuestaPaginadaDTO<FacturaVentaListadoDTO> buscarFacturasPaginadas(
            LocalDate fechaDesde, LocalDate fechaHasta, EstadoFactura estado,
            BigDecimal montoMinimo, BigDecimal montoMaximo,
            Long clienteId, Long puntoVentaId, TipoComprobante tipoComprobante,
            EstadoCobro estadoCobro, Long usuarioCargaId,
            Long idBuscado, Integer puntoVentaBuscado, Long numeroBuscado,
            boolean soloSinNumero, String textoLibre, Boolean informadaArca,
            int pagina, int tamanio) {

        int paginaSegura = Math.max(0, pagina);
        int tamanioSeguro = Math.max(1, tamanio);
        Map<String, Object> parametros = new HashMap<>();

        StringBuilder countJpql = new StringBuilder(
                "SELECT COUNT(f.id) FROM FacturaVenta f LEFT JOIN f.cliente c WHERE f.fechaBaja IS NULL ");
        appendFiltros(countJpql, parametros, fechaDesde, fechaHasta, estado, montoMinimo, montoMaximo,
                clienteId, puntoVentaId, tipoComprobante, estadoCobro, usuarioCargaId,
                idBuscado, puntoVentaBuscado, numeroBuscado, soloSinNumero, textoLibre, informadaArca);

        TypedQuery<Long> countQuery = em.createQuery(countJpql.toString(), Long.class);
        parametros.forEach(countQuery::setParameter);
        long totalElementos = countQuery.getSingleResult();

        parametros.clear();
        StringBuilder jpql = buildListadoSelectJpql();
        appendFiltros(jpql, parametros, fechaDesde, fechaHasta, estado, montoMinimo, montoMaximo,
                clienteId, puntoVentaId, tipoComprobante, estadoCobro, usuarioCargaId,
                idBuscado, puntoVentaBuscado, numeroBuscado, soloSinNumero, textoLibre, informadaArca);
        appendListadoGroupByOrderBy(jpql);

        TypedQuery<FacturaVentaListadoDTO> query = em.createQuery(jpql.toString(), FacturaVentaListadoDTO.class);
        parametros.forEach(query::setParameter);
        query.setFirstResult(paginaSegura * tamanioSeguro);
        query.setMaxResults(tamanioSeguro);

        List<FacturaVentaListadoDTO> contenido = query.getResultList();
        int totalPaginas = (int) Math.ceil((double) totalElementos / tamanioSeguro);

        return RespuestaPaginadaDTO.<FacturaVentaListadoDTO>builder()
                .contenido(contenido)
                .paginaActual(paginaSegura)
                .tamanioPagina(tamanioSeguro)
                .totalElementos(totalElementos)
                .totalPaginas(totalPaginas)
                .build();
    }

    private StringBuilder buildListadoSelectJpql() {
        return new StringBuilder(
                "SELECT new com.facturaarca.dto.FacturaVentaListadoDTO(" +
                "   f.id, f.numero, f.fechaEmision, f.tipoComprobante, " +
                "   COALESCE(c.denominacion, 'Consumidor Final'), c.cuitCuil, " +
                "   ci.denominacion, pv.numero, pv.descripcion, " +
                "   f.importeTotal, f.importeSaldo, COUNT(d), f.estado, " +
                "   f.condicionVenta, f.estadoCobro, f.cae, " +
                "   ca.id, capv.numero, ca.numero" +
                ") " +
                "FROM FacturaVenta f " +
                "LEFT JOIN f.cliente c " +
                "JOIN f.condicionIva ci " +
                "JOIN f.puntoVenta pv " +
                "LEFT JOIN f.comprobanteAsociado ca " +
                "LEFT JOIN ca.puntoVenta capv " +
                "LEFT JOIN f.detalles d " +
                "WHERE f.fechaBaja IS NULL "
        );
    }

    private StringBuilder buildReportSelectJpql() {
        return new StringBuilder(
                "SELECT new com.facturaarca.dto.FacturaVentaReporteDTO(" +
                "   f.id, f.numero, f.fechaEmision, f.tipoComprobante," +
                "   COALESCE(c.denominacion, 'Consumidor Final')," +
                "   ci.denominacion, pv.numero, pv.descripcion, f.importeTotal, COUNT(d), f.estado" +
                ") " +
                "FROM FacturaVenta f " +
                "LEFT JOIN f.cliente c " +
                "JOIN f.condicionIva ci " +
                "JOIN f.puntoVenta pv " +
                "LEFT JOIN f.detalles d " +
                "WHERE f.fechaBaja IS NULL "
        );
    }

    private void appendFiltros(StringBuilder jpql, Map<String, Object> parametros,
                               LocalDate fechaDesde, LocalDate fechaHasta, EstadoFactura estado,
                               BigDecimal montoMinimo, BigDecimal montoMaximo,
                               Long clienteId, Long puntoVentaId, TipoComprobante tipoComprobante,
                               EstadoCobro estadoCobro, Long usuarioCargaId,
                               Long idBuscado, Integer puntoVentaBuscado, Long numeroBuscado,
                               boolean soloSinNumero, String textoLibre, Boolean informadaArca) {
        ZoneId zona = ZoneId.systemDefault();
        if (fechaDesde != null) {
            jpql.append("AND f.fechaEmision >= :fechaDesde ");
            parametros.put("fechaDesde", Date.from(fechaDesde.atStartOfDay(zona).toInstant()));
        }
        if (fechaHasta != null) {
            jpql.append("AND f.fechaEmision < :fechaHastaExclusiva ");
            parametros.put("fechaHastaExclusiva", Date.from(fechaHasta.plusDays(1).atStartOfDay(zona).toInstant()));
        }
        if (estado != null) {
            jpql.append("AND f.estado = :estado ");
            parametros.put("estado", estado);
        }
        if (montoMinimo != null && montoMinimo.compareTo(BigDecimal.ZERO) >= 0) {
            jpql.append("AND f.importeTotal >= :montoMinimo ");
            parametros.put("montoMinimo", montoMinimo);
        }
        if (montoMaximo != null && montoMaximo.compareTo(BigDecimal.ZERO) >= 0) {
            jpql.append("AND f.importeTotal <= :montoMaximo ");
            parametros.put("montoMaximo", montoMaximo);
        }
        if (clienteId != null) {
            jpql.append("AND f.cliente.id = :clienteId ");
            parametros.put("clienteId", clienteId);
        }
        if (puntoVentaId != null) {
            jpql.append("AND f.puntoVenta.id = :puntoVentaId ");
            parametros.put("puntoVentaId", puntoVentaId);
        }
        if (tipoComprobante != null) {
            jpql.append("AND f.tipoComprobante = :tipoComprobante ");
            parametros.put("tipoComprobante", tipoComprobante);
        }
        if (estadoCobro != null) {
            if (estadoCobro == EstadoCobro.PENDIENTE) {
                jpql.append("AND f.estadoCobro IN ('PENDIENTE', 'PARCIAL') ");
            } else {
                jpql.append("AND f.estadoCobro = :estadoCobro ");
                parametros.put("estadoCobro", estadoCobro);
            }
        }
        if (usuarioCargaId != null) {
            jpql.append("AND f.usuarioCarga.id = :usuarioCargaId ");
            parametros.put("usuarioCargaId", usuarioCargaId);
        }
        if (idBuscado != null) {
            jpql.append("AND f.id = :idBuscado ");
            parametros.put("idBuscado", idBuscado);
        }
        if (puntoVentaBuscado != null) {
            jpql.append("AND f.puntoVenta.numero = :puntoVentaBuscado ");
            parametros.put("puntoVentaBuscado", puntoVentaBuscado);
        }
        if (numeroBuscado != null) {
            jpql.append("AND f.numero = :numeroBuscado ");
            parametros.put("numeroBuscado", numeroBuscado);
        } else if (soloSinNumero) {
            jpql.append("AND f.numero IS NULL ");
        }
        if (textoLibre != null && !textoLibre.isBlank()) {
            String q = SqlUtils.escaparLike(textoLibre.trim());
            String qSinGuiones = SqlUtils.escaparLike(textoLibre.trim().replace("-", ""));
            jpql.append("AND (LOWER(COALESCE(c.denominacion, 'Consumidor Final')) LIKE LOWER(CONCAT('%', :textoLibre, '%')) ESCAPE '!' " +
                        "OR LOWER(COALESCE(c.cuitCuil, '')) LIKE LOWER(CONCAT('%', :textoLibre, '%')) ESCAPE '!' " +
                        "OR (:textoSinGuiones <> '' AND REPLACE(COALESCE(c.cuitCuil, ''), '-', '') LIKE CONCAT('%', :textoSinGuiones, '%') ESCAPE '!') " +
                        "OR LOWER(COALESCE(f.cae, '')) LIKE LOWER(CONCAT('%', :textoLibre, '%')) ESCAPE '!') ");
            parametros.put("textoLibre", q);
            parametros.put("textoSinGuiones", qSinGuiones);
        }
        if (informadaArca != null) {
            if (informadaArca) {
                jpql.append("AND f.estado = :estadoInformada ");
            } else {
                jpql.append("AND f.estado <> :estadoInformada ");
            }
            parametros.put("estadoInformada", EstadoFactura.AUTORIZADA);
        }
    }

    private void appendListadoGroupByOrderBy(StringBuilder jpql) {
        jpql.append("GROUP BY f.id, f.numero, f.fechaEmision, f.tipoComprobante, " +
                "c.denominacion, c.cuitCuil, ci.denominacion, pv.numero, pv.descripcion, " +
                "f.importeTotal, f.importeSaldo, f.estado, f.condicionVenta, f.estadoCobro, " +
                "f.cae, ca.id, capv.numero, ca.numero " +
                "ORDER BY f.id DESC");
    }

    private void appendReportGroupByOrderBy(StringBuilder jpql) {
        jpql.append("GROUP BY f.id, f.numero, f.fechaEmision, f.tipoComprobante, c.denominacion, " +
                "ci.denominacion, pv.numero, pv.descripcion, f.importeTotal, f.estado " +
                "ORDER BY f.id DESC");
    }
}
