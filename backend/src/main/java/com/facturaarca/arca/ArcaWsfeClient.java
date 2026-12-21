package com.facturaarca.arca;

import com.facturaarca.wsfe.*;
import jakarta.xml.ws.BindingProvider;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Cliente SOAP para WSFEv1 de ARCA / AFIP (Factura A/B/C, NC/ND con CbtesAsoc, Conceptos 1/2/3 e IVA múltiple).
 */
public class ArcaWsfeClient {

    private static final String URL_WSFE_HOMO = "https://wswhomo.afip.gov.ar/wsfev1/service.asmx";
    private static final DateTimeFormatter FMT_AFIP = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static volatile Service cachedService;

    public record AlicuotaIvaParam(int afipId, double baseImponible, double importe) {}
    public record ComprobanteAsociadoParam(int tipo, int puntoVenta, long numero) {}

    private static Service obtenerServicio() {
        Service service = cachedService;
        if (service == null) {
            synchronized (ArcaWsfeClient.class) {
                service = cachedService;
                if (service == null) {
                    service = new Service();
                    cachedService = service;
                }
            }
        }
        return service;
    }

    private static ServiceSoap obtenerPuertoSoap() {
        ServiceSoap serviceSoap = obtenerServicio().getServiceSoap();
        BindingProvider bp = (BindingProvider) serviceSoap;
        bp.getRequestContext().put(BindingProvider.ENDPOINT_ADDRESS_PROPERTY, URL_WSFE_HOMO);
        bp.getRequestContext().put("com.sun.xml.ws.connect.timeout", 15000);
        bp.getRequestContext().put("com.sun.xml.ws.request.timeout", 30000);
        return serviceSoap;
    }

    public static int obtenerUltimoComprobante(String token, String sign, long cuit, int puntoVenta, int cbteTipo) throws Exception {
        ServiceSoap serviceSoap = obtenerPuertoSoap();

        FEAuthRequest auth = new FEAuthRequest();
        auth.setToken(token);
        auth.setSign(sign);
        auth.setCuit(cuit);

        FERecuperaLastCbteResponse resp = serviceSoap.feCompUltimoAutorizado(auth, puntoVenta, cbteTipo);

        if (resp != null && resp.getErrors() != null && !resp.getErrors().getErr().isEmpty()) {
            StringBuilder sb = new StringBuilder();
            for (Err err : resp.getErrors().getErr()) {
                sb.append("[").append(err.getCode()).append("] ").append(err.getMsg()).append(" ");
            }
            throw new IllegalStateException("Error en FECompUltimoAutorizado: " + sb.toString().trim());
        }

        return resp != null ? resp.getCbteNro() : 0;
    }

    public static FECAEResponse solicitarCae(String token, String sign, long cuit,
                                             int puntoVenta, int cbteTipo, long nroComprobante,
                                             int concepto, LocalDate fchServDesde, LocalDate fchServHasta, LocalDate fchVtoPago,
                                             int docTipo, long docNro, int condicionIvaReceptorId,
                                             double importeTotal, double importeNeto, double importeIva,
                                             List<AlicuotaIvaParam> alicuotasIva,
                                             ComprobanteAsociadoParam asociado) throws Exception {
        ServiceSoap serviceSoap = obtenerPuertoSoap();

        FEAuthRequest auth = new FEAuthRequest();
        auth.setToken(token);
        auth.setSign(sign);
        auth.setCuit(cuit);

        FECAERequest feReq = new FECAERequest();
        FECAECabRequest cab = new FECAECabRequest();
        cab.setCantReg(1);
        cab.setPtoVta(puntoVenta);
        cab.setCbteTipo(cbteTipo);
        feReq.setFeCabReq(cab);

        ArrayOfFECAEDetRequest detArray = new ArrayOfFECAEDetRequest();
        FECAEDetRequest det = new FECAEDetRequest();
        det.setConcepto(concepto > 0 ? concepto : 1);
        det.setDocTipo(docTipo);
        det.setDocNro(docNro);
        det.setCondicionIVAReceptorId(condicionIvaReceptorId);
        det.setCbteDesde(nroComprobante);
        det.setCbteHasta(nroComprobante);

        LocalDate hoy = LocalDate.now();
        det.setCbteFch(hoy.format(FMT_AFIP));

        if (concepto == 2 || concepto == 3) {
            det.setFchServDesde((fchServDesde != null ? fchServDesde : hoy.withDayOfMonth(1)).format(FMT_AFIP));
            det.setFchServHasta((fchServHasta != null ? fchServHasta : hoy).format(FMT_AFIP));
            det.setFchVtoPago((fchVtoPago != null ? fchVtoPago : hoy.plusDays(10)).format(FMT_AFIP));
        }

        det.setImpTotal(importeTotal);
        det.setImpTotConc(0.00);
        det.setImpNeto(importeNeto);
        det.setImpOpEx(0.00);
        det.setImpTrib(0.00);
        det.setImpIVA(importeIva);
        det.setMonId("PES");
        det.setMonCotiz(1.0);

        if (asociado != null) {
            ArrayOfCbteAsoc asocArray = new ArrayOfCbteAsoc();
            CbteAsoc ca = new CbteAsoc();
            ca.setTipo(asociado.tipo());
            ca.setPtoVta(asociado.puntoVenta());
            ca.setNro(asociado.numero());
            asocArray.getCbteAsoc().add(ca);
            det.setCbtesAsoc(asocArray);
        }

        boolean esTipoC = cbteTipo == 11 || cbteTipo == 12 || cbteTipo == 13;
        if (!esTipoC && alicuotasIva != null && !alicuotasIva.isEmpty()) {
            ArrayOfAlicIva ivaArray = new ArrayOfAlicIva();
            for (AlicuotaIvaParam item : alicuotasIva) {
                AlicIva alic = new AlicIva();
                alic.setId(item.afipId());
                alic.setBaseImp(item.baseImponible());
                alic.setImporte(item.importe());
                ivaArray.getAlicIva().add(alic);
            }
            det.setIva(ivaArray);
        } else if (!esTipoC && importeIva > 0) {
            ArrayOfAlicIva ivaArray = new ArrayOfAlicIva();
            AlicIva alic = new AlicIva();
            alic.setId(5);
            alic.setBaseImp(importeNeto);
            alic.setImporte(importeIva);
            ivaArray.getAlicIva().add(alic);
            det.setIva(ivaArray);
        }

        detArray.getFECAEDetRequest().add(det);
        feReq.setFeDetReq(detArray);

        return serviceSoap.fecaeSolicitar(auth, feReq);
    }
}
