package com.facturaarca.services;

import com.facturaarca.dto.AjusteStockRequestDTO;
import com.facturaarca.dto.MovimientoStockDTO;
import com.facturaarca.dto.RespuestaPaginadaDTO;
import com.facturaarca.entities.Articulo;
import com.facturaarca.entities.FacturaVenta;
import com.facturaarca.entities.FacturaVentaDetalle;
import com.facturaarca.entities.MovimientoStock;
import com.facturaarca.entities.Usuario;
import com.facturaarca.enums.TipoMovimientoStock;
import com.facturaarca.repository.ArticuloRepository;
import com.facturaarca.repository.MovimientoStockRepository;
import com.facturaarca.util.FormatoComprobante;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Date;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StockService {

    private final ArticuloRepository articuloRepository;
    private final MovimientoStockRepository movimientoStockRepository;
    private final AuditorAware<Usuario> auditorAware;

    @Autowired(required = false)
    private AuditoriaService auditoriaService;

    public RespuestaPaginadaDTO<MovimientoStockDTO> listarMovimientos(Long articuloId, int pagina, int tamanio) {
        PageRequest pr = PageRequest.of(Math.max(0, pagina), Math.min(100, Math.max(1, tamanio)));
        Page<MovimientoStockDTO> page = movimientoStockRepository.buscarPorArticulo(articuloId, pr)
                .map(this::convertirADTO);
        return RespuestaPaginadaDTO.from(page);
    }

    @Transactional
    public MovimientoStockDTO registrarMovimientoManual(AjusteStockRequestDTO req) {
        Articulo articulo = articuloRepository.findById(req.getArticuloId())
                .filter(a -> a.getFechaBaja() == null)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El artículo solicitado no existe"));

        if (!articulo.isControlaStock()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Este artículo no tiene habilitado el control de stock");
        }

        TipoMovimientoStock tipo = req.getTipo();
        if (tipo != TipoMovimientoStock.INGRESO && tipo != TipoMovimientoStock.EGRESO && tipo != TipoMovimientoStock.AJUSTE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Solo podés registrar movimientos manuales de tipo INGRESO, EGRESO o AJUSTE");
        }

        BigDecimal anterior = normalizar(articulo.getStockActual());
        BigDecimal cant = normalizar(req.getCantidad());
        BigDecimal posterior;
        BigDecimal deltaRegistrado;

        if (tipo == TipoMovimientoStock.INGRESO) {
            if (cant.compareTo(BigDecimal.ZERO) <= 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La cantidad de ingreso debe ser mayor a cero");
            }
            posterior = anterior.add(cant);
            deltaRegistrado = cant;
        } else if (tipo == TipoMovimientoStock.EGRESO) {
            if (cant.compareTo(BigDecimal.ZERO) <= 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La cantidad de egreso debe ser mayor a cero");
            }
            if (cant.compareTo(anterior) > 0) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "El egreso supera el stock disponible (" + anterior.stripTrailingZeros().toPlainString() + " " + articulo.getUnidadMedida() + ")");
            }
            posterior = anterior.subtract(cant);
            deltaRegistrado = cant.negate();
        } else {
            if (cant.compareTo(BigDecimal.ZERO) < 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El stock resultante no puede ser negativo");
            }
            posterior = cant;
            deltaRegistrado = posterior.subtract(anterior);
        }

        articulo.setStockActual(posterior.setScale(3, RoundingMode.HALF_UP));
        articulo.setFechaModificacion(new Date());
        articuloRepository.save(articulo);

        MovimientoStock mov = MovimientoStock.builder()
                .articulo(articulo)
                .tipo(tipo)
                .cantidad(deltaRegistrado.setScale(3, RoundingMode.HALF_UP))
                .stockAnterior(anterior)
                .stockPosterior(posterior.setScale(3, RoundingMode.HALF_UP))
                .motivo(req.getMotivo() != null && !req.getMotivo().isBlank() ? req.getMotivo().trim() : null)
                .usuario(obtenerUsuario())
                .fecha(new Date())
                .build();

        MovimientoStock saved = movimientoStockRepository.save(mov);
        if (auditoriaService != null) {
            auditoriaService.registrar(
                    "STOCK", "MOVIMIENTO_STOCK", "ARTICULO", articulo.getId(), articulo.getCodigo(),
                    tipo.name() + " de stock en " + articulo.getDenominacion() + ": " + anterior.stripTrailingZeros().toPlainString()
                            + " → " + posterior.stripTrailingZeros().toPlainString() + " " + articulo.getUnidadMedida(),
                    "IMPORTANTE",
                    Map.of("tipo", tipo.name(), "stockAnterior", anterior, "stockPosterior", posterior,
                            "motivo", mov.getMotivo() != null ? mov.getMotivo() : ""));
        }
        return convertirADTO(saved);
    }

    @Transactional
    public void aplicarImpactoComprobanteAutorizado(FacturaVenta factura, Usuario usuario) {
        if (factura == null || factura.getDetalles() == null || factura.getDetalles().isEmpty()) {
            return;
        }
        boolean esNotaCredito = factura.getTipoComprobante() != null && factura.getTipoComprobante().isNotaCredito();
        if (factura.getTipoComprobante() != null && factura.getTipoComprobante().isNotaDebito()) {
            return; // Nota de débito no mueve mercadería física
        }

        TipoMovimientoStock tipoMov = esNotaCredito ? TipoMovimientoStock.DEVOLUCION_NC : TipoMovimientoStock.VENTA;
        String etiquetaComp = factura.getTipoComprobante() != null ? factura.getTipoComprobante().getCodigoCorto() : "FC";
        String nroFmt = (factura.getPuntoVenta() != null && factura.getNumero() != null)
                ? FormatoComprobante.formatearNumeroComprobante(factura.getPuntoVenta().getNumero(), factura.getNumero())
                : "#" + factura.getId();

        for (FacturaVentaDetalle det : factura.getDetalles()) {
            if (det.getListaPrecioArticulo() == null || det.getListaPrecioArticulo().getArticulo() == null) {
                continue;
            }
            Articulo art = det.getListaPrecioArticulo().getArticulo();
            if (!art.isControlaStock()) {
                continue;
            }
            BigDecimal anterior = normalizar(art.getStockActual());
            BigDecimal cant = BigDecimal.valueOf(det.getCantidad()).setScale(3, RoundingMode.HALF_UP);
            BigDecimal delta = esNotaCredito ? cant : cant.negate();
            BigDecimal posterior = anterior.add(delta).setScale(3, RoundingMode.HALF_UP);

            art.setStockActual(posterior);
            art.setFechaModificacion(new Date());
            articuloRepository.save(art);

            MovimientoStock mov = MovimientoStock.builder()
                    .articulo(art)
                    .tipo(tipoMov)
                    .cantidad(delta)
                    .stockAnterior(anterior)
                    .stockPosterior(posterior)
                    .facturaVenta(factura)
                    .motivo((esNotaCredito ? "Devolución por " : "Venta ") + etiquetaComp + " " + nroFmt)
                    .usuario(usuario != null ? usuario : obtenerUsuario())
                    .fecha(new Date())
                    .build();
            movimientoStockRepository.save(mov);
        }
    }

    private MovimientoStockDTO convertirADTO(MovimientoStock m) {
        Articulo a = m.getArticulo();
        FacturaVenta f = m.getFacturaVenta();
        String facturaNum = null;
        if (f != null && f.getNumero() != null && f.getPuntoVenta() != null) {
            facturaNum = FormatoComprobante.formatearNumeroComprobante(f.getPuntoVenta().getNumero(), f.getNumero());
        }
        return MovimientoStockDTO.builder()
                .id(m.getId())
                .articuloId(a != null ? a.getId() : null)
                .articuloCodigo(a != null ? a.getCodigo() : null)
                .articuloDenominacion(a != null ? a.getDenominacion() : null)
                .unidadMedida(a != null ? a.getUnidadMedida() : "u.")
                .tipo(m.getTipo())
                .cantidad(m.getCantidad())
                .stockAnterior(m.getStockAnterior())
                .stockPosterior(m.getStockPosterior())
                .facturaVentaId(f != null ? f.getId() : null)
                .facturaNumero(facturaNum)
                .motivo(m.getMotivo())
                .usuario(m.getUsuario() != null ? m.getUsuario().getUsuario() : null)
                .fecha(m.getFecha())
                .build();
    }

    private Usuario obtenerUsuario() {
        return auditorAware != null ? auditorAware.getCurrentAuditor().orElse(null) : null;
    }

    private static BigDecimal normalizar(BigDecimal v) {
        return v != null ? v.setScale(3, RoundingMode.HALF_UP) : BigDecimal.ZERO.setScale(3, RoundingMode.HALF_UP);
    }
}
