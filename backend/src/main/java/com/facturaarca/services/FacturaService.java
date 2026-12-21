package com.facturaarca.services;

import com.facturaarca.arca.ArcaGateway;
import com.facturaarca.arca.ResultadoAutorizacionArca;
import com.facturaarca.dto.EmitirNotaCreditoRequestDTO;
import com.facturaarca.dto.FacturaVentaDTO;
import com.facturaarca.dto.FacturaVentaDetalleDTO;
import com.facturaarca.dto.FacturaVentaDetalleRequestDTO;
import com.facturaarca.dto.FacturaVentaListadoDTO;
import com.facturaarca.dto.FacturaVentaReporteDTO;
import com.facturaarca.dto.FacturaVentaRequestDTO;
import com.facturaarca.dto.RespuestaPaginadaDTO;
import com.facturaarca.dto.ResultadoAutorizacionDTO;
import com.facturaarca.entities.Articulo;
import com.facturaarca.entities.Cliente;
import com.facturaarca.entities.CondicionIva;
import com.facturaarca.entities.ConfiguracionEmisor;
import com.facturaarca.entities.FacturaVenta;
import com.facturaarca.entities.FacturaVentaDetalle;
import com.facturaarca.entities.ListaPrecio;
import com.facturaarca.entities.ListaPrecioArticulo;
import com.facturaarca.entities.PuntoVenta;
import com.facturaarca.entities.TipoMoneda;
import com.facturaarca.entities.Usuario;
import com.facturaarca.enums.ConceptoFactura;
import com.facturaarca.enums.CondicionVenta;
import com.facturaarca.enums.EstadoCobro;
import com.facturaarca.enums.EstadoFactura;
import com.facturaarca.enums.TipoArticulo;
import com.facturaarca.enums.TipoComprobante;
import com.facturaarca.repository.ClienteRepository;
import com.facturaarca.repository.CondicionIvaRepository;
import com.facturaarca.repository.FacturaRepository;
import com.facturaarca.repository.FacturaVentaRepository;
import com.facturaarca.repository.ListaPrecioArticuloRepository;
import com.facturaarca.repository.PuntoVentaRepository;
import com.facturaarca.repository.TipoMonedaRepository;
import com.facturaarca.repository.UsuarioRepository;
import com.facturaarca.util.FormatoComprobante;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.AuditorAware;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

@Slf4j
@Service
public class FacturaService {

    private final FacturaVentaRepository facturaVentaRepository;
    private final FacturaRepository facturaRepository;
    private final PuntoVentaRepository puntoVentaRepository;
    private final CondicionIvaRepository condicionIvaRepository;
    private final TipoMonedaRepository tipoMonedaRepository;
    private final ClienteRepository clienteRepository;
    private final ListaPrecioArticuloRepository listaPrecioArticuloRepository;
    private final UsuarioRepository usuarioRepository;
    private final AuditorAware<Usuario> auditorAware;
    private final ArcaGateway arcaGateway;
    private final PlatformTransactionManager transactionManager;
    private final ConfiguracionService configuracionService;
    private final StockService stockService;
    private final CobroService cobroService;

    @Autowired(required = false)
    private AuditoriaService auditoriaService;

    @Autowired
    public FacturaService(
            FacturaVentaRepository facturaVentaRepository,
            FacturaRepository facturaRepository,
            PuntoVentaRepository puntoVentaRepository,
            CondicionIvaRepository condicionIvaRepository,
            TipoMonedaRepository tipoMonedaRepository,
            ClienteRepository clienteRepository,
            ListaPrecioArticuloRepository listaPrecioArticuloRepository,
            UsuarioRepository usuarioRepository,
            AuditorAware<Usuario> auditorAware,
            ArcaGateway arcaGateway,
            PlatformTransactionManager transactionManager,
            ConfiguracionService configuracionService,
            StockService stockService,
            CobroService cobroService) {
        this.facturaVentaRepository = facturaVentaRepository;
        this.facturaRepository = facturaRepository;
        this.puntoVentaRepository = puntoVentaRepository;
        this.condicionIvaRepository = condicionIvaRepository;
        this.tipoMonedaRepository = tipoMonedaRepository;
        this.clienteRepository = clienteRepository;
        this.listaPrecioArticuloRepository = listaPrecioArticuloRepository;
        this.usuarioRepository = usuarioRepository;
        this.auditorAware = auditorAware;
        this.arcaGateway = arcaGateway;
        this.transactionManager = transactionManager;
        this.configuracionService = configuracionService;
        this.stockService = stockService;
        this.cobroService = cobroService;
    }

    /**
     * Constructor de compatibilidad para tests unitarios existentes.
     */
    public FacturaService(
            FacturaVentaRepository facturaVentaRepository,
            FacturaRepository facturaRepository,
            PuntoVentaRepository puntoVentaRepository,
            CondicionIvaRepository condicionIvaRepository,
            TipoMonedaRepository tipoMonedaRepository,
            ClienteRepository clienteRepository,
            ListaPrecioArticuloRepository listaPrecioArticuloRepository,
            UsuarioRepository usuarioRepository,
            AuditorAware<Usuario> auditorAware,
            ArcaGateway arcaGateway,
            PlatformTransactionManager transactionManager) {
        this(facturaVentaRepository, facturaRepository, puntoVentaRepository, condicionIvaRepository,
                tipoMonedaRepository, clienteRepository, listaPrecioArticuloRepository, usuarioRepository,
                auditorAware, arcaGateway, transactionManager, null, null, null);
    }

    private record CriterioBusqueda(Long id, Integer puntoVenta, Long numero, boolean soloSinNumero, String textoLibre) {}
    private record ClaveDetalle(Long listaPrecioArticuloId, BigDecimal precioUnitario, double bonificacion, String descripcion, BigDecimal alicuotaIva) {}

    private static final List<EstadoFactura> ESTADOS_NC_ACTIVAS =
            List.of(EstadoFactura.BORRADOR, EstadoFactura.EN_PROCESO, EstadoFactura.AUTORIZADA);

    private static void validarFiltros(LocalDate fechaDesde, LocalDate fechaHasta,
                                       BigDecimal montoMinimo, BigDecimal montoMaximo) {
        if (fechaDesde != null && fechaHasta != null && fechaDesde.isAfter(fechaHasta)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La fecha desde no puede ser posterior a la fecha hasta");
        }
        if (montoMinimo != null && montoMinimo.compareTo(BigDecimal.ZERO) < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El monto mínimo no puede ser negativo");
        }
        if (montoMaximo != null && montoMaximo.compareTo(BigDecimal.ZERO) < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El monto máximo no puede ser negativo");
        }
        if (montoMinimo != null && montoMaximo != null && montoMinimo.compareTo(montoMaximo) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El monto mínimo no puede superar el monto máximo");
        }
    }

