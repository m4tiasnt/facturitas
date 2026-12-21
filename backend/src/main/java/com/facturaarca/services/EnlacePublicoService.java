package com.facturaarca.services;

import com.facturaarca.dto.ComprobantePublicoDTO;
import com.facturaarca.dto.EnlacePublicoDTO;
import com.facturaarca.dto.PresupuestoPublicoDTO;
import com.facturaarca.dto.ResponderPresupuestoPublicoRequestDTO;
import com.facturaarca.entities.ConfiguracionEmisor;
import com.facturaarca.entities.FacturaVenta;
import com.facturaarca.entities.FacturaVentaDetalle;
import com.facturaarca.entities.Presupuesto;
import com.facturaarca.enums.CondicionVenta;
import com.facturaarca.enums.EstadoCobro;
import com.facturaarca.enums.EstadoFactura;
import com.facturaarca.enums.EstadoPresupuesto;
import com.facturaarca.enums.TipoComprobante;
import com.facturaarca.repository.FacturaVentaRepository;
import com.facturaarca.repository.PresupuestoRepository;
import com.facturaarca.util.FormatoComprobante;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.util.Base64;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Gestiona enlaces públicos compartibles (capability URLs con 192 bits de entropía)
 * para Presupuestos y Comprobantes fiscales autorizados.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EnlacePublicoService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final Base64.Encoder URL_ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Pattern TOKEN_PATTERN = Pattern.compile("^[A-Za-z0-9_-]{20,64}$");

    private final PresupuestoRepository presupuestoRepository;
    private final FacturaVentaRepository facturaVentaRepository;
    private final ConfiguracionService configuracionService;
    private final FacturaPdfService facturaPdfService;

    @Autowired(required = false)
    private AuditoriaService auditoriaService;

    // ------------------------------------------------------------------
    // Gestión autenticada de enlaces (generar / regenerar / revocar)
    // ------------------------------------------------------------------

    @Transactional
    public EnlacePublicoDTO obtenerOGenerarEnlacePresupuesto(Long presupuestoId, boolean regenerar) {
        Presupuesto p = presupuestoRepository.buscarConDetalles(presupuestoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El presupuesto solicitado no existe"));

        boolean generado = false;
        if (regenerar || p.getTokenPublico() == null || p.getTokenPublico().isBlank()) {
            p.setTokenPublico(generarTokenUnicoPresupuesto());
            p.setFechaModificacion(new Date());
            presupuestoRepository.save(p);
            generado = true;
        }

        if (generado && auditoriaService != null) {
            String ref = formatearNumeroPresupuesto(p.getNumero());
            auditoriaService.registrar(
                    "PRESUPUESTOS",
                    regenerar ? "REGENERAR_ENLACE" : "COMPARTIR_ENLACE",
                    "PRESUPUESTO",
                    p.getId(),
                    ref,
                    (regenerar ? "Regeneró" : "Generó") + " enlace público para presupuesto " + ref,
                    "INFO",
                    Map.of("numero", ref)
            );
        }

        return EnlacePublicoDTO.builder()
                .tokenPublico(p.getTokenPublico())
                .rutaPublica("/p/" + p.getTokenPublico())
                .build();
    }

    @Transactional
    public void revocarEnlacePresupuesto(Long presupuestoId) {
        Presupuesto p = presupuestoRepository.buscarConDetalles(presupuestoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El presupuesto solicitado no existe"));

        if (p.getTokenPublico() != null) {
            p.setTokenPublico(null);
            p.setFechaModificacion(new Date());
            presupuestoRepository.save(p);

            if (auditoriaService != null) {
                String ref = formatearNumeroPresupuesto(p.getNumero());
                auditoriaService.registrar(
                        "PRESUPUESTOS",
                        "REVOCAR_ENLACE",
                        "PRESUPUESTO",
                        p.getId(),
                        ref,
                        "Revocó el enlace público del presupuesto " + ref,
                        "IMPORTANTE",
                        Map.of("numero", ref)
                );
            }
        }
    }

    @Transactional
    public EnlacePublicoDTO obtenerOGenerarEnlaceComprobante(Long facturaId, boolean regenerar) {
        FacturaVenta f = facturaVentaRepository.buscarConDetalles(facturaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El comprobante solicitado no existe"));

        if (f.getEstado() != EstadoFactura.AUTORIZADA) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Solo podés compartir un enlace público para comprobantes autorizados ante ARCA"
            );
        }

        boolean generado = false;
        if (regenerar || f.getTokenPublico() == null || f.getTokenPublico().isBlank()) {
            f.setTokenPublico(generarTokenUnicoFactura());
            f.setFechaModificacion(new Date());
            facturaVentaRepository.save(f);
            generado = true;
        }

        if (generado && auditoriaService != null) {
            String ref = formatearNumeroFactura(f);
            auditoriaService.registrar(
                    "COMPROBANTES",
                    regenerar ? "REGENERAR_ENLACE" : "COMPARTIR_ENLACE",
                    "FACTURA_VENTA",
                    f.getId(),
                    ref,
                    (regenerar ? "Regeneró" : "Generó") + " enlace público para " + ref,
                    "INFO",
                    Map.of("numero", ref)
            );
        }

        return EnlacePublicoDTO.builder()
                .tokenPublico(f.getTokenPublico())
                .rutaPublica("/c/" + f.getTokenPublico())
                .build();
    }

    @Transactional
    public void revocarEnlaceComprobante(Long facturaId) {
        FacturaVenta f = facturaVentaRepository.buscarConDetalles(facturaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El comprobante solicitado no existe"));

        if (f.getTokenPublico() != null) {
            f.setTokenPublico(null);
            f.setFechaModificacion(new Date());
            facturaVentaRepository.save(f);

            if (auditoriaService != null) {
                String ref = formatearNumeroFactura(f);
                auditoriaService.registrar(
                        "COMPROBANTES",
                        "REVOCAR_ENLACE",
                        "FACTURA_VENTA",
                        f.getId(),
                        ref,
                        "Revocó el enlace público de " + ref,
                        "IMPORTANTE",
                        Map.of("numero", ref)
                );
            }
        }
    }

    // ------------------------------------------------------------------
    // Consulta y acciones públicas (sin autenticación JWT)
    // ------------------------------------------------------------------

    public PresupuestoPublicoDTO obtenerPresupuestoPublico(String token) {
        Presupuesto p = buscarPresupuestoPorToken(token);
        return toPresupuestoPublicoDTO(p);
    }

    public FacturaPdfService.PdfComprobante descargarPdfPresupuestoPublico(String token) throws IOException {
        Presupuesto p = buscarPresupuestoPorToken(token);
        return facturaPdfService.generarPresupuestoPdf(p.getId());
    }

    @Transactional
    public PresupuestoPublicoDTO responderPresupuestoPublico(String token, ResponderPresupuestoPublicoRequestDTO req) {
        Presupuesto p = buscarPresupuestoPorToken(token);

        if (p.getEstado() != EstadoPresupuesto.ENVIADO) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    p.getEstado() == EstadoPresupuesto.BORRADOR
                            ? "Este presupuesto aún está en borrador y todavía no fue enviado para respuesta."
                            : "Este presupuesto ya fue " + etiquetaEstadoPresupuesto(p.getEstado()) + " y no admite una nueva respuesta."
            );
        }

        if (estaVencido(p)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Este presupuesto superó su fecha de validez y ya no puede responderse en línea."
            );
        }

        String accion = req.getAccion() != null ? req.getAccion().trim().toUpperCase() : "";
        EstadoPresupuesto nuevoEstado;
        if ("ACEPTAR".equals(accion) || "APROBAR".equals(accion)) {
            nuevoEstado = EstadoPresupuesto.ACEPTADO;
        } else if ("RECHAZAR".equals(accion)) {
            nuevoEstado = EstadoPresupuesto.RECHAZADO;
        } else {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La acción debe ser ACEPTAR o RECHAZAR");
        }

        EstadoPresupuesto estadoAnterior = p.getEstado();
        String comentarioLimpio = (req.getComentario() != null && !req.getComentario().isBlank())
                ? req.getComentario().trim()
                : null;

        Date ahora = new Date();
        p.setEstado(nuevoEstado);
        p.setFechaRespuestaCliente(ahora);
        p.setComentarioCliente(comentarioLimpio);
        p.setFechaModificacion(ahora);
        Presupuesto guardado = presupuestoRepository.save(p);

        if (auditoriaService != null) {
            String ref = formatearNumeroPresupuesto(guardado.getNumero());
            String clienteNombre = guardado.getCliente() != null
                    ? guardado.getCliente().getDenominacion()
                    : "Consumidor Final";
            Map<String, Object> detalle = new LinkedHashMap<>();
            detalle.put("numero", ref);
            detalle.put("cliente", clienteNombre);
            detalle.put("estadoAnterior", estadoAnterior.name());
            detalle.put("estadoNuevo", nuevoEstado.name());
            if (comentarioLimpio != null) {
                detalle.put("comentario", comentarioLimpio);
            }
            auditoriaService.registrarExterno(
                    "Cliente (enlace público)",
                    "EXTERNO",
                    "PRESUPUESTOS",
                    nuevoEstado == EstadoPresupuesto.ACEPTADO ? "ACEPTAR_PUBLICO" : "RECHAZAR_PUBLICO",
                    "PRESUPUESTO",
                    guardado.getId(),
                    ref,
                    clienteNombre + (nuevoEstado == EstadoPresupuesto.ACEPTADO ? " aprobó " : " rechazó ")
                            + "el presupuesto " + ref + " desde el enlace público",
                    "IMPORTANTE",
                    detalle
            );
        }

        return toPresupuestoPublicoDTO(guardado);
    }

    public ComprobantePublicoDTO obtenerComprobantePublico(String token) {
        FacturaVenta f = buscarComprobanteAutorizadoPorToken(token);
        return toComprobantePublicoDTO(f);
    }

    public FacturaPdfService.PdfComprobante descargarPdfComprobantePublico(String token) throws IOException {
        FacturaVenta f = buscarComprobanteAutorizadoPorToken(token);
        return facturaPdfService.generarFacturaPdf(f.getId());
    }

    // ------------------------------------------------------------------
    // Helpers privados
    // ------------------------------------------------------------------

    private Presupuesto buscarPresupuestoPorToken(String token) {
        validarFormatoToken(token);
        return presupuestoRepository.buscarConDetallesPorTokenPublico(token)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Este enlace no está disponible o fue revocado por el emisor."
                ));
    }

    private FacturaVenta buscarComprobanteAutorizadoPorToken(String token) {
        validarFormatoToken(token);
        FacturaVenta f = facturaVentaRepository.buscarConDetallesPorTokenPublico(token)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Este enlace no está disponible o fue revocado por el emisor."
                ));
        if (f.getEstado() != EstadoFactura.AUTORIZADA) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Este enlace no está disponible o fue revocado por el emisor."
            );
        }
        return f;
    }

    private void validarFormatoToken(String token) {
        if (token == null || !TOKEN_PATTERN.matcher(token).matches()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Este enlace no está disponible o fue revocado por el emisor."
            );
        }
    }

    private String generarTokenUnicoPresupuesto() {
        for (int i = 0; i < 8; i++) {
            String candidate = generarTokenAleatorio();
            if (!presupuestoRepository.existsByTokenPublico(candidate)) {
                return candidate;
            }
        }
        return generarTokenAleatorio();
    }

    private String generarTokenUnicoFactura() {
        for (int i = 0; i < 8; i++) {
            String candidate = generarTokenAleatorio();
            if (!facturaVentaRepository.existsByTokenPublico(candidate)) {
                return candidate;
            }
        }
        return generarTokenAleatorio();
    }

    private static String generarTokenAleatorio() {
        byte[] bytes = new byte[24];
        SECURE_RANDOM.nextBytes(bytes);
        return URL_ENCODER.encodeToString(bytes);
    }

    private boolean estaVencido(Presupuesto p) {
        return p.getFechaValidez() != null && p.getFechaValidez().isBefore(LocalDate.now());
    }

    private PresupuestoPublicoDTO toPresupuestoPublicoDTO(Presupuesto p) {
        ConfiguracionEmisor emisor = configuracionService.obtenerEntidad();
        boolean vencido = estaVencido(p);
        boolean puedeResponder = p.getEstado() == EstadoPresupuesto.ENVIADO && !vencido;

        String facturaToken = null;
        if (p.getFacturaGenerada() != null
                && p.getFacturaGenerada().getEstado() == EstadoFactura.AUTORIZADA
                && p.getFacturaGenerada().getTokenPublico() != null) {
            facturaToken = p.getFacturaGenerada().getTokenPublico();
        }

        List<PresupuestoPublicoDTO.ItemPublicoDTO> items = p.getDetalles() == null
                ? List.of()
                : p.getDetalles().stream()
                        .map(d -> PresupuestoPublicoDTO.ItemPublicoDTO.builder()
                                .descripcion(d.getDescripcion())
                                .cantidad(d.getCantidad())
                                .precioUnitario(d.getPrecioUnitario())
                                .porcentajeBonificacion(d.getPorcentajeBonificacion())
                                .importeSubtotal(d.getImporteSubtotal())
                                .build())
                        .toList();

        return PresupuestoPublicoDTO.builder()
                .numeroFormateado(formatearNumeroPresupuesto(p.getNumero()))
                .fechaEmision(p.getFechaEmision())
                .fechaValidez(p.getFechaValidez())
                .vencido(vencido)
                .estado(p.getEstado())
                .puedeResponder(puedeResponder)
                .fechaRespuestaCliente(p.getFechaRespuestaCliente())
                .comentarioCliente(p.getComentarioCliente())
                .condicionVenta(p.getCondicionVenta() != null ? p.getCondicionVenta() : CondicionVenta.CONTADO)
                .tipoMonedaSimbolo(p.getTipoMoneda() != null ? p.getTipoMoneda().getSimbolo() : "$")
                .importeTotal(p.getImporteTotal())
                .observaciones(p.getObservaciones())
                .facturaGeneradaTokenPublico(facturaToken)
                .emisor(PresupuestoPublicoDTO.EmisorPublicoDTO.builder()
                        .nombreFantasia(emisor.getNombreFantasia())
                        .razonSocial(emisor.getRazonSocial())
                        .cuit(emisor.getCuit())
                        .condicionIva(formatearCondicionIvaEmisor(emisor.getCondicionIva()))
                        .domicilioFiscal(emisor.getDomicilioFiscal())
                        .aliasCbu(emisor.getAliasCbu())
                        .titularCuenta(emisor.getTitularCuenta())
                        .build())
                .cliente(PresupuestoPublicoDTO.ClientePublicoDTO.builder()
                        .denominacion(p.getCliente() != null ? p.getCliente().getDenominacion() : "Consumidor Final")
                        .cuitCuil(p.getCliente() != null ? p.getCliente().getCuitCuil() : null)
                        .condicionIva(p.getCondicionIva() != null ? p.getCondicionIva().getDenominacion() : null)
                        .build())
                .detalles(items)
                .build();
    }

    private ComprobantePublicoDTO toComprobantePublicoDTO(FacturaVenta f) {
        ConfiguracionEmisor emisor = configuracionService.obtenerEntidad();
        TipoComprobante tipo = f.getTipoComprobante() != null ? f.getTipoComprobante() : TipoComprobante.FACTURA_C;
        boolean discriminaIva = tipo.discriminaIva();

        BigDecimal neto = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal iva = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        if (f.getDetalles() != null) {
            for (FacturaVentaDetalle d : f.getDetalles()) {
                if (d.getImporteNeto() != null) neto = neto.add(d.getImporteNeto());
                if (d.getImporteIva() != null) iva = iva.add(d.getImporteIva());
            }
        }

        List<ComprobantePublicoDTO.ItemPublicoDTO> items = f.getDetalles() == null
                ? List.of()
                : f.getDetalles().stream()
                        .map(d -> ComprobantePublicoDTO.ItemPublicoDTO.builder()
                                .descripcion(d.getDescripcion())
                                .cantidad(d.getCantidad())
                                .precioUnitario(d.getPrecioUnitario())
                                .porcentajeBonificacion(d.getPorcentajeBonificacion())
                                .alicuotaIva(d.getAlicuotaIva())
                                .importeNeto(d.getImporteNeto())
                                .importeIva(d.getImporteIva())
                                .importeSubtotal(d.getImporteSubtotal())
                                .build())
                        .toList();

        String asociadoNum = f.getComprobanteAsociado() != null
                ? formatearNumeroFactura(f.getComprobanteAsociado())
                : null;

        return ComprobantePublicoDTO.builder()
                .tipoComprobante(tipo)
                .tipoComprobanteCodigoCorto(tipo.getCodigoCorto())
                .tipoComprobanteLetra(tipo.getLetra())
                .numeroComprobante(formatearNumeroFactura(f))
                .fechaEmision(f.getFechaEmision())
                .fechaVencimientoPago(f.getFechaVencimientoPago())
                .condicionVenta(f.getCondicionVenta() != null ? f.getCondicionVenta() : CondicionVenta.CONTADO)
                .estadoCobro(f.getEstadoCobro() != null ? f.getEstadoCobro() : EstadoCobro.NO_APLICA)
                .cae(f.getCae())
                .caeFechaVencimiento(f.getCaeFechaVencimiento())
                .modoArca(configuracionService.getModoArca())
                .comprobanteAsociadoNumero(asociadoNum)
                .tipoMonedaSimbolo(f.getTipoMoneda() != null ? f.getTipoMoneda().getSimbolo() : "$")
                .discriminaIva(discriminaIva)
                .importeNeto(neto.setScale(2, RoundingMode.HALF_UP))
                .importeIva(iva.setScale(2, RoundingMode.HALF_UP))
                .importeTotal(f.getImporteTotal())
                .importeCobrado(f.getImporteCobrado() != null ? f.getImporteCobrado() : BigDecimal.ZERO)
                .importeSaldo(f.getImporteSaldo() != null ? f.getImporteSaldo() : BigDecimal.ZERO)
                .observaciones(f.getObservaciones())
                .emisor(ComprobantePublicoDTO.EmisorFiscalPublicoDTO.builder()
                        .nombreFantasia(emisor.getNombreFantasia())
                        .razonSocial(emisor.getRazonSocial())
                        .cuit(emisor.getCuit())
                        .condicionIva(formatearCondicionIvaEmisor(emisor.getCondicionIva()))
                        .ingresosBrutos(emisor.getIngresosBrutos())
                        .inicioActividades(emisor.getInicioActividades())
                        .domicilioFiscal(emisor.getDomicilioFiscal())
                        .puntoVentaNumero(f.getPuntoVenta() != null ? f.getPuntoVenta().getNumero() : null)
                        .puntoVentaDescripcion(f.getPuntoVenta() != null ? f.getPuntoVenta().getDescripcion() : null)
                        .aliasCbu(emisor.getAliasCbu())
                        .titularCuenta(emisor.getTitularCuenta())
                        .build())
                .cliente(ComprobantePublicoDTO.ClientePublicoDTO.builder()
                        .denominacion(f.getCliente() != null ? f.getCliente().getDenominacion() : "Consumidor Final")
                        .cuitCuil(f.getCliente() != null ? f.getCliente().getCuitCuil() : null)
                        .condicionIva(f.getCondicionIva() != null ? f.getCondicionIva().getDenominacion() : null)
                        .build())
                .detalles(items)
                .build();
    }

    private static String formatearNumeroPresupuesto(Long numero) {
        return String.format("P-%05d", numero != null ? numero : 0L);
    }

    private static String formatearNumeroFactura(FacturaVenta f) {
        int pv = f.getPuntoVenta() != null ? f.getPuntoVenta().getNumero() : 1;
        String num = FormatoComprobante.formatearNumeroComprobante(pv, f.getNumero());
        return num != null ? num : "Borrador #" + f.getId();
    }

    private static String formatearCondicionIvaEmisor(String raw) {
        if (raw == null) return "Responsable Monotributo";
        return switch (raw.toUpperCase()) {
            case "RESPONSABLE_INSCRIPTO" -> "IVA Responsable Inscripto";
            case "EXENTO" -> "IVA Sujeto Exento";
            case "MONOTRIBUTO" -> "Responsable Monotributo";
            default -> raw;
        };
    }

    private static String etiquetaEstadoPresupuesto(EstadoPresupuesto estado) {
        return switch (estado) {
            case ACEPTADO -> "aceptado";
            case RECHAZADO -> "rechazado";
            case FACTURADO -> "facturado";
            case VENCIDO -> "vencido";
            default -> estado.name().toLowerCase();
        };
    }
}
