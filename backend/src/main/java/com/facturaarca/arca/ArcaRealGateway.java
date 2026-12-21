package com.facturaarca.arca;

import com.facturaarca.entities.Cliente;
import com.facturaarca.entities.ConfiguracionEmisor;
import com.facturaarca.entities.FacturaVenta;
import com.facturaarca.entities.FacturaVentaDetalle;
import com.facturaarca.enums.ConceptoFactura;
import com.facturaarca.enums.TipoComprobante;
import com.facturaarca.services.ConfiguracionService;
import com.facturaarca.wsfe.Err;
import com.facturaarca.wsfe.FECAEDetResponse;
import com.facturaarca.wsfe.FECAEResponse;
import com.facturaarca.wsfe.Obs;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Profile;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import java.io.File;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

@Service
@Profile("arca-real")
public class ArcaRealGateway implements ArcaGateway {

    private static final Logger log = LoggerFactory.getLogger(ArcaRealGateway.class);
    private static final DateTimeFormatter FORMATO_FECHA_ARCA = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final ConcurrentHashMap<String, Object> locksPorSerie = new ConcurrentHashMap<>();

    @Autowired(required = false)
    private ConfiguracionService configuracionService;

    @Value("${arca.cuit}")
    private Long arcaCuit;

    @Value("${arca.key.path:${afip.key.path:}}")
    private String keyPathConfig;

    @Value("${arca.cert.path:${afip.cert.path:}}")
    private String certPathConfig;

    @Override
    public String getModoOperacion() {
        return "HOMOLOGACION";
    }

    @EventListener(ApplicationReadyEvent.class)
    public void precargarTokenWsaa() {
        CompletableFuture.runAsync(() -> {
            String rutaKey = resolverRuta(keyPathConfig, "backend/afip_private.key", "afip_private.key");
            String rutaCert = resolverRuta(certPathConfig, "backend/afip_certificado.crt", "afip_certificado.crt");
            if (new File(rutaKey).exists() && new File(rutaCert).exists()) {
                try {
                    ArcaWsaaClient.obtenerTokenYSign(rutaKey, rutaCert, "wsfe");
                    log.info("ARCA [HOMOLOGACION]: Token WSAA precargado para 'wsfe'.");
                } catch (Exception e) {
                    log.warn("ARCA [HOMOLOGACION]: Aviso al precargar WSAA: {}", e.getMessage());
                }
            }
        });
    }