    /**
     * Parsea búsqueda flexible: soporta #id, Borrador #id, 00001-00000042, 42,
     * o texto libre (cliente, CUIT o CAE) sin arrojar error 400.
     */
    private static CriterioBusqueda parsearCriterioBusqueda(String busqueda) {
        if (busqueda == null || busqueda.isBlank()) {
            return new CriterioBusqueda(null, null, null, false, null);
        }
        String limpio = busqueda.trim();
        if (limpio.toLowerCase().startsWith("borrador")) {
            String resto = limpio.replaceFirst("(?i)^borrador\\s*#?\\s*", "");
            Long parsedId = parseLongSeguro(resto);
            if (parsedId != null) {
                return new CriterioBusqueda(parsedId, null, null, false, null);
            }
        }
        if (limpio.startsWith("#")) {
            String resto = limpio.substring(1).trim();
            Long parsedId = parseLongSeguro(resto);
            if (parsedId != null) {
                return new CriterioBusqueda(parsedId, null, null, false, null);
            }
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El identificador precedido por # debe ser numérico (ej.: #15)");
        }
        if (limpio.matches("^\\d{1,5}-\\d{0,8}$")) {
            String[] partes = limpio.split("-", -1);
            Integer pv = Integer.parseInt(partes[0]);
            if (!partes[1].isBlank()) {
                return new CriterioBusqueda(null, pv, Long.parseLong(partes[1]), false, null);
            }
            return new CriterioBusqueda(null, pv, null, true, null);
        }
        if (limpio.matches("^\\d{1,8}$")) {
            return new CriterioBusqueda(null, null, Long.parseLong(limpio), false, null);
        }
        // Texto libre: nombre cliente, CUIT (ej. 30-12345678-1) o CAE (14 dígitos)
        return new CriterioBusqueda(null, null, null, false, limpio);
    }

    @Transactional(readOnly = true)
    public List<FacturaVentaReporteDTO> buscarFacturasParaReporte(
            LocalDate fechaDesde, LocalDate fechaHasta, EstadoFactura estado, BigDecimal montoMinimo,
            Long clienteId, String busqueda, Boolean informadaArca) {
        return buscarFacturasParaReporte(fechaDesde, fechaHasta, estado, montoMinimo, null,
                clienteId, null, null, null, null, busqueda, informadaArca);
    }

    @Transactional(readOnly = true)
    public List<FacturaVentaReporteDTO> buscarFacturasParaReporte(
            LocalDate fechaDesde, LocalDate fechaHasta, EstadoFactura estado,
            BigDecimal montoMinimo, BigDecimal montoMaximo,
            Long clienteId, Long puntoVentaId, TipoComprobante tipoComprobante,
            EstadoCobro estadoCobro, Long usuarioCargaId,
            String busqueda, Boolean informadaArca) {
        validarFiltros(fechaDesde, fechaHasta, montoMinimo, montoMaximo);
        CriterioBusqueda c = parsearCriterioBusqueda(busqueda);
        return facturaRepository.buscarFacturasFiltradas(
                fechaDesde, fechaHasta, estado, montoMinimo, montoMaximo,
                clienteId, puntoVentaId, tipoComprobante, estadoCobro, usuarioCargaId,
                c.id(), c.puntoVenta(), c.numero(), c.soloSinNumero(), c.textoLibre(), informadaArca);
    }

    @Transactional(readOnly = true)
    public RespuestaPaginadaDTO<FacturaVentaListadoDTO> buscarFacturasPaginadas(
            LocalDate fechaDesde, LocalDate fechaHasta, EstadoFactura estado, BigDecimal montoMinimo,
            Long clienteId, String busqueda, Boolean informadaArca,
            int pagina, int tamanio) {
        return buscarFacturasPaginadas(fechaDesde, fechaHasta, estado, montoMinimo, null,
                clienteId, null, null, null, null, busqueda, informadaArca, pagina, tamanio);
    }

    @Transactional(readOnly = true)
    public RespuestaPaginadaDTO<FacturaVentaListadoDTO> buscarFacturasPaginadas(
            LocalDate fechaDesde, LocalDate fechaHasta, EstadoFactura estado,
            BigDecimal montoMinimo, BigDecimal montoMaximo,
            Long clienteId, Long puntoVentaId, TipoComprobante tipoComprobante,
            EstadoCobro estadoCobro, Long usuarioCargaId,
            String busqueda, Boolean informadaArca,
            int pagina, int tamanio) {
        validarFiltros(fechaDesde, fechaHasta, montoMinimo, montoMaximo);
        CriterioBusqueda c = parsearCriterioBusqueda(busqueda);

        if (montoMaximo == null && puntoVentaId == null && tipoComprobante == null
                && estadoCobro == null && usuarioCargaId == null && c.textoLibre() == null) {
            return facturaRepository.buscarFacturasPaginadas(
                    fechaDesde, fechaHasta, estado, montoMinimo,
                    clienteId, c.id(), c.puntoVenta(), c.numero(), c.soloSinNumero(), informadaArca,
                    pagina, tamanio);
        }

        return facturaRepository.buscarFacturasPaginadas(
                fechaDesde, fechaHasta, estado, montoMinimo, montoMaximo,
                clienteId, puntoVentaId, tipoComprobante, estadoCobro, usuarioCargaId,
                c.id(), c.puntoVenta(), c.numero(), c.soloSinNumero(), c.textoLibre(), informadaArca,
                pagina, tamanio);
    }

    @Transactional(readOnly = true)
    public FacturaVentaDTO obtenerDetalle(Long id) {
        return convertirAFacturaVentaDTO(buscarFacturaConDetalles(id));
    }

    @Transactional
    public FacturaVentaDTO crearFactura(FacturaVentaRequestDTO dto) {
        return crearFactura(dto, null);
    }

