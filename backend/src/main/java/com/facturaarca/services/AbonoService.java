package com.facturaarca.services;

import com.facturaarca.dto.AbonoMensualDTO;
import com.facturaarca.dto.AbonoMensualRequestDTO;
import com.facturaarca.dto.FacturaVentaDTO;
import com.facturaarca.dto.FacturaVentaDetalleRequestDTO;
import com.facturaarca.dto.FacturaVentaRequestDTO;
import com.facturaarca.entities.AbonoDetalle;
import com.facturaarca.entities.AbonoMensual;
import com.facturaarca.entities.Articulo;
import com.facturaarca.entities.Cliente;
import com.facturaarca.entities.CondicionIva;
import com.facturaarca.entities.FacturaVenta;
import com.facturaarca.entities.FacturaVentaDetalle;
import com.facturaarca.entities.ListaPrecio;
import com.facturaarca.entities.ListaPrecioArticulo;
import com.facturaarca.entities.PuntoVenta;
import com.facturaarca.entities.TipoMoneda;
import com.facturaarca.entities.Usuario;
import com.facturaarca.enums.ConceptoFactura;
import com.facturaarca.enums.CondicionVenta;
import com.facturaarca.enums.TipoArticulo;
import com.facturaarca.repository.AbonoMensualRepository;
import com.facturaarca.repository.ClienteRepository;
import com.facturaarca.repository.CondicionIvaRepository;
import com.facturaarca.repository.FacturaVentaRepository;
import com.facturaarca.repository.ListaPrecioArticuloRepository;
import com.facturaarca.repository.ListaPrecioRepository;
import com.facturaarca.repository.PuntoVentaRepository;
import com.facturaarca.repository.TipoMonedaRepository;
import lombok.RequiredArgsConstructor;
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
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AbonoService {

    private final AbonoMensualRepository abonoRepository;
    private final ClienteRepository clienteRepository;
    private final CondicionIvaRepository condicionIvaRepository;
    private final PuntoVentaRepository puntoVentaRepository;
    private final TipoMonedaRepository tipoMonedaRepository;
    private final ListaPrecioRepository listaPrecioRepository;
    private final ListaPrecioArticuloRepository listaPrecioArticuloRepository;
    private final FacturaVentaRepository facturaVentaRepository;
    private final FacturaService facturaService;
    private final AuditorAware<Usuario> auditorAware;

    @Autowired(required = false)
    private PlatformTransactionManager transactionManager;

    @Autowired(required = false)
    private AuditoriaService auditoriaService;

    public List<AbonoMensualDTO> listar() {
        return abonoRepository.listarActivosYPausados().stream().map(this::toDTO).toList();
    }

    @Transactional
    public AbonoMensualDTO crear(AbonoMensualRequestDTO req) {
        AbonoMensual abono = new AbonoMensual();
        aplicarCampos(abono, req, true);
        AbonoMensual saved = abonoRepository.save(abono);
        if (auditoriaService != null) {
            auditoriaService.registrar(
                    "COMPROBANTES", "CREAR", "ABONO_MENSUAL", saved.getId(), saved.getNombre(),
                    "Creó abono recurrente '" + saved.getNombre() + "' para " + saved.getCliente().getDenominacion(),
                    "INFO", Map.of("frecuencia", saved.getFrecuencia(), "diaEmision", saved.getDiaEmision()));
        }
        return toDTO(abonoRepository.buscarConDetalles(saved.getId()).orElse(saved));
    }

    @Transactional
    public AbonoMensualDTO crearDesdeFactura(Long facturaId, String nombreOpcional, Integer diaEmisionOpcional) {
        FacturaVenta fac = facturaVentaRepository.buscarConDetalles(facturaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El comprobante solicitado no existe"));
        if (fac.getCliente() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Solo podés crear abonos recurrentes a partir de comprobantes con un cliente asignado");
        }
        if (fac.getDetalles() == null || fac.getDetalles().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El comprobante no tiene ítems para repetir");
        }

        String nombre = (nombreOpcional != null && !nombreOpcional.isBlank())
                ? nombreOpcional.trim()
                : "Abono mensual · " + fac.getCliente().getDenominacion();
        int dia = diaEmisionOpcional != null ? Math.min(28, Math.max(1, diaEmisionOpcional)) : Math.min(28, LocalDate.now().getDayOfMonth());

        ListaPrecio lp = fac.getDetalles().stream()
                .map(FacturaVentaDetalle::getListaPrecioArticulo)
                .filter(l -> l != null && l.getListaPrecio() != null)
                .map(ListaPrecioArticulo::getListaPrecio)
                .findFirst()
                .orElse(null);

        AbonoMensual abono = AbonoMensual.builder()
                .nombre(nombre.length() > 160 ? nombre.substring(0, 160) : nombre)
                .cliente(fac.getCliente())
                .condicionIva(fac.getCondicionIva())
                .puntoVenta(fac.getPuntoVenta())
                .tipoMoneda(fac.getTipoMoneda())
                .listaPrecio(lp)
                .condicionVenta(fac.getCondicionVenta() != null ? fac.getCondicionVenta() : CondicionVenta.CUENTA_CORRIENTE)
                .frecuencia("MENSUAL")
                .diaEmision(dia)
                .activo(true)
                .proximaFecha(LocalDate.now().plusMonths(1).withDayOfMonth(dia))
                .observaciones(fac.getObservaciones())
                .build();

        Usuario actor = obtenerUsuario();
        abono.setFechaAlta(new Date());
        abono.setFechaModificacion(new Date());
        if (actor != null) {
            abono.setUsuarioCarga(actor);
            abono.setUsuarioModificacion(actor);
        }

        for (FacturaVentaDetalle d : fac.getDetalles()) {
            if (d.getListaPrecioArticulo() == null || d.getListaPrecioArticulo().getFechaBaja() != null) continue;
            abono.addDetalle(AbonoDetalle.builder()
                    .listaPrecioArticulo(d.getListaPrecioArticulo())
                    .descripcion(d.getDescripcion())
                    .cantidad(d.getCantidad())
                    .porcentajeBonificacion(d.getPorcentajeBonificacion())
                    .alicuotaIva(d.getAlicuotaIva() != null ? d.getAlicuotaIva() : new BigDecimal("21.00"))
                    .build());
        }
        if (abono.getDetalles().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El comprobante no tiene ítems vigentes para convertir en abono");
        }

        AbonoMensual saved = abonoRepository.save(abono);
        if (auditoriaService != null) {
            auditoriaService.registrar(
                    "COMPROBANTES", "CREAR", "ABONO_MENSUAL", saved.getId(), saved.getNombre(),
                    "Creó abono recurrente '" + saved.getNombre() + "' a partir del comprobante #" + facturaId,
                    "INFO", Map.of("facturaOrigenId", facturaId));
        }
        return toDTO(abonoRepository.buscarConDetalles(saved.getId()).orElse(saved));
    }

    @Transactional
    public AbonoMensualDTO actualizar(Long id, AbonoMensualRequestDTO req) {
        AbonoMensual abono = abonoRepository.buscarConDetalles(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El abono solicitado no existe"));
        aplicarCampos(abono, req, false);
        AbonoMensual saved = abonoRepository.save(abono);
        return toDTO(abonoRepository.buscarConDetalles(saved.getId()).orElse(saved));
    }

    @Transactional
    public AbonoMensualDTO cambiarActivo(Long id, boolean activo) {
        AbonoMensual abono = abonoRepository.buscarConDetalles(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El abono solicitado no existe"));
        abono.setActivo(activo);
        abono.setFechaModificacion(new Date());
        Usuario actor = obtenerUsuario();
        if (actor != null) abono.setUsuarioModificacion(actor);
        abonoRepository.save(abono);
        return toDTO(abono);
    }

    @Transactional
    public void eliminar(Long id) {
        AbonoMensual abono = abonoRepository.buscarConDetalles(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El abono solicitado no existe"));
        abono.setFechaBaja(new Date());
        abono.setActivo(false);
        Usuario actor = obtenerUsuario();
        if (actor != null) abono.setUsuarioBaja(actor);
        abonoRepository.save(abono);
    }

    public Map<String, Object> generarBorradoresPendientes(List<Long> abonoIdsOpcional) {
        YearMonth ymActual = YearMonth.now();
        String periodoActual = ymActual.toString(); // YYYY-MM
        LocalDate inicioMes = ymActual.atDay(1);
        LocalDate finMes = ymActual.atEndOfMonth();

        List<AbonoMensual> todos = abonoRepository.listarActivosYPausados();
        List<AbonoMensual> candidatos = todos.stream()
                .filter(AbonoMensual::isActivo)
                .filter(a -> abonoIdsOpcional == null || abonoIdsOpcional.isEmpty() || abonoIdsOpcional.contains(a.getId()))
                .filter(a -> esPendienteEnPeriodo(a, ymActual))
                .toList();

        List<FacturaVentaDTO> generados = new ArrayList<>();
        List<String> errores = new ArrayList<>();
        for (AbonoMensual abono : candidatos) {
            try {
                FacturaVentaDTO creada = transactionManager != null
                        ? new TransactionTemplate(transactionManager).execute(st -> generarBorradorDeAbono(abono.getId(), ymActual, periodoActual, inicioMes, finMes))
                        : generarBorradorDeAbono(abono.getId(), ymActual, periodoActual, inicioMes, finMes);
                if (creada != null) {
                    generados.add(creada);
                }
            } catch (Exception ex) {
                log.warn("No se pudo generar borrador para el abono {} ({}): {}", abono.getId(), abono.getNombre(), ex.getMessage());
                errores.add(abono.getNombre() + ": " + (ex.getMessage() != null ? ex.getMessage() : "Error al generar borrador"));
            }
        }

        if (!generados.isEmpty() && auditoriaService != null) {
            auditoriaService.registrar(
                    "COMPROBANTES", "CREAR", "ABONO_MENSUAL", null, periodoActual,
                    "Generó " + generados.size() + " borrador(es) de abonos para el período " + periodoActual,
                    "IMPORTANTE",
                    Map.of("periodo", periodoActual, "cantidad", generados.size()));
        }

        return Map.of(
                "periodo", periodoActual,
                "cantidad", generados.size(),
                "comprobantes", generados,
                "errores", errores
        );
    }

    private FacturaVentaDTO generarBorradorDeAbono(
            Long abonoId, YearMonth ymActual, String periodoActual, LocalDate inicioMes, LocalDate finMes) {
        AbonoMensual abono = abonoRepository.buscarConDetalles(abonoId).orElse(null);
        if (abono == null || !esPendienteEnPeriodo(abono, ymActual)) {
            return null;
        }
        boolean hayProductos = false;
        boolean hayServicios = false;
        List<FacturaVentaDetalleRequestDTO> items = new ArrayList<>();
        for (AbonoDetalle d : abono.getDetalles()) {
            ListaPrecioArticulo lpa = d.getListaPrecioArticulo();
            if (lpa == null || lpa.getFechaBaja() != null || lpa.getArticulo() == null || lpa.getArticulo().getFechaBaja() != null) {
                continue;
            }
            if (lpa.getArticulo().getTipo() == TipoArticulo.SERVICIO) {
                hayServicios = true;
            } else {
                hayProductos = true;
            }
            items.add(FacturaVentaDetalleRequestDTO.builder()
                    .articuloId(lpa.getArticulo().getId())
                    .listaPrecioArticuloId(lpa.getId())
                    .descripcion(d.getDescripcion())
                    .cantidad(d.getCantidad())
                    .porcentajeBonificacion(d.getPorcentajeBonificacion())
                    .alicuotaIva(d.getAlicuotaIva())
                    .build());
        }

        if (items.isEmpty()) return null;

        ConceptoFactura concepto = (hayProductos && hayServicios)
                ? ConceptoFactura.PRODUCTOS_Y_SERVICIOS
                : (hayServicios ? ConceptoFactura.SERVICIOS : ConceptoFactura.PRODUCTOS);

        String obs = (abono.getObservaciones() != null && !abono.getObservaciones().isBlank())
                ? abono.getObservaciones().trim() + " · Período " + periodoActual
                : abono.getNombre() + " · Período " + periodoActual;

        FacturaVentaRequestDTO req = FacturaVentaRequestDTO.builder()
                .clienteId(abono.getCliente().getId())
                .condicionIvaId(abono.getCondicionIva().getId())
                .puntoVentaId(abono.getPuntoVenta().getId())
                .tipoMonedaId(abono.getTipoMoneda().getId())
                .condicionVenta(abono.getCondicionVenta())
                .concepto(concepto)
                .fechaServicioDesde(concepto.requiereFechasServicio() ? inicioMes : null)
                .fechaServicioHasta(concepto.requiereFechasServicio() ? finMes : null)
                .fechaVencimientoPago(concepto.requiereFechasServicio() ? finMes : null)
                .observaciones(obs)
                .detalles(items)
                .build();

        FacturaVentaDTO creada = facturaService.crearFactura(req);

        int saltoMeses = switch (abono.getFrecuencia() != null ? abono.getFrecuencia().toUpperCase() : "MENSUAL") {
            case "BIMESTRAL" -> 2;
            case "TRIMESTRAL" -> 3;
            default -> 1;
        };
        int dia = abono.getDiaEmision() != null ? Math.min(28, Math.max(1, abono.getDiaEmision())) : 1;
        abono.setUltimoPeriodoGenerado(periodoActual);
        abono.setProximaFecha(ymActual.plusMonths(saltoMeses).atDay(dia));
        abono.setFechaModificacion(new Date());
        abonoRepository.save(abono);
        return creada;
    }

    private void aplicarCampos(AbonoMensual abono, AbonoMensualRequestDTO req, boolean esNuevo) {
        Cliente cli = clienteRepository.findById(req.getClienteId())
                .filter(c -> c.getFechaBaja() == null)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "El cliente seleccionado no existe"));
        CondicionIva iva = condicionIvaRepository.findById(req.getCondicionIvaId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "La condición IVA no existe"));
        PuntoVenta pv = puntoVentaRepository.findById(req.getPuntoVentaId())
                .filter(p -> p.getFechaBaja() == null)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "El punto de venta no existe"));
        TipoMoneda mon = tipoMonedaRepository.findById(req.getTipoMonedaId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "La moneda no existe"));
        ListaPrecio lp = req.getListaPrecioId() != null
                ? listaPrecioRepository.findByIdAndFechaBajaIsNull(req.getListaPrecioId()).orElse(null)
                : null;

        int dia = req.getDiaEmision() != null ? Math.min(28, Math.max(1, req.getDiaEmision())) : 1;
        String freq = req.getFrecuencia() != null && !req.getFrecuencia().isBlank()
                ? req.getFrecuencia().trim().toUpperCase() : "MENSUAL";
        if (!List.of("MENSUAL", "BIMESTRAL", "TRIMESTRAL").contains(freq)) {
            freq = "MENSUAL";
        }

        abono.setNombre(req.getNombre().trim());
        abono.setCliente(cli);
        abono.setCondicionIva(iva);
        abono.setPuntoVenta(pv);
        abono.setTipoMoneda(mon);
        abono.setListaPrecio(lp);
        abono.setCondicionVenta(req.getCondicionVenta() != null ? req.getCondicionVenta() : CondicionVenta.CUENTA_CORRIENTE);
        abono.setFrecuencia(freq);
        abono.setDiaEmision(dia);
        abono.setProximaFecha(req.getProximaFecha() != null ? req.getProximaFecha() : LocalDate.now().withDayOfMonth(dia));
        abono.setObservaciones(req.getObservaciones() != null && !req.getObservaciones().isBlank() ? req.getObservaciones().trim() : null);

        Date ahora = new Date();
        Usuario actor = obtenerUsuario();
        if (esNuevo) {
            abono.setActivo(true);
            abono.setFechaAlta(ahora);
            if (actor != null) abono.setUsuarioCarga(actor);
        }
        abono.setFechaModificacion(ahora);
        if (actor != null) abono.setUsuarioModificacion(actor);

        abono.clearDetalles();
        for (FacturaVentaDetalleRequestDTO d : req.getDetalles()) {
            ListaPrecioArticulo lpa = listaPrecioArticuloRepository.findById(d.getListaPrecioArticuloId())
                    .filter(l -> l.getFechaBaja() == null
                            && l.getArticulo() != null && l.getArticulo().getFechaBaja() == null)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "El precio de artículo seleccionado no existe o está inactivo"));
            String desc = (d.getDescripcion() != null && !d.getDescripcion().isBlank())
                    ? d.getDescripcion().trim()
                    : lpa.getArticulo().getDenominacion();
            double bonif = d.getPorcentajeBonificacion() != null ? d.getPorcentajeBonificacion() : 0.0;
            bonif = Math.min(100.0, Math.max(0.0, bonif));
            abono.addDetalle(AbonoDetalle.builder()
                    .listaPrecioArticulo(lpa)
                    .descripcion(desc)
                    .cantidad(d.getCantidad() > 0 ? d.getCantidad() : 1.0)
                    .porcentajeBonificacion(bonif)
                    .alicuotaIva(d.getAlicuotaIva() != null ? d.getAlicuotaIva() : new BigDecimal("21.00"))
                    .build());
        }
    }

    private boolean esPendienteEnPeriodo(AbonoMensual a, YearMonth ymActual) {
        if (!a.isActivo()) return false;
        String periodo = ymActual.toString();
        if (periodo.equals(a.getUltimoPeriodoGenerado())) return false;
        return a.getProximaFecha() == null || !a.getProximaFecha().isAfter(ymActual.atEndOfMonth());
    }

    private AbonoMensualDTO toDTO(AbonoMensual a) {
        YearMonth ymActual = YearMonth.now();
        BigDecimal total = BigDecimal.ZERO;
        List<AbonoMensualDTO.DetalleDTO> dets = new ArrayList<>();
        for (AbonoDetalle d : a.getDetalles()) {
            ListaPrecioArticulo lpa = d.getListaPrecioArticulo();
            Articulo art = lpa != null ? lpa.getArticulo() : null;
            BigDecimal pu = lpa != null && lpa.getPrecioVenta() != null ? lpa.getPrecioVenta() : BigDecimal.ZERO;
            BigDecimal bruto = pu.multiply(BigDecimal.valueOf(d.getCantidad()));
            BigDecimal factorDto = BigDecimal.ONE.subtract(
                    BigDecimal.valueOf(d.getPorcentajeBonificacion()).divide(new BigDecimal("100"), 6, RoundingMode.HALF_UP));
            BigDecimal sub = bruto.multiply(factorDto).setScale(2, RoundingMode.HALF_UP);
            total = total.add(sub);
            dets.add(AbonoMensualDTO.DetalleDTO.builder()
                    .id(d.getId())
                    .articuloId(art != null ? art.getId() : null)
                    .codigoArticulo(art != null ? art.getCodigo() : null)
                    .listaPrecioArticuloId(lpa != null ? lpa.getId() : null)
                    .descripcion(d.getDescripcion())
                    .cantidad(d.getCantidad())
                    .precioUnitario(pu)
                    .porcentajeBonificacion(d.getPorcentajeBonificacion())
                    .alicuotaIva(d.getAlicuotaIva())
                    .subtotalEstimado(sub)
                    .build());
        }

        return AbonoMensualDTO.builder()
                .id(a.getId())
                .nombre(a.getNombre())
                .clienteId(a.getCliente().getId())
                .clienteDenominacion(a.getCliente().getDenominacion())
                .clienteCuitCuil(a.getCliente().getCuitCuil())
                .condicionIvaId(a.getCondicionIva().getId())
                .condicionIva(a.getCondicionIva().getDenominacion())
                .puntoVentaId(a.getPuntoVenta().getId())
                .puntoVentaNumero(a.getPuntoVenta().getNumero())
                .puntoVentaDescripcion(a.getPuntoVenta().getDescripcion())
                .tipoMonedaId(a.getTipoMoneda().getId())
                .tipoMonedaSimbolo(a.getTipoMoneda().getSimbolo())
                .listaPrecioId(a.getListaPrecio() != null ? a.getListaPrecio().getId() : null)
                .listaPrecioDenominacion(a.getListaPrecio() != null ? a.getListaPrecio().getDenominacion() : null)
                .condicionVenta(a.getCondicionVenta())
                .frecuencia(a.getFrecuencia())
                .diaEmision(a.getDiaEmision())
                .activo(a.isActivo())
                .ultimoPeriodoGenerado(a.getUltimoPeriodoGenerado())
                .proximaFecha(a.getProximaFecha())
                .pendientePeriodoActual(esPendienteEnPeriodo(a, ymActual))
                .importeEstimado(total.setScale(2, RoundingMode.HALF_UP))
                .observaciones(a.getObservaciones())
                .detalles(dets)
                .build();
    }

    private Usuario obtenerUsuario() {
        return auditorAware != null ? auditorAware.getCurrentAuditor().orElse(null) : null;
    }
}
