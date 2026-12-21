package com.facturaarca.services;

import com.facturaarca.dto.FacturaVentaDTO;
import com.facturaarca.dto.FacturaVentaDetalleRequestDTO;
import com.facturaarca.dto.FacturaVentaRequestDTO;
import com.facturaarca.dto.PresupuestoDTO;
import com.facturaarca.dto.PresupuestoRequestDTO;
import com.facturaarca.dto.RespuestaPaginadaDTO;
import com.facturaarca.entities.Articulo;
import com.facturaarca.entities.Cliente;
import com.facturaarca.entities.CondicionIva;
import com.facturaarca.entities.ListaPrecio;
import com.facturaarca.entities.ListaPrecioArticulo;
import com.facturaarca.entities.Presupuesto;
import com.facturaarca.entities.PresupuestoDetalle;
import com.facturaarca.entities.PuntoVenta;
import com.facturaarca.entities.TipoMoneda;
import com.facturaarca.entities.Usuario;
import com.facturaarca.enums.CondicionVenta;
import com.facturaarca.enums.EstadoPresupuesto;
import com.facturaarca.repository.ClienteRepository;
import com.facturaarca.repository.CondicionIvaRepository;
import com.facturaarca.repository.FacturaVentaRepository;
import com.facturaarca.repository.ListaPrecioArticuloRepository;
import com.facturaarca.repository.ListaPrecioRepository;
import com.facturaarca.repository.PresupuestoRepository;
import com.facturaarca.repository.PuntoVentaRepository;
import com.facturaarca.repository.TipoMonedaRepository;
import com.facturaarca.util.SqlUtils;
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
import java.time.LocalDate;
import java.util.Date;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PresupuestoService {

    private final PresupuestoRepository presupuestoRepository;
    private final ClienteRepository clienteRepository;
    private final CondicionIvaRepository condicionIvaRepository;
    private final PuntoVentaRepository puntoVentaRepository;
    private final TipoMonedaRepository tipoMonedaRepository;
    private final ListaPrecioRepository listaPrecioRepository;
    private final ListaPrecioArticuloRepository listaPrecioArticuloRepository;
    private final FacturaService facturaService;
    private final FacturaVentaRepository facturaVentaRepository;
    private final AuditorAware<Usuario> auditorAware;

    @Autowired(required = false)
    private AuditoriaService auditoriaService;

    public RespuestaPaginadaDTO<PresupuestoDTO> listar(
            EstadoPresupuesto estado, Long clienteId, String busqueda, int pagina, int tamanio) {
        PageRequest pr = PageRequest.of(Math.max(0, pagina), Math.min(100, Math.max(1, tamanio)));
        String q = SqlUtils.escaparLike(busqueda);
        Page<PresupuestoDTO> page = presupuestoRepository.buscarPaginado(estado, clienteId, q, pr)
                .map(p -> convertirADTO(p, false));
        return RespuestaPaginadaDTO.from(page);
    }

    public PresupuestoDTO obtenerDetalle(Long id) {
        return convertirADTO(buscarConDetalles(id), true);
    }

    @Transactional
    public PresupuestoDTO crear(PresupuestoRequestDTO req) {
        Cliente cliente = req.getClienteId() != null
                ? clienteRepository.findById(req.getClienteId()).filter(c -> c.getFechaBaja() == null)
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "El cliente no existe"))
                : null;
        CondicionIva condIva = condicionIvaRepository.findById(req.getCondicionIvaId())
                .filter(ci -> ci.getFechaBaja() == null)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "La condición de IVA no existe"));
        PuntoVenta pv = puntoVentaRepository.findById(req.getPuntoVentaId())
                .filter(p -> p.getFechaBaja() == null)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "El punto de venta no existe"));
        TipoMoneda moneda = tipoMonedaRepository.findById(req.getTipoMonedaId())
                .filter(m -> m.getFechaBaja() == null)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "La moneda no existe"));
        ListaPrecio lista = req.getListaPrecioId() != null
                ? listaPrecioRepository.findByIdAndFechaBajaIsNull(req.getListaPrecioId()).orElse(null)
                : null;

        Long maxNum = presupuestoRepository.findMaxNumero();
        long nuevoNum = (maxNum != null ? maxNum : 0L) + 1L;
        Usuario usuario = obtenerUsuario();
        Date ahora = new Date();

        EstadoPresupuesto estadoInicial = req.getEstado() != null ? req.getEstado() : EstadoPresupuesto.BORRADOR;
        if (estadoInicial == EstadoPresupuesto.FACTURADO) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "No podés crear un presupuesto directamente en estado Facturado");
        }

        Presupuesto p = Presupuesto.builder()
                .numero(nuevoNum)
                .cliente(cliente)
                .condicionIva(condIva)
                .puntoVenta(pv)
                .tipoMoneda(moneda)
                .listaPrecio(lista)
                .condicionVenta(req.getCondicionVenta() != null ? req.getCondicionVenta() : CondicionVenta.CONTADO)
                .fechaEmision(LocalDate.now())
                .fechaValidez(req.getFechaValidez() != null ? req.getFechaValidez() : LocalDate.now().plusDays(15))
                .estado(estadoInicial)
                .observaciones(req.getObservaciones() != null && !req.getObservaciones().isBlank()
                        ? req.getObservaciones().trim() : null)
                .build();
        p.setFechaAlta(ahora);
        p.setFechaModificacion(ahora);
        if (usuario != null) {
            p.setUsuarioCarga(usuario);
            p.setUsuarioModificacion(usuario);
        }

        agregarDetalles(p, req.getDetalles());
        p.recalcularTotal();
        if (p.getImporteTotal() == null || p.getImporteTotal().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El total del presupuesto debe ser mayor a cero");
        }

        Presupuesto saved = presupuestoRepository.save(p);
        if (auditoriaService != null) {
            String ref = String.format("P-%05d", saved.getNumero());
            auditoriaService.registrar(
                    "PRESUPUESTOS", "CREAR", "PRESUPUESTO", saved.getId(), ref,
                    "Creó presupuesto " + ref + " por $ " + saved.getImporteTotal(),
                    "INFO", Map.of("importeTotal", saved.getImporteTotal(), "estado", saved.getEstado().name()));
        }
        return convertirADTO(saved, true);
    }

    @Transactional
    public PresupuestoDTO actualizar(Long id, PresupuestoRequestDTO req) {
        Presupuesto p = buscarConDetalles(id);
        if (p.getEstado() == EstadoPresupuesto.FACTURADO) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No podés editar un presupuesto ya facturado");
        }
        Cliente cliente = req.getClienteId() != null
                ? clienteRepository.findById(req.getClienteId()).filter(c -> c.getFechaBaja() == null)
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "El cliente no existe"))
                : null;
        CondicionIva condIva = condicionIvaRepository.findById(req.getCondicionIvaId())
                .filter(ci -> ci.getFechaBaja() == null)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "La condición de IVA no existe"));
        PuntoVenta pv = puntoVentaRepository.findById(req.getPuntoVentaId())
                .filter(x -> x.getFechaBaja() == null)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "El punto de venta no existe"));
        TipoMoneda moneda = tipoMonedaRepository.findById(req.getTipoMonedaId())
                .filter(m -> m.getFechaBaja() == null)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "La moneda no existe"));
        ListaPrecio lista = req.getListaPrecioId() != null
                ? listaPrecioRepository.findByIdAndFechaBajaIsNull(req.getListaPrecioId()).orElse(null)
                : null;

        p.setCliente(cliente);
        p.setCondicionIva(condIva);
        p.setPuntoVenta(pv);
        p.setTipoMoneda(moneda);
        p.setListaPrecio(lista);
        if (req.getCondicionVenta() != null) p.setCondicionVenta(req.getCondicionVenta());
        if (req.getFechaValidez() != null) p.setFechaValidez(req.getFechaValidez());
        if (req.getEstado() != null && req.getEstado() != EstadoPresupuesto.FACTURADO) p.setEstado(req.getEstado());
        p.setObservaciones(req.getObservaciones() != null && !req.getObservaciones().isBlank()
                ? req.getObservaciones().trim() : null);
        p.setFechaModificacion(new Date());
        Usuario u = obtenerUsuario();
        if (u != null) p.setUsuarioModificacion(u);

        p.clearDetalles();
        agregarDetalles(p, req.getDetalles());
        p.recalcularTotal();
        if (p.getImporteTotal() == null || p.getImporteTotal().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El total del presupuesto debe ser mayor a cero");
        }

        Presupuesto saved = presupuestoRepository.save(p);
        if (auditoriaService != null) {
            String ref = String.format("P-%05d", saved.getNumero());
            auditoriaService.registrar(
                    "PRESUPUESTOS", "EDITAR", "PRESUPUESTO", saved.getId(), ref,
                    "Editó presupuesto " + ref + " (total $ " + saved.getImporteTotal() + ")",
                    "INFO", Map.of("importeTotal", saved.getImporteTotal()));
        }
        return convertirADTO(saved, true);
    }

    @Transactional
    public PresupuestoDTO cambiarEstado(Long id, EstadoPresupuesto nuevoEstado) {
        if (nuevoEstado == null || nuevoEstado == EstadoPresupuesto.FACTURADO) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "No podés asignar manualmente el estado Facturado. Usá la conversión a factura.");
        }
        Presupuesto p = buscarConDetalles(id);
        if (p.getEstado() == EstadoPresupuesto.FACTURADO) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Este presupuesto ya fue convertido a factura");
        }
        EstadoPresupuesto anterior = p.getEstado();
        p.setEstado(nuevoEstado);
        p.setFechaModificacion(new Date());
        Presupuesto saved = presupuestoRepository.save(p);
        if (auditoriaService != null) {
            String ref = String.format("P-%05d", saved.getNumero());
            auditoriaService.registrar(
                    "PRESUPUESTOS", "CAMBIAR_ESTADO", "PRESUPUESTO", saved.getId(), ref,
                    "Cambió estado del presupuesto " + ref + " de " + anterior.name() + " a " + nuevoEstado.name(),
                    "INFO", Map.of("estado", Map.of("antes", anterior.name(), "despues", nuevoEstado.name())));
        }
        return convertirADTO(saved, true);
    }

    /**
     * Convierte un presupuesto en un borrador de factura en 1 clic, respetando los precios pactados.
     */
    @Transactional
    public FacturaVentaDTO convertirAFactura(Long presupuestoId) {
        Presupuesto p = buscarConDetalles(presupuestoId);
        if (p.getEstado() == EstadoPresupuesto.FACTURADO && p.getFacturaGenerada() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Este presupuesto ya fue convertido a factura");
        }
        if (p.getEstado() == EstadoPresupuesto.RECHAZADO) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No podés facturar un presupuesto rechazado");
        }
        if (p.getEstado() == EstadoPresupuesto.VENCIDO
                || (p.getFechaValidez() != null && p.getFechaValidez().isBefore(LocalDate.now()))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Este presupuesto está vencido. Actualizá su fecha de validez antes de convertirlo a factura.");
        }

        List<FacturaVentaDetalleRequestDTO> detallesReq = p.getDetalles().stream()
                .map(d -> FacturaVentaDetalleRequestDTO.builder()
                        .articuloId(d.getListaPrecioArticulo() != null && d.getListaPrecioArticulo().getArticulo() != null
                                ? d.getListaPrecioArticulo().getArticulo().getId() : null)
                        .listaPrecioArticuloId(d.getListaPrecioArticulo() != null ? d.getListaPrecioArticulo().getId() : null)
                        .descripcion(d.getDescripcion())
                        .cantidad(d.getCantidad())
                        .precioUnitario(d.getPrecioUnitario())
                        .porcentajeBonificacion(d.getPorcentajeBonificacion())
                        .alicuotaIva(d.getAlicuotaIva())
                        .build())
                .toList();

        FacturaVentaRequestDTO facturaReq = FacturaVentaRequestDTO.builder()
                .clienteId(p.getCliente() != null ? p.getCliente().getId() : null)
                .condicionIvaId(p.getCondicionIva().getId())
                .puntoVentaId(p.getPuntoVenta().getId())
                .tipoMonedaId(p.getTipoMoneda().getId())
                .condicionVenta(p.getCondicionVenta())
                .observaciones(p.getObservaciones())
                .detalles(detallesReq)
                .build();

        FacturaVentaDTO creada = facturaService.crearFactura(facturaReq, p.getId());
        p.setEstado(EstadoPresupuesto.FACTURADO);
        p.setFacturaGenerada(facturaVentaRepository.getReferenceById(creada.getId()));
        p.setFechaModificacion(new Date());
        presupuestoRepository.save(p);
        if (auditoriaService != null) {
            String ref = String.format("P-%05d", p.getNumero());
            auditoriaService.registrar(
                    "PRESUPUESTOS", "CONVERTIR_FACTURA", "PRESUPUESTO", p.getId(), ref,
                    "Convirtió presupuesto " + ref + " en borrador de factura #" + creada.getId(),
                    "IMPORTANTE", Map.of("facturaId", creada.getId(), "importeTotal", creada.getImporteTotal()));
        }
        return creada;
    }

    @Transactional
    public void eliminar(Long id) {
        Presupuesto p = buscarConDetalles(id);
        if (p.getEstado() == EstadoPresupuesto.FACTURADO) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No podés eliminar un presupuesto ya facturado");
        }
        p.setFechaBaja(new Date());
        p.setUsuarioBaja(obtenerUsuario());
        presupuestoRepository.save(p);
        if (auditoriaService != null) {
            String ref = String.format("P-%05d", p.getNumero());
            auditoriaService.registrar(
                    "PRESUPUESTOS", "ELIMINAR", "PRESUPUESTO", p.getId(), ref,
                    "Eliminó presupuesto " + ref, "CRITICO", null);
        }
    }

    private void agregarDetalles(Presupuesto p, List<FacturaVentaDetalleRequestDTO> detalles) {
        for (FacturaVentaDetalleRequestDTO d : detalles) {
            ListaPrecioArticulo lpa = d.getListaPrecioArticuloId() != null
                    ? listaPrecioArticuloRepository.findById(d.getListaPrecioArticuloId())
                            .filter(x -> x.getFechaBaja() == null
                                    && x.getArticulo() != null && x.getArticulo().getFechaBaja() == null
                                    && x.getListaPrecio() != null && x.getListaPrecio().getFechaBaja() == null)
                            .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Lista de precios de artículo inválida o inactiva"))
                    : listaPrecioArticuloRepository.findFirstByArticuloIdAndFechaBajaIsNullOrderByIdAsc(d.getArticuloId())
                            .filter(x -> x.getArticulo() != null && x.getArticulo().getFechaBaja() == null)
                            .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Artículo sin precio activo"));
            Articulo art = lpa.getArticulo();
            if (d.getArticuloId() != null && art != null && !art.getId().equals(d.getArticuloId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La lista de precios no pertenece al artículo indicado");
            }
            double bonif = d.getPorcentajeBonificacion() != null ? Math.min(100.0, Math.max(0.0, d.getPorcentajeBonificacion())) : 0.0;
            PresupuestoDetalle det = PresupuestoDetalle.builder()
                    .listaPrecioArticulo(lpa)
                    .descripcion(d.getDescripcion() != null && !d.getDescripcion().isBlank()
                            ? d.getDescripcion().trim()
                            : (art != null ? art.getDenominacion() : "Ítem"))
                    .cantidad(d.getCantidad() > 0 ? d.getCantidad() : 1.0)
                    .precioUnitario(lpa.getPrecioVenta())
                    .porcentajeBonificacion(bonif)
                    .alicuotaIva(d.getAlicuotaIva() != null ? d.getAlicuotaIva()
                            : (art != null && art.getAlicuotaIva() != null ? art.getAlicuotaIva() : BigDecimal.ZERO))
                    .build();
            det.calcularSubtotal();
            p.addDetalle(det);
        }
    }

    public Presupuesto buscarConDetalles(Long id) {
        return presupuestoRepository.buscarConDetalles(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El presupuesto solicitado no existe"));
    }

    private PresupuestoDTO convertirADTO(Presupuesto p, boolean incluirDetalles) {
        List<PresupuestoDTO.DetalleDTO> dets = incluirDetalles && p.getDetalles() != null
                ? p.getDetalles().stream().map(d -> {
                    Articulo art = d.getListaPrecioArticulo() != null ? d.getListaPrecioArticulo().getArticulo() : null;
                    return PresupuestoDTO.DetalleDTO.builder()
                            .id(d.getId())
                            .articuloId(art != null ? art.getId() : null)
                            .codigoArticulo(art != null ? art.getCodigo() : null)
                            .denominacionArticulo(art != null ? art.getDenominacion() : null)
                            .listaPrecioArticuloId(d.getListaPrecioArticulo() != null ? d.getListaPrecioArticulo().getId() : null)
                            .descripcion(d.getDescripcion())
                            .cantidad(d.getCantidad())
                            .precioUnitario(d.getPrecioUnitario())
                            .porcentajeBonificacion(d.getPorcentajeBonificacion())
                            .alicuotaIva(d.getAlicuotaIva())
                            .importeSubtotal(d.getImporteSubtotal())
                            .build();
                }).toList()
                : null;

        return PresupuestoDTO.builder()
                .id(p.getId())
                .numero(p.getNumero())
                .numeroFormateado(String.format("P-%05d", p.getNumero() != null ? p.getNumero() : 0L))
                .clienteId(p.getCliente() != null ? p.getCliente().getId() : null)
                .clienteDenominacion(p.getCliente() != null ? p.getCliente().getDenominacion() : "Consumidor Final")
                .clienteCuitCuil(p.getCliente() != null ? p.getCliente().getCuitCuil() : null)
                .condicionIvaId(p.getCondicionIva() != null ? p.getCondicionIva().getId() : null)
                .condicionIva(p.getCondicionIva() != null ? p.getCondicionIva().getDenominacion() : null)
                .puntoVentaId(p.getPuntoVenta() != null ? p.getPuntoVenta().getId() : null)
                .puntoVentaNumero(p.getPuntoVenta() != null ? p.getPuntoVenta().getNumero() : null)
                .puntoVentaDescripcion(p.getPuntoVenta() != null ? p.getPuntoVenta().getDescripcion() : null)
                .tipoMonedaId(p.getTipoMoneda() != null ? p.getTipoMoneda().getId() : null)
                .tipoMonedaSimbolo(p.getTipoMoneda() != null ? p.getTipoMoneda().getSimbolo() : "$")
                .listaPrecioId(p.getListaPrecio() != null ? p.getListaPrecio().getId() : null)
                .listaPrecioDenominacion(p.getListaPrecio() != null ? p.getListaPrecio().getDenominacion() : null)
                .condicionVenta(p.getCondicionVenta())
                .fechaEmision(p.getFechaEmision())
                .fechaValidez(p.getFechaValidez())
                .importeTotal(p.getImporteTotal())
                .estado(p.getEstado())
                .observaciones(p.getObservaciones())
                .tokenPublico(p.getTokenPublico())
                .fechaRespuestaCliente(p.getFechaRespuestaCliente())
                .comentarioCliente(p.getComentarioCliente())
                .facturaGeneradaId(p.getFacturaGenerada() != null ? p.getFacturaGenerada().getId() : null)
                .fechaAlta(p.getFechaAlta())
                .detalles(dets)
                .build();
    }

    private Usuario obtenerUsuario() {
        return auditorAware != null ? auditorAware.getCurrentAuditor().orElse(null) : null;
    }
}