    @Transactional
    public FacturaVentaDTO crearFactura(FacturaVentaRequestDTO dto, Long presupuestoOrigenId) {
        validarDatosObligatorios(dto);

        PuntoVenta puntoVenta = resolverPuntoVenta(dto.getPuntoVentaId());
        CondicionIva condicionIva = resolverCondicionIva(dto.getCondicionIvaId());
        TipoMoneda tipoMoneda = resolverTipoMoneda(dto.getTipoMonedaId());
        Cliente cliente = resolverCliente(dto.getClienteId());
        validarClienteSegunCondicionIva(cliente, condicionIva);
        Usuario usuario = obtenerUsuarioParaAuditoria();

        TipoComprobante tipoComprobante = resolverTipoComprobante(dto, condicionIva);
        FacturaVenta comprobanteAsociado = resolverComprobanteAsociado(dto, tipoComprobante, cliente);

        FacturaVenta factura = new FacturaVenta();
        factura.setPuntoVenta(puntoVenta);
        factura.setCondicionIva(condicionIva);
        factura.setTipoMoneda(tipoMoneda);
        factura.setCliente(cliente);
        factura.setTipoComprobante(tipoComprobante);
        factura.setComprobanteAsociado(comprobanteAsociado);
        factura.setPresupuestoOrigenId(presupuestoOrigenId);
        factura.setCondicionVenta(dto.getCondicionVenta() != null ? dto.getCondicionVenta() : CondicionVenta.CONTADO);
        factura.setEstado(EstadoFactura.BORRADOR);
        factura.setObservaciones(dto.getObservaciones() != null && !dto.getObservaciones().isBlank()
                ? dto.getObservaciones().trim() : null);
        factura.setFechaAlta(new Date());
        factura.setFechaModificacion(new Date());
        if (usuario != null) {
            factura.setUsuarioCarga(usuario);
            factura.setUsuarioModificacion(usuario);
        }

        agregarDetalles(factura, dto.getDetalles());
        aplicarConceptoYFechasServicio(factura, dto);
        factura.recalcularTotales();
        validarImporteTotalPositivo(factura);
        validarLimiteNotaCredito(comprobanteAsociado, tipoComprobante, factura.getImporteTotal(), null);

        FacturaVenta guardada = facturaVentaRepository.save(factura);
        if (auditoriaService != null) {
            auditoriaService.registrarConActor(
                    usuario, "COMPROBANTES", "CREAR", "FACTURA_VENTA", guardada.getId(),
                    formatearNumeroComprobante(guardada),
                    "Creó borrador " + tipoComprobante.getCodigoCorto() + " por $ " + guardada.getImporteTotal(),
                    "INFO",
                    Map.of("tipo", tipoComprobante.name(), "importeTotal", guardada.getImporteTotal()));
        }
        return convertirAFacturaVentaDTO(guardada);
    }

    @Transactional
    public FacturaVentaDTO actualizarFactura(Long id, FacturaVentaRequestDTO dto) {
        validarDatosObligatorios(dto);

        FacturaVenta factura = buscarFacturaConDetalles(id);
        if (!factura.getEstado().esEditable()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Solo se pueden editar facturas en estado Borrador o Rechazada");
        }

        Cliente cliente = resolverCliente(dto.getClienteId());
        CondicionIva condicionIva = resolverCondicionIva(dto.getCondicionIvaId());
        validarClienteSegunCondicionIva(cliente, condicionIva);
        PuntoVenta puntoVenta = resolverPuntoVenta(dto.getPuntoVentaId());
        TipoMoneda tipoMoneda = resolverTipoMoneda(dto.getTipoMonedaId());
        Usuario usuario = obtenerUsuarioParaAuditoria();

        TipoComprobante tipoComprobante = resolverTipoComprobante(dto, condicionIva);
        FacturaVenta comprobanteAsociado = resolverComprobanteAsociado(dto, tipoComprobante, cliente);

        factura.actualizarDatos(dto.getObservaciones(), cliente, condicionIva, puntoVenta, tipoMoneda, usuario);
        factura.setTipoComprobante(tipoComprobante);
        factura.setComprobanteAsociado(comprobanteAsociado);
        if (dto.getCondicionVenta() != null) {
            factura.setCondicionVenta(dto.getCondicionVenta());
        }

        factura.clearDetalles();
        agregarDetalles(factura, dto.getDetalles());
        aplicarConceptoYFechasServicio(factura, dto);
        factura.recalcularTotales();
        validarImporteTotalPositivo(factura);
        validarLimiteNotaCredito(comprobanteAsociado, tipoComprobante, factura.getImporteTotal(), factura.getId());

        FacturaVenta guardada = facturaVentaRepository.save(factura);
        if (auditoriaService != null) {
            auditoriaService.registrarConActor(
                    usuario, "COMPROBANTES", "EDITAR", "FACTURA_VENTA", guardada.getId(),
                    formatearNumeroComprobante(guardada),
                    "Editó borrador " + tipoComprobante.getCodigoCorto() + " (nuevo total $ " + guardada.getImporteTotal() + ")",
                    "INFO",
                    Map.of("importeTotal", guardada.getImporteTotal()));
        }
        return convertirAFacturaVentaDTO(guardada);
    }

    @Transactional
    public FacturaVentaDTO duplicarFactura(Long id) {
        FacturaVenta origen = buscarFacturaConDetalles(id);
        List<FacturaVentaDetalleRequestDTO> detalles = origen.getDetalles().stream()
                .map(d -> FacturaVentaDetalleRequestDTO.builder()
                        .articuloId(d.getListaPrecioArticulo() != null && d.getListaPrecioArticulo().getArticulo() != null
                                ? d.getListaPrecioArticulo().getArticulo().getId() : null)
                        .listaPrecioArticuloId(d.getListaPrecioArticulo() != null ? d.getListaPrecioArticulo().getId() : null)
                        .descripcion(d.getDescripcion())
                        .cantidad(d.getCantidad())
                        .porcentajeBonificacion(d.getPorcentajeBonificacion())
                        .alicuotaIva(d.getAlicuotaIva())
                        .build())
                .toList();

        FacturaVentaRequestDTO req = FacturaVentaRequestDTO.builder()
                .clienteId(origen.getCliente() != null ? origen.getCliente().getId() : null)
                .condicionIvaId(origen.getCondicionIva() != null ? origen.getCondicionIva().getId() : null)
                .puntoVentaId(origen.getPuntoVenta() != null ? origen.getPuntoVenta().getId() : null)
                .tipoMonedaId(origen.getTipoMoneda() != null ? origen.getTipoMoneda().getId() : null)
                .condicionVenta(origen.getCondicionVenta())
                .concepto(origen.getConcepto())
                .observaciones(origen.getObservaciones())
                .detalles(detalles)
                .build();

        return crearFactura(req);
    }