    @Override
    public ResultadoAutorizacionArca solicitarAutorizacion(FacturaVenta factura) {
        String rutaKey = resolverRuta(keyPathConfig, "backend/afip_private.key", "afip_private.key");
        String rutaCert = resolverRuta(certPathConfig, "backend/afip_certificado.crt", "afip_certificado.crt");

        if (!new File(rutaKey).exists() || !new File(rutaCert).exists()) {
            String msg = "No se encontraron las credenciales de ARCA (clave privada / certificado) en el servidor.";
            return ResultadoAutorizacionArca.builder().autorizado(false).motivoRechazo(msg).mensaje(msg).build();
        }

        int ptoVta = (factura.getPuntoVenta() != null && factura.getPuntoVenta().getNumero() > 0)
                ? factura.getPuntoVenta().getNumero() : 1;
        TipoComprobante tipoComp = factura.getTipoComprobante() != null
                ? factura.getTipoComprobante() : TipoComprobante.FACTURA_C;
        int cbteTipo = tipoComp.getCodigoAfip();
        ConceptoFactura concepto = factura.getConcepto() != null ? factura.getConcepto() : ConceptoFactura.PRODUCTOS;

        int docTipo = 99;
        long docNro = 0L;
        int condicionIvaReceptor = (factura.getCondicionIva() != null && factura.getCondicionIva().getCodigoAfip() > 0)
                ? factura.getCondicionIva().getCodigoAfip()
                : 5;

        Cliente cliente = factura.getCliente();
        if (cliente != null && cliente.getCuitCuil() != null && !cliente.getCuitCuil().isBlank()) {
            String docLimpio = cliente.getCuitCuil().replaceAll("\\D", "");
            if (!docLimpio.isEmpty() && docLimpio.length() <= 18) {
                docNro = Long.parseLong(docLimpio);
                docTipo = docLimpio.length() == 11 ? 80 : 96;
            }
        }

        BigDecimal totalBd = factura.getImporteTotal() != null
                ? factura.getImporteTotal().setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        BigDecimal netoBd = totalBd;
        BigDecimal ivaBd = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        List<ArcaWsfeClient.AlicuotaIvaParam> alicuotas = new ArrayList<>();

        if (tipoComp.calculaIvaInterno() && factura.getDetalles() != null && !factura.getDetalles().isEmpty()) {
            Map<Integer, BigDecimal[]> agrupado = new LinkedHashMap<>();
            BigDecimal sumNeto = BigDecimal.ZERO;
            BigDecimal sumIva = BigDecimal.ZERO;
            for (FacturaVentaDetalle d : factura.getDetalles()) {
                BigDecimal n = d.getImporteNeto() != null ? d.getImporteNeto() : BigDecimal.ZERO;
                BigDecimal i = d.getImporteIva() != null ? d.getImporteIva() : BigDecimal.ZERO;
                int afipId = mapearCodigoAlicuotaAfip(d.getAlicuotaIva());
                agrupado.compute(afipId, (k, v) -> v == null
                        ? new BigDecimal[]{n, i}
                        : new BigDecimal[]{v[0].add(n), v[1].add(i)});
                sumNeto = sumNeto.add(n);
                sumIva = sumIva.add(i);
            }
            netoBd = sumNeto.setScale(2, RoundingMode.HALF_UP);
            ivaBd = sumIva.setScale(2, RoundingMode.HALF_UP);
            for (Map.Entry<Integer, BigDecimal[]> e : agrupado.entrySet()) {
                alicuotas.add(new ArcaWsfeClient.AlicuotaIvaParam(
                        e.getKey(),
                        e.getValue()[0].setScale(2, RoundingMode.HALF_UP).doubleValue(),
                        e.getValue()[1].setScale(2, RoundingMode.HALF_UP).doubleValue()));
            }
        }

        ArcaWsfeClient.ComprobanteAsociadoParam asociado = null;
        if (factura.getComprobanteAsociado() != null && factura.getComprobanteAsociado().getNumero() != null) {
            FacturaVenta orig = factura.getComprobanteAsociado();
            int origTipo = orig.getTipoComprobante() != null ? orig.getTipoComprobante().getCodigoAfip() : 11;
            int origPv = orig.getPuntoVenta() != null ? orig.getPuntoVenta().getNumero() : ptoVta;
            asociado = new ArcaWsfeClient.ComprobanteAsociadoParam(origTipo, origPv, orig.getNumero());
        }

        Object lock = locksPorSerie.computeIfAbsent(ptoVta + ":" + cbteTipo, k -> new Object());
        synchronized (lock) {
            return ejecutarConReintento(rutaKey, rutaCert, ptoVta, cbteTipo, concepto,
                    factura.getFechaServicioDesde(), factura.getFechaServicioHasta(), factura.getFechaVencimientoPago(),
                    docTipo, docNro, condicionIvaReceptor,
                    totalBd.doubleValue(), netoBd.doubleValue(), ivaBd.doubleValue(), alicuotas, asociado);
        }
    }

    private ResultadoAutorizacionArca ejecutarConReintento(
            String rutaKey, String rutaCert, int ptoVta, int cbteTipo,
            ConceptoFactura concepto, LocalDate fchServDesde, LocalDate fchServHasta, LocalDate fchVtoPago,
            int docTipo, long docNro, int condicionIvaReceptor,
            double total, double neto, double iva,
            List<ArcaWsfeClient.AlicuotaIvaParam> alicuotas,
            ArcaWsfeClient.ComprobanteAsociadoParam asociado) {
        long cuitEmisor = resolverCuitEmisor();
        for (int intento = 0; intento < 2; intento++) {
            try {
                String[] auth = ArcaWsaaClient.obtenerTokenYSign(rutaKey, rutaCert, "wsfe");
                int ultimoNro = ArcaWsfeClient.obtenerUltimoComprobante(auth[0], auth[1], cuitEmisor, ptoVta, cbteTipo);
                long nuevoNro = ultimoNro + 1;

                FECAEResponse resp = ArcaWsfeClient.solicitarCae(
                        auth[0], auth[1], cuitEmisor, ptoVta, cbteTipo, nuevoNro,
                        concepto.getCodigoAfip(), fchServDesde, fchServHasta, fchVtoPago,
                        docTipo, docNro, condicionIvaReceptor, total, neto, iva, alicuotas, asociado);

                if (resp != null && resp.getFeCabResp() != null && "A".equals(resp.getFeCabResp().getResultado())
                        && resp.getFeDetResp() != null && !resp.getFeDetResp().getFECAEDetResponse().isEmpty()) {
                    FECAEDetResponse detResp = resp.getFeDetResp().getFECAEDetResponse().get(0);
                    String cae = detResp.getCAE();
                    Date vtoDate = parsearFechaAfip(detResp.getCAEFchVto());
                    return ResultadoAutorizacionArca.builder()
                            .autorizado(true)
                            .numeroComprobante(nuevoNro)
                            .fechaEmision(new Date())
                            .cae(cae)
                            .caeVencimiento(vtoDate)
                            .mensaje("Autorizada por ARCA. CAE: " + cae)
                            .build();
                }

                if (intento == 0 && esErrorTokenInvalido(resp)) {
                    ArcaWsaaClient.invalidarCache();
                    continue;
                }

                String motivoRechazo = extraerMotivoRechazo(resp);
                return ResultadoAutorizacionArca.builder()
                        .autorizado(false).motivoRechazo(motivoRechazo).mensaje(motivoRechazo).build();
            } catch (IllegalStateException ex) {
                if (intento == 0 && contieneCodigoErrorToken(ex.getMessage())) {
                    ArcaWsaaClient.invalidarCache();
                    continue;
                }
                return ResultadoAutorizacionArca.builder()
                        .autorizado(false).motivoRechazo(ex.getMessage()).mensaje(ex.getMessage()).build();
            } catch (Exception ex) {
                String msg = esErrorDeRed(ex)
                        ? "El servicio de ARCA/AFIP se encuentra temporalmente inaccesible."
                        : "No se pudo completar la comunicación con ARCA. Intentá nuevamente.";
                log.error("Error comunicación ARCA", ex);
                return ResultadoAutorizacionArca.builder().autorizado(false).motivoRechazo(msg).mensaje(msg).build();
            }
        }
        String fallback = "No se pudo completar la autenticación con ARCA.";
        return ResultadoAutorizacionArca.builder().autorizado(false).motivoRechazo(fallback).mensaje(fallback).build();
    }