    /**
     * Emite una Nota de Crédito electrónica (A, B o C según letra original) asociada a una factura autorizada.
     * Reemplaza la anulación local ilegal de comprobantes ya autorizados con CAE.
     */
    public FacturaVentaDTO emitirNotaCredito(Long facturaOriginalId, EmitirNotaCreditoRequestDTO req) {
        TransactionTemplate tx = new TransactionTemplate(transactionManager);
        Long ncId = tx.execute(status -> {
            FacturaVenta original = buscarFacturaConDetalles(facturaOriginalId);
            if (original.getEstado() != EstadoFactura.AUTORIZADA) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Solo podés emitir una Nota de Crédito sobre un comprobante autorizado");
            }
            if (original.getTipoComprobante() != null && original.getTipoComprobante().isNotaCredito()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "No podés emitir una Nota de Crédito sobre otra Nota de Crédito");
            }
            BigDecimal yaAcreditado = facturaVentaRepository.sumarNotasCreditoPorComprobanteAsociado(
                    original.getId(), ESTADOS_NC_ACTIVAS);
            if (yaAcreditado == null) yaAcreditado = BigDecimal.ZERO;
            BigDecimal totalOrig = original.getImporteTotal() != null ? original.getImporteTotal() : BigDecimal.ZERO;
            if (yaAcreditado.compareTo(totalOrig) >= 0) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Este comprobante ya cuenta con Notas de Crédito por el total emitido");
            }
            if (yaAcreditado.compareTo(BigDecimal.ZERO) > 0) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Este comprobante ya posee una Nota de Crédito parcial ($ " + yaAcreditado
                                + "). Emití una Nota de Crédito manual por el saldo restante ($ "
                                + totalOrig.subtract(yaAcreditado).setScale(2, RoundingMode.HALF_UP) + ")");
            }

            TipoComprobante tipoOriginal = original.getTipoComprobante() != null
                    ? original.getTipoComprobante() : TipoComprobante.FACTURA_C;
            TipoComprobante tipoNc = tipoOriginal.getNotaCreditoCorrespondiente();
            Usuario usuario = obtenerUsuarioParaAuditoria();

            FacturaVenta nc = new FacturaVenta();
            nc.setPuntoVenta(original.getPuntoVenta());
            nc.setCondicionIva(original.getCondicionIva());
            nc.setTipoMoneda(original.getTipoMoneda());
            nc.setCliente(original.getCliente());
            nc.setTipoComprobante(tipoNc);
            nc.setConcepto(original.getConcepto() != null ? original.getConcepto() : ConceptoFactura.PRODUCTOS);
            nc.setFechaServicioDesde(original.getFechaServicioDesde());
            nc.setFechaServicioHasta(original.getFechaServicioHasta());
            nc.setFechaVencimientoPago(original.getFechaVencimientoPago());
            nc.setCondicionVenta(original.getCondicionVenta());
            nc.setComprobanteAsociado(original);
            nc.setEstado(EstadoFactura.BORRADOR);

            String nroOrig = original.getNumero() != null && original.getPuntoVenta() != null
                    ? FormatoComprobante.formatearNumeroComprobante(original.getPuntoVenta().getNumero(), original.getNumero())
                    : "#" + original.getId();
            String motivo = req != null && req.getMotivo() != null && !req.getMotivo().isBlank()
                    ? req.getMotivo().trim()
                    : "Anulación fiscal de " + tipoOriginal.getDenominacion() + " " + nroOrig;
            nc.setObservaciones(motivo);
            nc.setFechaAlta(new Date());
            nc.setFechaModificacion(new Date());
            if (usuario != null) {
                nc.setUsuarioCarga(usuario);
                nc.setUsuarioModificacion(usuario);
            }

            boolean calculaIva = tipoNc.calculaIvaInterno();
            for (FacturaVentaDetalle detOrig : original.getDetalles()) {
                FacturaVentaDetalle detNc = FacturaVentaDetalle.builder()
                        .listaPrecioArticulo(detOrig.getListaPrecioArticulo())
                        .descripcion(detOrig.getDescripcion())
                        .cantidad(detOrig.getCantidad())
                        .precioUnitario(detOrig.getPrecioUnitario())
                        .porcentajeBonificacion(detOrig.getPorcentajeBonificacion())
                        .alicuotaIva(detOrig.getAlicuotaIva())
                        .build();
                detNc.calcularImportes(calculaIva);
                nc.addDetalle(detNc);
            }
            nc.recalcularTotales();
            FacturaVenta guardada = facturaVentaRepository.save(nc);
            if (auditoriaService != null) {
                auditoriaService.registrarConActor(
                        usuario, "COMPROBANTES", "EMITIR_NC", "FACTURA_VENTA", original.getId(),
                        nroOrig,
                        "Generó " + tipoNc.getDenominacion() + " sobre " + tipoOriginal.getCodigoCorto() + " " + nroOrig + " · " + motivo,
                        "CRITICO",
                        Map.of("notaCreditoId", guardada.getId(), "motivo", motivo, "importeTotal", guardada.getImporteTotal()));
            }
            return guardada.getId();
        });

        boolean autorizar = req == null || req.isAutorizarInmediatamente();
        if (autorizar && ncId != null) {
            informarArca(ncId);
        }
        return obtenerDetalle(ncId);
    }

    @Transactional
    public void eliminarFactura(Long id) {
        FacturaVenta factura = buscarFactura(id);
        if (!factura.getEstado().esEliminable()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Solo se pueden eliminar facturas en estado Borrador");
        }
        String ref = formatearNumeroComprobante(factura);
        BigDecimal total = factura.getImporteTotal();
        facturaVentaRepository.delete(factura);
        if (auditoriaService != null) {
            auditoriaService.registrar(
                    "COMPROBANTES", "ELIMINAR", "FACTURA_VENTA", id, ref,
                    "Eliminó borrador " + ref + (total != null ? " ($ " + total + ")" : ""),
                    "CRITICO", null);
        }
    }

    @Transactional
    public FacturaVentaDTO anularFactura(Long id) {
        FacturaVenta factura = buscarFacturaConDetalles(id);
        if (!factura.getEstado().esAnulable()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No se puede anular una factura en su estado actual");
        }
        Usuario actor = obtenerUsuarioParaAuditoria();
        factura.anular(actor);
        FacturaVenta guardada = facturaVentaRepository.save(factura);
        if (auditoriaService != null) {
            String ref = formatearNumeroComprobante(guardada);
            auditoriaService.registrarConActor(
                    actor, "COMPROBANTES", "ANULAR", "FACTURA_VENTA", guardada.getId(), ref,
                    "Anuló comprobante " + ref, "CRITICO", null);
        }
        return convertirAFacturaVentaDTO(guardada);
    }

    private static final List<EstadoFactura> ESTADOS_INFORMABLES =
            List.of(EstadoFactura.BORRADOR, EstadoFactura.RECHAZADA);

    public ResultadoAutorizacionDTO informarArca(Long id) {
        TransactionTemplate tx = new TransactionTemplate(transactionManager);
        FacturaVenta factura = tx.execute(status -> reservarEnProceso(id));
        if (factura == null) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo preparar la factura");
        }
        return autorizarConArca(factura, tx);
    }

    public List<ResultadoAutorizacionDTO> informarArcaLote(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }

        List<Long> idsLimpios = ids.stream().filter(Objects::nonNull).distinct().toList();
        if (idsLimpios.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Indicá al menos una factura válida para informar a ARCA");
        }

        TransactionTemplate tx = new TransactionTemplate(transactionManager);
        Map<Long, FacturaVenta> reservadas = new LinkedHashMap<>();
        Map<Long, ResultadoAutorizacionDTO> resultados = new LinkedHashMap<>();

        tx.executeWithoutResult(status -> {
            for (Long id : idsLimpios) {
                try {
                    reservadas.put(id, reservarEnProceso(id));
                } catch (ResponseStatusException rse) {
                    log.warn("Factura ID {} no pudo reservarse en lote: {}", id, rse.getReason());
                    resultados.put(id, ResultadoAutorizacionDTO.builder()
                            .id(id)
                            .estado(obtenerEstadoActual(id))
                            .motivoRechazo(rse.getReason())
                            .mensaje(rse.getReason())
                            .build());
                }
            }
        });

        for (Long id : idsLimpios) {
            FacturaVenta factura = reservadas.get(id);
            if (factura == null) continue;
            try {
                resultados.put(id, autorizarConArca(factura, tx));
            } catch (Exception ex) {
                log.error("Error al procesar factura ID {} en lote: {}", id, ex.getMessage(), ex);
                String motivo = "No se pudo autorizar el comprobante por un error interno";
                EstadoFactura estadoActual = revertirEnProcesoSiFalla(id, motivo, tx);
                resultados.put(id, ResultadoAutorizacionDTO.builder()
                        .id(id).estado(estadoActual).motivoRechazo(motivo).mensaje(motivo).build());
            }
        }

        return new ArrayList<>(resultados.values());
    }

    private FacturaVenta reservarEnProceso(Long id) {
        int actualizadas = facturaVentaRepository.marcarEnProceso(
                id, EstadoFactura.EN_PROCESO, ESTADOS_INFORMABLES, new Date(), obtenerUsuarioParaAuditoria());
        FacturaVenta factura = buscarFacturaConDetalles(id);
        if (actualizadas == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La factura no puede informarse en su estado actual (" + factura.getEstado() + ")");
        }
        return factura;
    }

    private ResultadoAutorizacionDTO autorizarConArca(FacturaVenta facturaPreparada, TransactionTemplate tx) {
        Long id = facturaPreparada.getId();
        ResultadoAutorizacionArca resultadoArca;
        try {
            resultadoArca = arcaGateway.solicitarAutorizacion(facturaPreparada);
        } catch (Exception ex) {
            log.error("Error inesperado al solicitar autorización ARCA para factura {}: {}", id, ex.getMessage(), ex);
            revertirEnProcesoSiFalla(id, "No se pudo completar la comunicación con ARCA", tx);
            throw ex;
        }

        FacturaVenta guardada = tx.execute(status -> {
            FacturaVenta factura = buscarFacturaConDetalles(id);
            Usuario usuario = obtenerUsuarioParaAuditoria();
            if (resultadoArca.isAutorizado()) {
                factura.autorizar(
                        resultadoArca.getNumeroComprobante(),
                        resultadoArca.getFechaEmision(),
                        resultadoArca.getCae(),
                        resultadoArca.getCaeVencimiento(),
                        usuario
                );
                return facturaVentaRepository.save(factura);
            } else {
                factura.rechazar(resultadoArca.getMotivoRechazo(), usuario);
                FacturaVenta rejected = facturaVentaRepository.save(factura);
                if (auditoriaService != null) {
                    String ref = formatearNumeroComprobante(rejected);
                    auditoriaService.registrarConActor(
                            usuario, "COMPROBANTES", "RECHAZAR_ARCA", "FACTURA_VENTA", rejected.getId(), ref,
                            "ARCA rechazó " + ref + ": " + (resultadoArca.getMotivoRechazo() != null ? resultadoArca.getMotivoRechazo() : "Sin detalle"),
                            "CRITICO", null);
                }
                return rejected;
            }
        });

        if (guardada == null) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo guardar el resultado de ARCA");
        }

        if (resultadoArca.isAutorizado()) {
            try {
                tx.executeWithoutResult(status -> aplicarEfectosPostAutorizacion(id));
            } catch (Exception postEx) {
                log.error("CAE {} guardado para factura {}, pero falló un efecto post-autorización (stock/cobro/NC): {}",
                        guardada.getCae(), id, postEx.getMessage(), postEx);
            }
        }

        return ResultadoAutorizacionDTO.builder()
                .id(guardada.getId())
                .numero(guardada.getNumero())
                .estado(guardada.getEstado())
                .cae(guardada.getCae())
                .caeFechaVencimiento(guardada.getCaeFechaVencimiento())
                .fechaEmision(guardada.getFechaEmision())
                .motivoRechazo(guardada.getMotivoRechazo())
                .mensaje(resultadoArca.getMensaje())
                .build();
    }

    private EstadoFactura obtenerEstadoActual(Long id) {
        return facturaVentaRepository.findById(id)
                .filter(f -> f.getFechaBaja() == null)
                .map(FacturaVenta::getEstado)
                .orElse(null);
    }

    private EstadoFactura revertirEnProcesoSiFalla(Long id, String motivoFallo, TransactionTemplate tx) {
        try {
            return tx.execute(status -> {
                Optional<FacturaVenta> opt = facturaVentaRepository.findById(id)
                        .filter(f -> f.getFechaBaja() == null);
                if (opt.isEmpty()) return null;
                FacturaVenta f = opt.get();
                if (f.getEstado() == EstadoFactura.EN_PROCESO) {
                    f.rechazar(motivoFallo, obtenerUsuarioParaAuditoria());
                    facturaVentaRepository.save(f);
                }
                return f.getEstado();
            });
        } catch (Exception e) {
            log.warn("No se pudo actualizar el estado de fallback para la factura {}: {}", id, e.getMessage());
            return EstadoFactura.RECHAZADA;
        }
    }

    public FacturaVentaDTO convertirAFacturaVentaDTO(FacturaVenta factura) {
        if (factura == null) return null;

        List<FacturaVentaDetalleDTO> detalles = factura.getDetalles() == null
                ? List.of()
                : factura.getDetalles().stream().filter(Objects::nonNull)
                        .map(this::convertirAFacturaVentaDetalleDTO).toList();

        BigDecimal importeNeto = detalles.stream()
                .map(FacturaVentaDetalleDTO::getImporteNeto)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal importeIva = detalles.stream()
                .map(FacturaVentaDetalleDTO::getImporteIva)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        Cliente cliente = factura.getCliente();
        CondicionIva condicionIva = factura.getCondicionIva();
        PuntoVenta puntoVenta = factura.getPuntoVenta();
        TipoMoneda tipoMoneda = factura.getTipoMoneda();
        TipoComprobante tipoComp = factura.getTipoComprobante() != null
                ? factura.getTipoComprobante() : TipoComprobante.FACTURA_C;
        FacturaVenta asoc = factura.getComprobanteAsociado();

        String emailCli = cliente != null && cliente.getContacto() != null ? cliente.getContacto().getEmail() : null;
        String telCli = cliente != null && cliente.getContacto() != null
                ? (cliente.getContacto().getCelular() != null ? cliente.getContacto().getCelular() : cliente.getContacto().getTelefono())
                : null;

        return FacturaVentaDTO.builder()
                .id(factura.getId())
                .numero(factura.getNumero())
                .numeroComprobante(formatearNumeroComprobante(factura))
                .fechaEmision(factura.getFechaEmision())
                .tipoComprobante(tipoComp)
                .tipoComprobanteCodigoCorto(tipoComp.getCodigoCorto())
                .tipoComprobanteLetra(tipoComp.getLetra())
                .tipoComprobanteCodigoAfip(tipoComp.getCodigoAfip())
                .concepto(factura.getConcepto() != null ? factura.getConcepto() : ConceptoFactura.PRODUCTOS)
                .fechaServicioDesde(factura.getFechaServicioDesde())
                .fechaServicioHasta(factura.getFechaServicioHasta())
                .fechaVencimientoPago(factura.getFechaVencimientoPago())
                .condicionVenta(factura.getCondicionVenta() != null ? factura.getCondicionVenta() : CondicionVenta.CONTADO)
                .estadoCobro(factura.getEstadoCobro() != null ? factura.getEstadoCobro() : EstadoCobro.NO_APLICA)
                .comprobanteAsociadoId(asoc != null ? asoc.getId() : null)
                .comprobanteAsociadoNumero(asoc != null ? formatearNumeroComprobante(asoc) : null)
                .presupuestoOrigenId(factura.getPresupuestoOrigenId())
                .clienteId(cliente != null ? cliente.getId() : null)
                .clienteDenominacion(cliente != null && cliente.getDenominacion() != null && !cliente.getDenominacion().isBlank()
                        ? cliente.getDenominacion() : "Consumidor Final")
                .clienteCuitCuil(cliente != null ? cliente.getCuitCuil() : null)
                .clienteEmail(emailCli)
                .clienteTelefono(telCli)
                .condicionIvaId(condicionIva != null ? condicionIva.getId() : null)
                .condicionIva(condicionIva != null ? condicionIva.getDenominacion() : "")
                .puntoVentaId(puntoVenta != null ? puntoVenta.getId() : null)
                .puntoVentaNumero(puntoVenta != null ? puntoVenta.getNumero() : null)
                .puntoVentaDescripcion(puntoVenta != null ? puntoVenta.getDescripcion() : "")
                .tipoMonedaId(tipoMoneda != null ? tipoMoneda.getId() : null)
                .tipoMoneda(tipoMoneda != null ? tipoMoneda.getDenominacion() : "")
                .tipoMonedaSimbolo(tipoMoneda != null ? tipoMoneda.getSimbolo() : "")
                .importeNeto(importeNeto)
                .importeIva(importeIva)
                .importeTotal(factura.getImporteTotal())
                .importeCobrado(factura.getImporteCobrado())
                .importeSaldo(factura.getImporteSaldo())
                .estado(factura.getEstado())
                .cae(factura.getCae())
                .caeFechaVencimiento(factura.getCaeFechaVencimiento())
                .resultadoAfip(factura.getResultadoAfip())
                .motivoRechazo(factura.getMotivoRechazo())
                .observaciones(factura.getObservaciones())
                .tokenPublico(factura.getTokenPublico())
                .fechaAlta(factura.getFechaAlta())
                .fechaModificacion(factura.getFechaModificacion())
                .fechaAnulacion(factura.getFechaAnulacion())
                .usuarioCargaNombre(factura.getUsuarioCarga() != null ? factura.getUsuarioCarga().getUsuario() : null)
                .usuarioModificacionNombre(factura.getUsuarioModificacion() != null ? factura.getUsuarioModificacion().getUsuario() : null)
                .detalles(detalles)
                .build();
    }

    private FacturaVentaDetalleDTO convertirAFacturaVentaDetalleDTO(FacturaVentaDetalle detalle) {
        if (detalle == null) return null;
        ListaPrecioArticulo listaPrecioArticulo = detalle.getListaPrecioArticulo();
        Articulo articulo = listaPrecioArticulo != null ? listaPrecioArticulo.getArticulo() : null;
        ListaPrecio listaPrecio = listaPrecioArticulo != null ? listaPrecioArticulo.getListaPrecio() : null;

        String desc = detalle.getDescripcion();
        if ((desc == null || desc.isBlank()) && articulo != null) {
            desc = articulo.getDenominacion();
        }

        return FacturaVentaDetalleDTO.builder()
                .id(detalle.getId())
                .articuloId(articulo != null ? articulo.getId() : null)
                .codigoArticulo(articulo != null ? articulo.getCodigo() : null)
                .denominacionArticulo(articulo != null ? articulo.getDenominacion() : null)
                .listaPrecioArticuloId(listaPrecioArticulo != null ? listaPrecioArticulo.getId() : null)
                .listaPrecio(listaPrecio != null ? listaPrecio.getDenominacion() : null)
                .descripcion(desc != null ? desc : "Detalle")
                .cantidad(detalle.getCantidad())
                .precioUnitario(detalle.getPrecioUnitario())
                .porcentajeBonificacion(detalle.getPorcentajeBonificacion())
                .alicuotaIva(detalle.getAlicuotaIva())
                .importeNeto(detalle.getImporteNeto())
                .importeIva(detalle.getImporteIva())
                .importeSubtotal(detalle.getImporteSubtotal())
                .controlaStock(articulo != null && articulo.isControlaStock())
                .articuloTipo(articulo != null ? articulo.getTipo() : TipoArticulo.PRODUCTO)
                .stockActual(articulo != null ? articulo.getStockActual() : null)
                .unidadMedida(articulo != null ? articulo.getUnidadMedida() : "u.")
                .build();
    }

    private void agregarDetalles(FacturaVenta factura, List<FacturaVentaDetalleRequestDTO> detallesDto) {
        if (detallesDto == null || detallesDto.isEmpty()) return;
        boolean calculaIva = factura.getTipoComprobante() != null && factura.getTipoComprobante().calculaIvaInterno();
        Map<ClaveDetalle, FacturaVentaDetalle> detallesAgrupados = new LinkedHashMap<>();
        for (FacturaVentaDetalleRequestDTO detalleDto : detallesDto) {
            ListaPrecioArticulo listaPrecioArticulo = resolverListaPrecioArticulo(detalleDto);
            Long listaPrecioArticuloId = listaPrecioArticulo.getId();
            double bonif = detalleDto.getPorcentajeBonificacion() != null ? detalleDto.getPorcentajeBonificacion() : 0.0;
            String descNormalizada = detalleDto.getDescripcion() != null ? detalleDto.getDescripcion().trim() : "";

            BigDecimal alicuotaEfectiva = !calculaIva
                    ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                    : (detalleDto.getAlicuotaIva() != null
                            ? detalleDto.getAlicuotaIva().setScale(2, RoundingMode.HALF_UP)
                            : (listaPrecioArticulo.getArticulo() != null && listaPrecioArticulo.getArticulo().getAlicuotaIva() != null
                                    ? listaPrecioArticulo.getArticulo().getAlicuotaIva().setScale(2, RoundingMode.HALF_UP)
                                    : new BigDecimal("21.00")));

            BigDecimal precioEfectivo = (detalleDto.getPrecioUnitario() != null && detalleDto.getPrecioUnitario().compareTo(BigDecimal.ZERO) > 0)
                    ? detalleDto.getPrecioUnitario().setScale(2, RoundingMode.HALF_UP)
                    : (listaPrecioArticulo.getPrecioVenta() != null
                            ? listaPrecioArticulo.getPrecioVenta().setScale(2, RoundingMode.HALF_UP)
                            : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));

            ClaveDetalle clave = listaPrecioArticuloId != null
                    ? new ClaveDetalle(listaPrecioArticuloId, precioEfectivo, bonif, descNormalizada, alicuotaEfectiva)
                    : null;

            FacturaVentaDetalle existente = clave != null ? detallesAgrupados.get(clave) : null;
            if (existente != null) {
                double cantidadExtra = detalleDto.getCantidad() > 0 ? detalleDto.getCantidad() : 1.0;
                existente.setCantidad(existente.getCantidad() + cantidadExtra);
                existente.calcularImportes(calculaIva);
                continue;
            }

            FacturaVentaDetalle detalle = FacturaVentaDetalle.crear(
                    listaPrecioArticulo,
                    descNormalizada.isEmpty() ? null : descNormalizada,
                    detalleDto.getCantidad(),
                    detalleDto.getPrecioUnitario(),
                    bonif,
                    detalleDto.getAlicuotaIva(),
                    calculaIva);
            factura.addDetalle(detalle);
            if (clave != null) {
                detallesAgrupados.put(clave, detalle);
            }
        }
    }

    private TipoComprobante resolverTipoComprobante(FacturaVentaRequestDTO dto, CondicionIva condicionIvaReceptor) {
        String condEmisor = "MONOTRIBUTO";
        if (configuracionService != null) {
            ConfiguracionEmisor cfg = configuracionService.obtenerEntidad();
            if (cfg != null && cfg.getCondicionIva() != null) {
                condEmisor = cfg.getCondicionIva();
            }
        }
        Integer codAfipRec = condicionIvaReceptor != null ? condicionIvaReceptor.getCodigoAfip() : null;
        String denomRec = condicionIvaReceptor != null ? condicionIvaReceptor.getDenominacion() : null;
        TipoComprobante facturaEsperada = TipoComprobante.resolverFactura(condEmisor, codAfipRec, denomRec);

        if (dto.getTipoComprobante() == null) {
            return facturaEsperada;
        }
        TipoComprobante solicitado = dto.getTipoComprobante();
        if (!solicitado.getLetra().equals(facturaEsperada.getLetra())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El tipo de comprobante " + solicitado.getDenominacion()
                            + " no es compatible con la condición fiscal del emisor y receptor (corresponde letra "
                            + facturaEsperada.getLetra() + ")");
        }
        return solicitado;
    }

    private FacturaVenta resolverComprobanteAsociado(FacturaVentaRequestDTO dto, TipoComprobante tipo, Cliente cliente) {
        if (dto.getComprobanteAsociadoId() == null) {
            if (tipo.requiereComprobanteAsociado()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Las Notas de Crédito y Débito requieren indicar el comprobante asociado");
            }
            return null;
        }
        FacturaVenta asoc = facturaVentaRepository.findById(dto.getComprobanteAsociadoId())
                .filter(f -> f.getFechaBaja() == null)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "El comprobante asociado seleccionado no existe"));
        if (asoc.getEstado() != EstadoFactura.AUTORIZADA) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El comprobante asociado debe estar autorizado ante ARCA");
        }
        if (tipo.isNotaCredito() && asoc.getTipoComprobante() != null && asoc.getTipoComprobante().isNotaCredito()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "No podés asociar una Nota de Crédito a otra Nota de Crédito");
        }
        if (asoc.getTipoComprobante() != null && !asoc.getTipoComprobante().getLetra().equals(tipo.getLetra())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La letra del comprobante (" + tipo.getLetra() + ") debe coincidir con la del comprobante asociado ("
                            + asoc.getTipoComprobante().getLetra() + ")");
        }
        Long cliId = cliente != null ? cliente.getId() : null;
        Long asocCliId = asoc.getCliente() != null ? asoc.getCliente().getId() : null;
        if (!Objects.equals(cliId, asocCliId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El cliente debe coincidir con el del comprobante asociado");
        }
        return asoc;
    }

    private void validarLimiteNotaCredito(FacturaVenta original, TipoComprobante tipo, BigDecimal montoNc, Long excluirNcId) {
        if (original == null || tipo == null || !tipo.isNotaCredito()) return;
        BigDecimal yaAcreditado = facturaVentaRepository.sumarNotasCreditoPorComprobanteAsociado(
                original.getId(), ESTADOS_NC_ACTIVAS);
        if (yaAcreditado == null) yaAcreditado = BigDecimal.ZERO;
        if (excluirNcId != null) {
            BigDecimal propio = facturaVentaRepository.findById(excluirNcId)
                    .map(FacturaVenta::getImporteTotal)
                    .orElse(BigDecimal.ZERO);
            yaAcreditado = yaAcreditado.subtract(propio).max(BigDecimal.ZERO);
        }
        BigDecimal disponible = (original.getImporteTotal() != null ? original.getImporteTotal() : BigDecimal.ZERO)
                .subtract(yaAcreditado);
        if (montoNc != null && montoNc.compareTo(disponible) > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "El importe de la Nota de Crédito ($ " + montoNc
                            + ") supera el saldo acreditable disponible del comprobante original ($ "
                            + disponible.max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP) + ")");
        }
    }

    private void aplicarEfectosPostAutorizacion(Long facturaId) {
        FacturaVenta saved = buscarFacturaConDetalles(facturaId);
        Usuario usuario = obtenerUsuarioParaAuditoria();

        if (stockService != null) {
            stockService.aplicarImpactoComprobanteAutorizado(saved, usuario);
        }
        if (cobroService != null) {
            cobroService.registrarCobroAutomaticoSiContado(saved, usuario);
        }
        if (saved.getTipoComprobante() != null && saved.getTipoComprobante().isNotaCredito()
                && saved.getComprobanteAsociado() != null) {
            FacturaVenta orig = saved.getComprobanteAsociado();
            BigDecimal totalAcreditado = facturaVentaRepository.sumarNotasCreditoPorComprobanteAsociado(
                    orig.getId(), List.of(EstadoFactura.AUTORIZADA));
            if (totalAcreditado == null) totalAcreditado = saved.getImporteTotal();
            BigDecimal cobradoOrig = orig.getImporteCobrado() != null ? orig.getImporteCobrado() : BigDecimal.ZERO;
            BigDecimal totalOrig = orig.getImporteTotal() != null ? orig.getImporteTotal() : BigDecimal.ZERO;
            BigDecimal nuevoSaldo = totalOrig.subtract(cobradoOrig).subtract(totalAcreditado)
                    .max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
            orig.setImporteSaldo(nuevoSaldo);
            if (totalAcreditado.compareTo(totalOrig) >= 0) {
                orig.setEstadoCobro(EstadoCobro.ACREDITADA);
            } else {
                orig.actualizarEstadoCobroPorSaldo();
            }
            facturaVentaRepository.save(orig);
        }
        if (auditoriaService != null) {
            String ref = formatearNumeroComprobante(saved);
            auditoriaService.registrarConActor(
                    usuario, "COMPROBANTES", "AUTORIZAR_ARCA", "FACTURA_VENTA", saved.getId(), ref,
                    "Autorizó " + (saved.getTipoComprobante() != null ? saved.getTipoComprobante().getCodigoCorto() : "FC")
                            + " " + ref + " por $ " + saved.getImporteTotal() + " · CAE " + saved.getCae(),
                    "IMPORTANTE",
                    Map.of("cae", saved.getCae() != null ? saved.getCae() : "", "importeTotal", saved.getImporteTotal()));
        }
    }

    private static Long parseLongSeguro(String raw) {
        if (raw == null || !raw.matches("^\\d{1,18}$")) return null;
        try {
            return Long.parseLong(raw);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private void aplicarConceptoYFechasServicio(FacturaVenta factura, FacturaVentaRequestDTO dto) {
        ConceptoFactura concepto = dto.getConcepto();
        if (concepto == null) {
            boolean hayProductos = false;
            boolean hayServicios = false;
            for (FacturaVentaDetalle d : factura.getDetalles()) {
                Articulo art = d.getListaPrecioArticulo() != null ? d.getListaPrecioArticulo().getArticulo() : null;
                if (art != null && art.getTipo() == TipoArticulo.SERVICIO) {
                    hayServicios = true;
                } else {
                    hayProductos = true;
                }
            }
            if (hayProductos && hayServicios) concepto = ConceptoFactura.PRODUCTOS_Y_SERVICIOS;
            else if (hayServicios) concepto = ConceptoFactura.SERVICIOS;
            else concepto = ConceptoFactura.PRODUCTOS;
        }
        factura.setConcepto(concepto);
        if (concepto.requiereFechasServicio()) {
            LocalDate hoy = LocalDate.now();
            factura.setFechaServicioDesde(dto.getFechaServicioDesde() != null ? dto.getFechaServicioDesde() : hoy.withDayOfMonth(1));
            factura.setFechaServicioHasta(dto.getFechaServicioHasta() != null ? dto.getFechaServicioHasta() : hoy);
            factura.setFechaVencimientoPago(dto.getFechaVencimientoPago() != null ? dto.getFechaVencimientoPago() : hoy.plusDays(10));
        } else {
            factura.setFechaServicioDesde(null);
            factura.setFechaServicioHasta(null);
            factura.setFechaVencimientoPago(null);
        }
    }

    private void validarDatosObligatorios(FacturaVentaRequestDTO dto) {
        if (dto == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Los datos de la factura son obligatorios");
        if (dto.getPuntoVentaId() == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El punto de venta es obligatorio");
        if (dto.getCondicionIvaId() == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La condición de IVA es obligatoria");
        if (dto.getTipoMonedaId() == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La moneda es obligatoria");
        if (dto.getDetalles() == null || dto.getDetalles().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La factura debe tener al menos un artículo");
        }
    }

    private void validarClienteSegunCondicionIva(Cliente cliente, CondicionIva condicionIva) {
        if (cliente != null || condicionIva == null) return;
        String denom = condicionIva.getDenominacion() != null ? condicionIva.getDenominacion().toLowerCase() : "";
        if (!denom.contains("consumidor final")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El cliente es obligatorio para la condición de IVA seleccionada (" + condicionIva.getDenominacion() + ")");
        }
    }

    private void validarImporteTotalPositivo(FacturaVenta factura) {
        if (factura.getImporteTotal() == null || factura.getImporteTotal().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El importe total de la factura debe ser mayor a cero");
        }
    }

    private FacturaVenta buscarFactura(Long id) {
        return facturaVentaRepository.findById(id)
                .filter(f -> f.getFechaBaja() == null)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La factura solicitada no existe"));
    }

    private FacturaVenta buscarFacturaConDetalles(Long id) {
        return facturaVentaRepository.buscarConDetalles(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La factura solicitada no existe"));
    }

    private PuntoVenta resolverPuntoVenta(Long id) {
        return puntoVentaRepository.findById(id)
                .filter(pv -> pv.getFechaBaja() == null)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "El punto de venta seleccionado no existe"));
    }

    private CondicionIva resolverCondicionIva(Long id) {
        return condicionIvaRepository.findById(id)
                .filter(ci -> ci.getFechaBaja() == null)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "La condición de IVA seleccionada no existe"));
    }

    private TipoMoneda resolverTipoMoneda(Long id) {
        return tipoMonedaRepository.findById(id)
                .filter(tm -> tm.getFechaBaja() == null)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "La moneda seleccionada no existe"));
    }

    private Cliente resolverCliente(Long id) {
        if (id == null) return null;
        return clienteRepository.findById(id)
                .filter(c -> c.getFechaBaja() == null)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "El cliente seleccionado no existe"));
    }

    private ListaPrecioArticulo resolverListaPrecioArticulo(FacturaVentaDetalleRequestDTO detalleDto) {
        if (detalleDto.getListaPrecioArticuloId() != null) {
            ListaPrecioArticulo lista = listaPrecioArticuloRepository
                    .findById(detalleDto.getListaPrecioArticuloId())
                    .filter(lpa -> lpa.getFechaBaja() == null)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "La lista de precios seleccionada para el artículo no existe"));
            if (detalleDto.getArticuloId() != null && lista.getArticulo() != null
                    && !lista.getArticulo().getId().equals(detalleDto.getArticuloId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "La lista de precios indicada no pertenece al artículo seleccionado");
            }
            return lista;
        }
        if (detalleDto.getArticuloId() != null) {
            return listaPrecioArticuloRepository
                    .findFirstByArticuloIdAndFechaBajaIsNullOrderByIdAsc(detalleDto.getArticuloId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "El artículo seleccionado no tiene una lista de precios vigente"));
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Indicá un artículo y una lista de precios válida para cada detalle");
    }

    private Usuario obtenerUsuarioParaAuditoria() {
        return auditorAware.getCurrentAuditor()
                .orElseGet(() -> usuarioRepository.findById(1L).orElse(null));
    }

    private static String formatearNumeroComprobante(FacturaVenta factura) {
        if (factura == null || factura.getNumero() == null) return null;
        int ptoVta = (factura.getPuntoVenta() != null) ? factura.getPuntoVenta().getNumero() : 1;
        return FormatoComprobante.formatearNumeroComprobante(ptoVta, factura.getNumero());
    }
}