    private long resolverCuitEmisor() {
        if (configuracionService != null) {
            ConfiguracionEmisor cfg = configuracionService.obtenerEntidad();
            if (cfg != null && cfg.getCuit() != null) {
                String digits = cfg.getCuit().replaceAll("\\D", "");
                if (digits.length() == 11) {
                    try {
                        return Long.parseLong(digits);
                    } catch (NumberFormatException ignored) {
                        // fallback a arcaCuit
                    }
                }
            }
        }
        return arcaCuit != null ? arcaCuit : 0L;
    }

    private static int mapearCodigoAlicuotaAfip(BigDecimal alicuota) {
        if (alicuota == null) return 5;
        double val = alicuota.doubleValue();
        if (val == 0.0) return 3;
        if (Math.abs(val - 2.5) < 0.01) return 9;
        if (Math.abs(val - 5.0) < 0.01) return 8;
        if (Math.abs(val - 10.5) < 0.01) return 4;
        if (Math.abs(val - 27.0) < 0.01) return 6;
        return 5; // 21%
    }

    private static boolean esErrorTokenInvalido(FECAEResponse resp) {
        if (resp == null || resp.getErrors() == null) return false;
        return resp.getErrors().getErr().stream().anyMatch(err -> err.getCode() == 600 || err.getCode() == 601 || err.getCode() == 602);
    }

    private static boolean contieneCodigoErrorToken(String mensaje) {
        return mensaje != null && (mensaje.contains("[600]") || mensaje.contains("[601]") || mensaje.contains("[602]"));
    }

    private static boolean esErrorDeRed(Throwable ex) {
        Throwable actual = ex;
        while (actual != null) {
            if (actual instanceof UnknownHostException || actual instanceof ConnectException || actual instanceof SocketTimeoutException) {
                return true;
            }
            actual = actual.getCause();
        }
        return false;
    }

    private Date parsearFechaAfip(String fechaStr) {
        if (fechaStr == null || fechaStr.isBlank()) return null;
        try {
            return Date.from(LocalDate.parse(fechaStr.trim(), FORMATO_FECHA_ARCA).atStartOfDay(ZoneId.systemDefault()).toInstant());
        } catch (Exception e) {
            return null;
        }
    }

    private String extraerMotivoRechazo(FECAEResponse resp) {
        if (resp == null) return "ARCA no devolvió respuesta para la solicitud.";
        StringBuilder sb = new StringBuilder();
        if (resp.getErrors() != null) {
            for (Err err : resp.getErrors().getErr()) {
                sb.append("[").append(err.getCode()).append("] ").append(err.getMsg()).append(" ");
            }
        }
        if (resp.getFeDetResp() != null && !resp.getFeDetResp().getFECAEDetResponse().isEmpty()) {
            FECAEDetResponse det = resp.getFeDetResp().getFECAEDetResponse().get(0);
            if (det.getObservaciones() != null) {
                for (Obs obs : det.getObservaciones().getObs()) {
                    sb.append("Obs [").append(obs.getCode()).append("] ").append(obs.getMsg()).append(" ");
                }
            }
        }
        return sb.length() > 0 ? sb.toString().trim() : "Rechazo sin detalle especificado por ARCA.";
    }

    private String resolverRuta(String configurada, String opcion1, String opcion2) {
        if (configurada != null && !configurada.isBlank() && new File(configurada).exists()) return configurada;
        if (new File(opcion1).exists()) return opcion1;
        if (new File(opcion2).exists()) return opcion2;
        return opcion1;
    }
}
