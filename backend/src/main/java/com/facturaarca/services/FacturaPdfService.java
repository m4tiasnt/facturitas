package com.facturaarca.services;

import com.facturaarca.entities.Articulo;
import com.facturaarca.entities.Cliente;
import com.facturaarca.entities.Cobro;
import com.facturaarca.entities.ConfiguracionEmisor;
import com.facturaarca.entities.Domicilio;
import com.facturaarca.entities.FacturaVenta;
import com.facturaarca.entities.FacturaVentaDetalle;
import com.facturaarca.entities.Presupuesto;
import com.facturaarca.entities.PresupuestoDetalle;
import com.facturaarca.entities.PuntoVenta;
import com.facturaarca.entities.TipoMoneda;
import com.facturaarca.enums.EstadoFactura;
import com.facturaarca.enums.TipoComprobante;
import com.facturaarca.repository.CobroRepository;
import com.facturaarca.repository.FacturaVentaRepository;
import com.facturaarca.repository.PresupuestoRepository;
import com.facturaarca.util.FormatoComprobante;
import com.itextpdf.barcodes.BarcodeQRCode;
import com.itextpdf.io.font.constants.StandardFonts;
import com.itextpdf.io.image.ImageDataFactory;
import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.geom.Rectangle;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfPage;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.borders.Border;
import com.itextpdf.layout.borders.SolidBorder;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Image;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.element.Text;
import com.itextpdf.layout.properties.HorizontalAlignment;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import com.itextpdf.layout.properties.VerticalAlignment;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.Date;
import java.util.Locale;

/**
 * Genera PDFs A4 oficiales ARCA para Factura A/B/C, Nota de Crédito/Débito A/B/C
 * y presupuestos no fiscales.
 */
@Service
public class FacturaPdfService {

    public static final String URL_QR_AFIP = "https://www.afip.gob.ar/fe/qr/?p=";

    private static final DeviceRgb COLOR_PRIMARIO = new DeviceRgb(19, 37, 32);       // Estudio Verde deep ink
    private static final DeviceRgb COLOR_GRIS_TEXTO = new DeviceRgb(62, 79, 73);
    private static final DeviceRgb COLOR_FONDO_SUAVE = new DeviceRgb(245, 246, 243);
    private static final DeviceRgb COLOR_BORDE = new DeviceRgb(203, 213, 209);
    private static final DeviceRgb COLOR_BORDE_FUERTE = new DeviceRgb(19, 37, 32);
    private static final DeviceRgb COLOR_ALERTA_BORRADOR_BG = new DeviceRgb(254, 243, 199);
    private static final DeviceRgb COLOR_ALERTA_BORRADOR_FG = new DeviceRgb(146, 64, 14);
    private static final DeviceRgb COLOR_ALERTA_ANULADA_BG = new DeviceRgb(254, 226, 226);
    private static final DeviceRgb COLOR_ALERTA_ANULADA_FG = new DeviceRgb(153, 27, 27);

    private final FacturaVentaRepository facturaVentaRepository;
    private final PresupuestoRepository presupuestoRepository;
    private final ConfiguracionService configuracionService;

    @Autowired(required = false)
    private CobroRepository cobroRepository;

    @Value("${arca.cuit:20304567814}")
    private Long arcaCuitFallback;

    @Value("${arca.emisor.nombre-fantasia:Facturitas}")
    private String emisorNombreFantasiaFallback;

    @Value("${arca.emisor.razon-social:Martín Alejandro Gómez}")
    private String emisorRazonSocialFallback;

    @Value("${arca.emisor.condicion-iva:Responsable Monotributo}")
    private String emisorCondicionIvaFallback;

    @Value("${arca.emisor.ingresos-brutos:Exento}")
    private String emisorIngresosBrutosFallback;

    @Value("${arca.emisor.inicio-actividades:01/01/2024}")
    private String emisorInicioActividadesFallback;

    @Autowired
    public FacturaPdfService(
            FacturaVentaRepository facturaVentaRepository,
            PresupuestoRepository presupuestoRepository,
            ConfiguracionService configuracionService) {
        this.facturaVentaRepository = facturaVentaRepository;
        this.presupuestoRepository = presupuestoRepository;
        this.configuracionService = configuracionService;
    }

    public FacturaPdfService(FacturaVentaRepository facturaVentaRepository) {
        this(facturaVentaRepository, null, null);
    }

    public record PdfComprobante(byte[] bytes, String filename) {}

    @Transactional(readOnly = true)
    public PdfComprobante generarFacturaPdf(Long id) throws IOException {
        FacturaVenta factura = facturaVentaRepository.buscarConDetalles(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La factura solicitada no existe"));
        return new PdfComprobante(renderizarPdf(factura), construirNombreArchivo(factura));
    }

    @Transactional(readOnly = true)
    public PdfComprobante generarPresupuestoPdf(Long id) throws IOException {
        if (presupuestoRepository == null) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Repositorio de presupuestos no disponible");
        }
        Presupuesto p = presupuestoRepository.buscarConDetalles(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El presupuesto solicitado no existe"));
        return new PdfComprobante(renderizarPresupuestoPdf(p), String.format("presupuesto_P-%05d.pdf", p.getNumero()));
    }

    @Transactional(readOnly = true)
    public PdfComprobante generarReciboPdf(Long cobroId) throws IOException {
        if (cobroRepository == null) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Repositorio de cobros no disponible");
        }
        Cobro c = cobroRepository.findByIdConRelaciones(cobroId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El cobro solicitado no existe"));
        String nroRecibo = String.format("REC-%08d", c.getId());
        return new PdfComprobante(renderizarReciboPdf(c, nroRecibo), "recibo_" + nroRecibo + ".pdf");
    }

    public byte[] renderizarReciboPdf(Cobro cobro, String nroRecibo) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        PdfWriter writer = new PdfWriter(baos);
        PdfDocument pdf = new PdfDocument(writer);
        Document document = new Document(pdf, PageSize.A4, false);
        document.setMargins(28, 30, 42, 30);

        PdfFont regular = PdfFontFactory.createFont(StandardFonts.HELVETICA);
        PdfFont negrita = PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD);

        try {
            ConfiguracionEmisor cfg = obtenerConfig();
            FacturaVenta fac = cobro.getFacturaVenta();
            Cliente cli = cobro.getCliente();
            String simbolo = fac != null && fac.getTipoMoneda() != null && fac.getTipoMoneda().getSimbolo() != null
                    ? fac.getTipoMoneda().getSimbolo() : "$";
            String facNro = (fac != null && fac.getPuntoVenta() != null && fac.getNumero() != null)
                    ? FormatoComprobante.formatearNumeroComprobante(fac.getPuntoVenta().getNumero(), fac.getNumero())
                    : (fac != null ? "#" + fac.getId() : "—");
            String facTipo = fac != null && fac.getTipoComprobante() != null
                    ? fac.getTipoComprobante().getCodigoCorto() : "FC";

            // Banda superior no fiscal
            document.add(new Paragraph("RECIBO DE COBRO — DOCUMENTO NO VÁLIDO COMO FACTURA")
                    .setFont(negrita).setFontSize(8.5f).setFontColor(COLOR_PRIMARIO)
                    .setBackgroundColor(COLOR_FONDO_SUAVE)
                    .setBorder(new SolidBorder(COLOR_BORDE, 0.8f))
                    .setTextAlignment(TextAlignment.CENTER)
                    .setPadding(6f).setMarginBottom(10f));

            // Cabecera con sello "X"
            Table header = new Table(UnitValue.createPercentArray(new float[]{45f, 10f, 45f}))
                    .setWidth(UnitValue.createPercentValue(100))
                    .setBorder(new SolidBorder(COLOR_BORDE_FUERTE, 1f));

            Cell izq = new Cell().setBorder(Border.NO_BORDER).setPadding(12f);
            izq.add(new Paragraph(cfg.getNombreFantasia()).setFont(negrita).setFontSize(14f).setFontColor(COLOR_PRIMARIO).setMarginBottom(3f));
            izq.add(lineaDato("Razón social: ", cfg.getRazonSocial(), negrita, regular, 8.5f));
            izq.add(lineaDato("CUIT: ", cfg.getCuit(), negrita, regular, 8.5f));
            izq.add(lineaDato("Domicilio: ", cfg.getDomicilioFiscal(), negrita, regular, 8.5f));

            Cell centro = new Cell().setBorder(Border.NO_BORDER)
                    .setBorderLeft(new SolidBorder(COLOR_BORDE, 0.8f))
                    .setBorderRight(new SolidBorder(COLOR_BORDE, 0.8f))
                    .setBackgroundColor(COLOR_FONDO_SUAVE)
                    .setTextAlignment(TextAlignment.CENTER).setVerticalAlignment(VerticalAlignment.MIDDLE).setPadding(6f);
            centro.add(new Paragraph("X").setFont(negrita).setFontSize(22f).setFontColor(COLOR_PRIMARIO).setMarginBottom(0));
            centro.add(new Paragraph("RECIBO").setFont(negrita).setFontSize(6.5f).setFontColor(COLOR_GRIS_TEXTO));

            Cell der = new Cell().setBorder(Border.NO_BORDER).setPadding(12f);
            der.add(new Paragraph("RECIBO X").setFont(negrita).setFontSize(13f).setFontColor(COLOR_PRIMARIO).setMarginBottom(4f));
            der.add(lineaDato("Número: ", nroRecibo, negrita, regular, 9f));
            der.add(lineaDato("Fecha de cobro: ", formatearFecha(cobro.getFecha()), negrita, regular, 9f));
            der.add(lineaDato("Medio de pago: ", cobro.getMedioPago() != null ? cobro.getMedioPago().getDenominacion() : "Efectivo", negrita, regular, 9f));
            if (cobro.getReferencia() != null && !cobro.getReferencia().isBlank()) {
                der.add(lineaDato("Referencia: ", cobro.getReferencia(), negrita, regular, 8.5f));
            }

            header.addCell(izq).addCell(centro).addCell(der);
            document.add(header);

            // Datos del cliente
            Table clienteBox = new Table(UnitValue.createPercentArray(new float[]{60f, 40f}))
                    .setWidth(UnitValue.createPercentValue(100))
                    .setMarginTop(12f)
                    .setBorder(new SolidBorder(COLOR_BORDE, 0.8f));
            Cell c1 = new Cell().setBorder(Border.NO_BORDER).setPadding(10f);
            c1.add(lineaDato("Recibimos de: ", cli != null ? cli.getDenominacion() : "Consumidor Final", negrita, regular, 9.5f));
            c1.add(lineaDato("CUIT / CUIL: ", cli != null && cli.getCuitCuil() != null ? cli.getCuitCuil() : "—", negrita, regular, 8.5f));
            Cell c2 = new Cell().setBorder(Border.NO_BORDER).setPadding(10f);
            c2.add(lineaDato("Registrado por: ", cobro.getUsuario() != null ? "@" + cobro.getUsuario().getUsuario() : "sistema", negrita, regular, 8.5f));
            clienteBox.addCell(c1).addCell(c2);
            document.add(clienteBox);

            // Detalle de imputación
            Table det = new Table(UnitValue.createPercentArray(new float[]{38f, 22f, 20f, 20f}))
                    .setWidth(UnitValue.createPercentValue(100)).setMarginTop(14f);
            det.addHeaderCell(celdaHeaderTabla("Comprobante imputado", negrita, TextAlignment.LEFT));
            det.addHeaderCell(celdaHeaderTabla("Total comprobante", negrita, TextAlignment.RIGHT));
            det.addHeaderCell(celdaHeaderTabla("Importe abonado", negrita, TextAlignment.RIGHT));
            det.addHeaderCell(celdaHeaderTabla("Saldo restante", negrita, TextAlignment.RIGHT));

            BigDecimal totalFac = fac != null && fac.getImporteTotal() != null ? fac.getImporteTotal() : cobro.getMonto();
            BigDecimal saldoRest = fac != null && fac.getImporteSaldo() != null ? fac.getImporteSaldo() : BigDecimal.ZERO;

            det.addCell(celdaDetalle(facTipo + " " + facNro, negrita, TextAlignment.LEFT, null));
            det.addCell(celdaDetalle(formatearMoneda(simbolo, totalFac), regular, TextAlignment.RIGHT, null));
            det.addCell(celdaDetalle(formatearMoneda(simbolo, cobro.getMonto()), negrita, TextAlignment.RIGHT, COLOR_FONDO_SUAVE));
            det.addCell(celdaDetalle(formatearMoneda(simbolo, saldoRest), regular, TextAlignment.RIGHT, null));
            document.add(det);

            // Destacado de importe recibido
            Table totBox = new Table(UnitValue.createPercentArray(new float[]{55f, 45f}))
                    .setWidth(UnitValue.createPercentValue(100)).setMarginTop(16f);
            Cell obsCell = new Cell().setBorder(new SolidBorder(COLOR_BORDE, 0.8f)).setPadding(10f);
            obsCell.add(new Paragraph("Observaciones:").setFont(negrita).setFontSize(8.5f).setFontColor(COLOR_PRIMARIO).setMarginBottom(3f));
            obsCell.add(new Paragraph(cobro.getObservaciones() != null && !cobro.getObservaciones().isBlank()
                    ? cobro.getObservaciones() : "Pago imputado correctamente a cuenta corriente.")
                    .setFont(regular).setFontSize(8.5f).setFontColor(COLOR_GRIS_TEXTO));

            Cell montoCell = new Cell().setBorder(new SolidBorder(COLOR_BORDE_FUERTE, 1f))
                    .setBackgroundColor(COLOR_FONDO_SUAVE).setPadding(12f).setVerticalAlignment(VerticalAlignment.MIDDLE);
            montoCell.add(new Paragraph("TOTAL RECIBIDO").setFont(negrita).setFontSize(8.5f).setFontColor(COLOR_GRIS_TEXTO)
                    .setTextAlignment(TextAlignment.RIGHT).setMarginBottom(3f));
            montoCell.add(new Paragraph(formatearMoneda(simbolo, cobro.getMonto()))
                    .setFont(negrita).setFontSize(17f).setFontColor(COLOR_PRIMARIO).setTextAlignment(TextAlignment.RIGHT));

            totBox.addCell(obsCell).addCell(montoCell);
            document.add(totBox);

            // Firma
            Table firma = new Table(UnitValue.createPercentArray(new float[]{60f, 40f}))
                    .setWidth(UnitValue.createPercentValue(100)).setMarginTop(42f);
            firma.addCell(new Cell().setBorder(Border.NO_BORDER));
            Cell fCell = new Cell().setBorder(Border.NO_BORDER)
                    .setBorderTop(new SolidBorder(COLOR_BORDE_FUERTE, 0.8f))
                    .setPaddingTop(5f).setTextAlignment(TextAlignment.CENTER);
            fCell.add(new Paragraph("Firma y aclaración · " + cfg.getRazonSocial())
                    .setFont(regular).setFontSize(8f).setFontColor(COLOR_GRIS_TEXTO));
            firma.addCell(fCell);
            document.add(firma);

            estamparNumeracionPaginas(document, pdf, regular);
        } finally {
            document.close();
        }
        return baos.toByteArray();
    }

    public byte[] renderizarPdf(FacturaVenta factura) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        PdfWriter writer = new PdfWriter(baos);
        PdfDocument pdf = new PdfDocument(writer);
        Document document = new Document(pdf, PageSize.A4, false);
        document.setMargins(26, 28, 38, 28);

        PdfFont regular = PdfFontFactory.createFont(StandardFonts.HELVETICA);
        PdfFont negrita = PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD);

        try {
            agregarBandaSuperior(document, factura, negrita);
            agregarCabeceraFiscal(document, factura, regular, negrita);
            agregarDatosReceptor(document, factura, regular, negrita);
            agregarTablaDetalles(document, factura, regular, negrita);
            agregarBloqueTotalesYObservaciones(document, factura, regular, negrita);
            agregarPieFiscalYQr(document, pdf, factura, regular, negrita);
            estamparNumeracionPaginas(document, pdf, regular);
        } finally {
            document.close();
        }
        return baos.toByteArray();
    }

    public byte[] renderizarPresupuestoPdf(Presupuesto p) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        PdfWriter writer = new PdfWriter(baos);
        PdfDocument pdf = new PdfDocument(writer);
        Document document = new Document(pdf, PageSize.A4, false);
        document.setMargins(28, 28, 38, 28);

        PdfFont regular = PdfFontFactory.createFont(StandardFonts.HELVETICA);
        PdfFont negrita = PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD);
        ConfiguracionEmisor cfg = obtenerConfig();
        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("dd/MM/yyyy");

        try {
            Table banner = new Table(UnitValue.createPercentArray(1)).setWidth(UnitValue.createPercentValue(100));
            banner.addCell(new Cell()
                    .add(new Paragraph("PRESUPUESTO — DOCUMENTO NO VÁLIDO COMO FACTURA").setFont(negrita).setFontSize(9f).setFontColor(COLOR_PRIMARIO))
                    .setBackgroundColor(COLOR_FONDO_SUAVE)
                    .setBorder(new SolidBorder(COLOR_BORDE_FUERTE, 1f))
                    .setPadding(5f).setTextAlignment(TextAlignment.CENTER));
            document.add(banner);

            Table cab = new Table(UnitValue.createPercentArray(new float[]{55f, 45f})).setWidth(UnitValue.createPercentValue(100));
            Cell izq = new Cell().setBorder(new SolidBorder(COLOR_BORDE_FUERTE, 1f)).setBorderTop(Border.NO_BORDER).setPadding(10f);
            izq.add(new Paragraph(cfg.getNombreFantasia()).setFont(negrita).setFontSize(14f).setFontColor(COLOR_PRIMARIO).setMarginBottom(4f));
            izq.add(lineaDato("Razón Social: ", cfg.getRazonSocial(), negrita, regular, 8.5f));
            izq.add(lineaDato("CUIT: ", cfg.getCuit(), negrita, regular, 8.5f));
            izq.add(lineaDato("Domicilio: ", cfg.getDomicilioFiscal(), negrita, regular, 8.5f));

            Cell der = new Cell().setBorder(new SolidBorder(COLOR_BORDE_FUERTE, 1f)).setBorderTop(Border.NO_BORDER).setPadding(10f);
            der.add(new Paragraph("PRESUPUESTO " + String.format("P-%05d", p.getNumero()))
                    .setFont(negrita).setFontSize(13f).setFontColor(COLOR_PRIMARIO).setMarginBottom(4f));
            der.add(lineaDato("Fecha de emisión: ", p.getFechaEmision() != null ? p.getFechaEmision().format(dtf) : "—", negrita, regular, 8.5f));
            der.add(lineaDato("Válido hasta: ", p.getFechaValidez() != null ? p.getFechaValidez().format(dtf) : "—", negrita, regular, 8.5f));
            der.add(lineaDato("Condición de venta: ", p.getCondicionVenta() != null ? p.getCondicionVenta().getDenominacion() : "Contado", negrita, regular, 8.5f));
            cab.addCell(izq).addCell(der);
            document.add(cab);

            Cliente cli = p.getCliente();
            Table rec = new Table(UnitValue.createPercentArray(1)).setWidth(UnitValue.createPercentValue(100)).setMarginTop(8f);
            Cell rCell = new Cell().setBorder(new SolidBorder(COLOR_BORDE, 0.8f)).setPadding(8f);
            rCell.add(lineaDato("Cliente: ", cli != null ? cli.getDenominacion() : "Consumidor Final", negrita, regular, 8.5f));
            rCell.add(lineaDato("CUIT / CUIL: ", cli != null ? cli.getCuitCuil() : "—", negrita, regular, 8.5f));
            rec.addCell(rCell);
            document.add(rec);

            Table tabla = new Table(UnitValue.createPercentArray(new float[]{12f, 40f, 10f, 15f, 8f, 15f}))
                    .setWidth(UnitValue.createPercentValue(100)).setMarginTop(10f);
            tabla.addHeaderCell(celdaHeaderTabla("Código", negrita, TextAlignment.LEFT));
            tabla.addHeaderCell(celdaHeaderTabla("Producto / Servicio", negrita, TextAlignment.LEFT));
            tabla.addHeaderCell(celdaHeaderTabla("Cant.", negrita, TextAlignment.RIGHT));
            tabla.addHeaderCell(celdaHeaderTabla("Precio Unit.", negrita, TextAlignment.RIGHT));
            tabla.addHeaderCell(celdaHeaderTabla("Bonif.", negrita, TextAlignment.RIGHT));
            tabla.addHeaderCell(celdaHeaderTabla("Subtotal", negrita, TextAlignment.RIGHT));

            String simb = p.getTipoMoneda() != null ? p.getTipoMoneda().getSimbolo() : "$";
            int idx = 0;
            if (p.getDetalles() != null) {
                for (PresupuestoDetalle det : p.getDetalles()) {
                    DeviceRgb fondo = (idx++ % 2 == 1) ? COLOR_FONDO_SUAVE : null;
                    Articulo art = det.getListaPrecioArticulo() != null ? det.getListaPrecioArticulo().getArticulo() : null;
                    tabla.addCell(celdaDetalle(art != null ? art.getCodigo() : "—", regular, TextAlignment.LEFT, fondo));
                    tabla.addCell(celdaDetalle(det.getDescripcion(), regular, TextAlignment.LEFT, fondo));
                    tabla.addCell(celdaDetalle(formatearCantidad(det.getCantidad()), regular, TextAlignment.RIGHT, fondo));
                    tabla.addCell(celdaDetalle(formatearMoneda(simb, det.getPrecioUnitario()), regular, TextAlignment.RIGHT, fondo));
                    tabla.addCell(celdaDetalle(String.format(Locale.forLanguageTag("es-AR"), "%.1f%%", det.getPorcentajeBonificacion()), regular, TextAlignment.RIGHT, fondo));
                    tabla.addCell(celdaDetalle(formatearMoneda(simb, det.getImporteSubtotal()), negrita, TextAlignment.RIGHT, fondo));
                }
            }
            document.add(tabla);

            Table tot = new Table(UnitValue.createPercentArray(new float[]{60f, 40f}))
                    .setWidth(UnitValue.createPercentValue(100)).setMarginTop(12f);
            tot.addCell(new Cell().setBorder(new SolidBorder(COLOR_BORDE, 0.8f)).setPadding(8f)
                    .add(lineaDato("Observaciones: ", p.getObservaciones() != null ? p.getObservaciones() : "—", negrita, regular, 8.5f)));
            tot.addCell(new Cell().setBorder(new SolidBorder(COLOR_BORDE_FUERTE, 1f)).setBackgroundColor(COLOR_FONDO_SUAVE).setPadding(10f)
                    .add(new Paragraph("TOTAL PRESUPUESTADO").setFont(regular).setFontSize(8f).setFontColor(COLOR_GRIS_TEXTO).setTextAlignment(TextAlignment.RIGHT))
                    .add(new Paragraph(formatearMoneda(simb, p.getImporteTotal())).setFont(negrita).setFontSize(14f).setFontColor(COLOR_PRIMARIO).setTextAlignment(TextAlignment.RIGHT)));
            document.add(tot);
            estamparNumeracionPaginas(document, pdf, regular);
        } finally {
            document.close();
        }
        return baos.toByteArray();
    }

    private ConfiguracionEmisor obtenerConfig() {
        if (configuracionService != null) {
            return configuracionService.obtenerEntidad();
        }
        return ConfiguracionEmisor.builder()
                .nombreFantasia(emisorNombreFantasiaFallback != null ? emisorNombreFantasiaFallback : "Facturitas")
                .razonSocial(emisorRazonSocialFallback != null ? emisorRazonSocialFallback : "Martín Alejandro Gómez")
                .cuit(formatearCuitLong(arcaCuitFallback))
                .condicionIva(emisorCondicionIvaFallback != null ? emisorCondicionIvaFallback : "Responsable Monotributo")
                .ingresosBrutos(emisorIngresosBrutosFallback != null ? emisorIngresosBrutosFallback : "Exento")
                .inicioActividades(emisorInicioActividadesFallback != null ? emisorInicioActividadesFallback : "01/01/2024")
                .domicilioFiscal("Domicilio Comercial")
                .build();
    }

    private void agregarBandaSuperior(Document document, FacturaVenta factura, PdfFont negrita) {
        EstadoFactura estado = factura.getEstado();
        if (estado != null && estado != EstadoFactura.AUTORIZADA) {
            boolean esAnulada = estado == EstadoFactura.ANULADA;
            DeviceRgb bg = esAnulada ? COLOR_ALERTA_ANULADA_BG : COLOR_ALERTA_BORRADOR_BG;
            DeviceRgb fg = esAnulada ? COLOR_ALERTA_ANULADA_FG : COLOR_ALERTA_BORRADOR_FG;
            String textoAviso = switch (estado) {
                case ANULADA -> "COMPROBANTE ANULADO" + (factura.getFechaAnulacion() != null ? " EL " + formatearFecha(factura.getFechaAnulacion()) : "");
                case RECHAZADA -> "COMPROBANTE RECHAZADO POR ARCA — NO VÁLIDO COMO FACTURA";
                case EN_PROCESO -> "COMPROBANTE EN PROCESO DE AUTORIZACIÓN — SIN CAE";
                default -> "COMPROBANTE EN BORRADOR — NO VÁLIDO COMO FACTURA";
            };
            Table banner = new Table(UnitValue.createPercentArray(1)).setWidth(UnitValue.createPercentValue(100));
            banner.addCell(new Cell().add(new Paragraph(textoAviso).setFont(negrita).setFontSize(9f).setFontColor(fg))
                    .setBackgroundColor(bg).setBorder(new SolidBorder(fg, 0.7f)).setPadding(5f).setTextAlignment(TextAlignment.CENTER));
            banner.setMarginBottom(6f);
            document.add(banner);
        }

        Table bandaOriginal = new Table(UnitValue.createPercentArray(1)).setWidth(UnitValue.createPercentValue(100));
        bandaOriginal.addCell(new Cell()
                .add(new Paragraph("ORIGINAL").setFont(negrita).setFontSize(9.5f).setFontColor(COLOR_PRIMARIO))
                .setBorder(new SolidBorder(COLOR_BORDE_FUERTE, 1f)).setBackgroundColor(COLOR_FONDO_SUAVE)
                .setPaddingTop(4f).setPaddingBottom(4f).setTextAlignment(TextAlignment.CENTER));
        document.add(bandaOriginal);
    }

    private void agregarCabeceraFiscal(Document document, FacturaVenta factura, PdfFont regular, PdfFont negrita) {
        ConfiguracionEmisor cfg = obtenerConfig();
        TipoComprobante tipoComp = factura.getTipoComprobante() != null ? factura.getTipoComprobante() : TipoComprobante.FACTURA_C;
        PuntoVenta pv = factura.getPuntoVenta();
        int ptoVtaNum = pv != null ? pv.getNumero() : 1;
        String ptoVtaStr = FormatoComprobante.formatearPuntoVenta(ptoVtaNum);
        String nroCmpStr = factura.getNumero() != null ? FormatoComprobante.formatearNumero8Digitos(factura.getNumero()) : "PROVISORIO";
        String domicilioComercial = pv != null && pv.getDomicilioComercial() != null && !pv.getDomicilioComercial().isBlank()
                ? pv.getDomicilioComercial() : cfg.getDomicilioFiscal();
        String sucursal = pv != null && pv.getDescripcion() != null && !pv.getDescripcion().isBlank() ? " (" + pv.getDescripcion() + ")" : "";
        String condEmisorTexto = formatearCondicionIvaEmisor(cfg.getCondicionIva());

        Table cabecera = new Table(UnitValue.createPercentArray(new float[]{44f, 12f, 44f})).setWidth(UnitValue.createPercentValue(100));

        Cell colIzq = new Cell().setBorder(new SolidBorder(COLOR_BORDE_FUERTE, 1f)).setBorderTop(Border.NO_BORDER)
                .setPadding(10f).setVerticalAlignment(VerticalAlignment.TOP);
        colIzq.add(new Paragraph(cfg.getNombreFantasia()).setFont(negrita).setFontSize(14f).setFontColor(COLOR_PRIMARIO).setMarginBottom(6f));
        colIzq.add(lineaDato("Razón Social: ", cfg.getRazonSocial(), negrita, regular, 8.5f));
        colIzq.add(lineaDato("Domicilio Comercial: ", domicilioComercial + sucursal, negrita, regular, 8.5f));
        colIzq.add(lineaDato("Condición frente al IVA: ", condEmisorTexto, negrita, regular, 8.5f));

        Cell colCentro = new Cell().setBorder(new SolidBorder(COLOR_BORDE_FUERTE, 1f)).setBorderTop(Border.NO_BORDER)
                .setBorderLeft(Border.NO_BORDER).setBorderRight(Border.NO_BORDER).setBackgroundColor(COLOR_FONDO_SUAVE)
                .setPadding(6f).setVerticalAlignment(VerticalAlignment.TOP).setTextAlignment(TextAlignment.CENTER);
        Table recuadroLetra = new Table(UnitValue.createPercentArray(1)).setWidth(UnitValue.createPercentValue(100));
        Cell celdaLetra = new Cell().setBorder(new SolidBorder(COLOR_BORDE_FUERTE, 1f)).setBackgroundColor(ColorConstants.WHITE)
                .setPaddingTop(4f).setPaddingBottom(4f).setTextAlignment(TextAlignment.CENTER);
        celdaLetra.add(new Paragraph(tipoComp.getLetra()).setFont(negrita).setFontSize(24f).setFontColor(COLOR_PRIMARIO)
                .setTextAlignment(TextAlignment.CENTER).setMarginBottom(0f).setMultipliedLeading(1f));
        celdaLetra.add(new Paragraph(String.format("COD. %03d", tipoComp.getCodigoAfip())).setFont(negrita).setFontSize(7f)
                .setFontColor(COLOR_GRIS_TEXTO).setTextAlignment(TextAlignment.CENTER).setMarginTop(2f));
        recuadroLetra.addCell(celdaLetra);
        colCentro.add(recuadroLetra);

        Cell colDer = new Cell().setBorder(new SolidBorder(COLOR_BORDE_FUERTE, 1f)).setBorderTop(Border.NO_BORDER)
                .setPadding(10f).setVerticalAlignment(VerticalAlignment.TOP);
        String tituloDoc = tipoComp.isNotaCredito() ? "NOTA DE CRÉDITO" : (tipoComp.isNotaDebito() ? "NOTA DE DÉBITO" : "FACTURA");
        colDer.add(new Paragraph(tituloDoc).setFont(negrita).setFontSize(14f).setFontColor(COLOR_PRIMARIO).setMarginBottom(4f));
        colDer.add(lineaDato("Punto de Venta: ", ptoVtaStr + "   Comp. Nro: " + nroCmpStr, negrita, regular, 9f));
        colDer.add(lineaDato("Fecha de Emisión: ", factura.getFechaEmision() != null ? formatearFecha(factura.getFechaEmision()) : "Sin emitir", negrita, regular, 8.5f));
        colDer.add(lineaDato("CUIT: ", cfg.getCuit(), negrita, regular, 8.5f));
        colDer.add(lineaDato("Ingresos Brutos: ", cfg.getIngresosBrutos(), negrita, regular, 8.5f));
        colDer.add(lineaDato("Inicio de Actividades: ", cfg.getInicioActividades(), negrita, regular, 8.5f));

        cabecera.addCell(colIzq).addCell(colCentro).addCell(colDer);
        document.add(cabecera);

        if (factura.getComprobanteAsociado() != null) {
            FacturaVenta asoc = factura.getComprobanteAsociado();
            int asocPv = asoc.getPuntoVenta() != null ? asoc.getPuntoVenta().getNumero() : 1;
            String nroAsoc = asoc.getNumero() != null ? FormatoComprobante.formatearNumeroComprobante(asocPv, asoc.getNumero()) : "#" + asoc.getId();
            String tipoAsoc = asoc.getTipoComprobante() != null ? asoc.getTipoComprobante().getDenominacion() : "Factura";
            Table asocTbl = new Table(UnitValue.createPercentArray(1)).setWidth(UnitValue.createPercentValue(100)).setMarginTop(4f);
            asocTbl.addCell(new Cell().setBorder(new SolidBorder(COLOR_BORDE, 0.8f)).setBackgroundColor(COLOR_FONDO_SUAVE).setPadding(5f)
                    .add(lineaDato("Comprobante Asociado: ", tipoAsoc + " N° " + nroAsoc, negrita, regular, 8.5f)));
            document.add(asocTbl);
        }
    }

    private void agregarDatosReceptor(Document document, FacturaVenta factura, PdfFont regular, PdfFont negrita) {
        Cliente cliente = factura.getCliente();
        String denominacion = (cliente != null && cliente.getDenominacion() != null && !cliente.getDenominacion().isBlank())
                ? cliente.getDenominacion() : "Consumidor Final";
        String cuit = (cliente != null && cliente.getCuitCuil() != null && !cliente.getCuitCuil().isBlank())
                ? cliente.getCuitCuil() : "—";
        String condIva = factura.getCondicionIva() != null && factura.getCondicionIva().getDenominacion() != null
                ? factura.getCondicionIva().getDenominacion() : "Consumidor Final";
        String condVenta = factura.getCondicionVenta() != null ? factura.getCondicionVenta().getDenominacion() : "Contado";
        TipoMoneda moneda = factura.getTipoMoneda();
        String monedaStr = moneda != null ? moneda.getDenominacion() + " (" + moneda.getSimbolo() + ")" : "Peso Argentino ($)";

        Table receptor = new Table(UnitValue.createPercentArray(new float[]{46f, 54f}))
                .setWidth(UnitValue.createPercentValue(100)).setMarginTop(6f);

        Cell izquierda = new Cell().setBorder(new SolidBorder(COLOR_BORDE_FUERTE, 1f)).setBorderRight(Border.NO_BORDER).setPadding(8f);
        izquierda.add(lineaDato("CUIT / CUIL: ", cuit, negrita, regular, 8.5f));
        izquierda.add(lineaDato("Condición frente al IVA: ", condIva, negrita, regular, 8.5f));
        izquierda.add(lineaDato("Condición de venta: ", condVenta, negrita, regular, 8.5f));

        Cell derecha = new Cell().setBorder(new SolidBorder(COLOR_BORDE_FUERTE, 1f)).setBorderLeft(Border.NO_BORDER).setPadding(8f);
        derecha.add(lineaDato("Apellido y Nombre / Razón Social: ", denominacion, negrita, regular, 8.5f));
        derecha.add(lineaDato("Domicilio Comercial: ", formatearDomicilioCliente(cliente), negrita, regular, 8.5f));
        derecha.add(lineaDato("Moneda: ", monedaStr, negrita, regular, 8.5f));

        receptor.addCell(izquierda).addCell(derecha);
        document.add(receptor);
    }

    private void agregarTablaDetalles(Document document, FacturaVenta factura, PdfFont regular, PdfFont negrita) {
        boolean discriminaIva = factura.getTipoComprobante() != null && factura.getTipoComprobante().discriminaIva();
        float[] widths = discriminaIva
                ? new float[]{11f, 33f, 9f, 14f, 8f, 9f, 16f}
                : new float[]{12f, 38f, 10f, 15f, 10f, 15f};
        Table tabla = new Table(UnitValue.createPercentArray(widths)).setWidth(UnitValue.createPercentValue(100)).setMarginTop(10f);

        tabla.addHeaderCell(celdaHeaderTabla("Código", negrita, TextAlignment.LEFT));
        tabla.addHeaderCell(celdaHeaderTabla("Producto / Servicio", negrita, TextAlignment.LEFT));
        tabla.addHeaderCell(celdaHeaderTabla("Cantidad", negrita, TextAlignment.RIGHT));
        tabla.addHeaderCell(celdaHeaderTabla(discriminaIva ? "Precio Neto" : "Precio Unit.", negrita, TextAlignment.RIGHT));
        tabla.addHeaderCell(celdaHeaderTabla("% Bonif.", negrita, TextAlignment.RIGHT));
        if (discriminaIva) tabla.addHeaderCell(celdaHeaderTabla("IVA", negrita, TextAlignment.RIGHT));
        tabla.addHeaderCell(celdaHeaderTabla(discriminaIva ? "Subtotal Neto" : "Subtotal", negrita, TextAlignment.RIGHT));

        String simbolo = factura.getTipoMoneda() != null && factura.getTipoMoneda().getSimbolo() != null
                ? factura.getTipoMoneda().getSimbolo() : "$";

        if (factura.getDetalles() == null || factura.getDetalles().isEmpty()) {
            tabla.addCell(new Cell(1, widths.length)
                    .add(new Paragraph("Sin ítems registrados.").setFont(regular).setFontSize(8.5f).setFontColor(COLOR_GRIS_TEXTO))
                    .setPadding(10f).setTextAlignment(TextAlignment.CENTER).setBorder(new SolidBorder(COLOR_BORDE, 0.5f)));
        } else {
            int idx = 0;
            for (FacturaVentaDetalle det : factura.getDetalles()) {
                DeviceRgb fondo = (idx++ % 2 == 1) ? COLOR_FONDO_SUAVE : null;
                Articulo art = det.getListaPrecioArticulo() != null ? det.getListaPrecioArticulo().getArticulo() : null;
                String codigo = art != null && art.getCodigo() != null ? art.getCodigo() : "—";
                String desc = det.getDescripcion() != null && !det.getDescripcion().isBlank()
                        ? det.getDescripcion() : (art != null ? art.getDenominacion() : "Artículo");

                BigDecimal alic = det.getAlicuotaIva() != null ? det.getAlicuotaIva() : BigDecimal.ZERO;
                BigDecimal precioMostrar = det.getPrecioUnitario();
                BigDecimal subtotalMostrar = det.getImporteSubtotal();
                if (discriminaIva) {
                    if (precioMostrar != null && alic.compareTo(BigDecimal.ZERO) > 0) {
                        BigDecimal divisor = BigDecimal.ONE.add(alic.divide(new BigDecimal("100"), 6, RoundingMode.HALF_UP));
                        precioMostrar = precioMostrar.divide(divisor, 2, RoundingMode.HALF_UP);
                    }
                    subtotalMostrar = det.getImporteNeto() != null ? det.getImporteNeto() : det.getImporteSubtotal();
                }

                tabla.addCell(celdaDetalle(codigo, regular, TextAlignment.LEFT, fondo));
                tabla.addCell(celdaDetalle(desc, regular, TextAlignment.LEFT, fondo));
                tabla.addCell(celdaDetalle(formatearCantidad(det.getCantidad()), regular, TextAlignment.RIGHT, fondo));
                tabla.addCell(celdaDetalle(formatearMoneda(simbolo, precioMostrar), regular, TextAlignment.RIGHT, fondo));
                tabla.addCell(celdaDetalle(String.format(Locale.forLanguageTag("es-AR"), "%.2f%%", det.getPorcentajeBonificacion()), regular, TextAlignment.RIGHT, fondo));
                if (discriminaIva) {
                    tabla.addCell(celdaDetalle(String.format(Locale.forLanguageTag("es-AR"), "%.1f%%", alic), regular, TextAlignment.RIGHT, fondo));
                }
                tabla.addCell(celdaDetalle(formatearMoneda(simbolo, subtotalMostrar), negrita, TextAlignment.RIGHT, fondo));
            }
        }
        document.add(tabla);
    }

    private void agregarBloqueTotalesYObservaciones(Document document, FacturaVenta factura, PdfFont regular, PdfFont negrita) {
        String simbolo = factura.getTipoMoneda() != null && factura.getTipoMoneda().getSimbolo() != null
                ? factura.getTipoMoneda().getSimbolo() : "$";
        BigDecimal total = factura.getImporteTotal() != null ? factura.getImporteTotal() : BigDecimal.ZERO;
        boolean discriminaIva = factura.getTipoComprobante() != null && factura.getTipoComprobante().discriminaIva();

        var detallesList = factura.getDetalles() != null ? factura.getDetalles() : java.util.List.<FacturaVentaDetalle>of();
        BigDecimal neto = detallesList.stream()
                .map(FacturaVentaDetalle::getImporteNeto).filter(v -> v != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP);
        BigDecimal iva = detallesList.stream()
                .map(FacturaVentaDetalle::getImporteIva).filter(v -> v != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP);

        Table bloque = new Table(UnitValue.createPercentArray(new float[]{56f, 44f}))
                .setWidth(UnitValue.createPercentValue(100)).setMarginTop(12f).setKeepTogether(true);

        Cell obsCell = new Cell().setBorder(new SolidBorder(COLOR_BORDE, 0.8f)).setPadding(8f).setVerticalAlignment(VerticalAlignment.TOP);
        obsCell.add(new Paragraph("Observaciones:").setFont(negrita).setFontSize(8.5f).setFontColor(COLOR_PRIMARIO).setMarginBottom(3f));
        obsCell.add(new Paragraph(factura.getObservaciones() != null && !factura.getObservaciones().isBlank() ? factura.getObservaciones() : "—")
                .setFont(regular).setFontSize(8.5f).setFontColor(COLOR_GRIS_TEXTO));
        ConfiguracionEmisor cfgPago = obtenerConfig();
        if (cfgPago.getAliasCbu() != null && !cfgPago.getAliasCbu().isBlank()) {
            String titularTxt = cfgPago.getTitularCuenta() != null && !cfgPago.getTitularCuenta().isBlank()
                    ? " · Titular: " + cfgPago.getTitularCuenta() : "";
            obsCell.add(new Paragraph("Datos para transferencia: " + cfgPago.getAliasCbu() + titularTxt)
                    .setFont(negrita).setFontSize(8f).setFontColor(COLOR_PRIMARIO).setMarginTop(6f));
        }

        Cell totalesCell = new Cell().setBorder(new SolidBorder(COLOR_BORDE_FUERTE, 1f)).setBackgroundColor(COLOR_FONDO_SUAVE)
                .setPadding(8f).setVerticalAlignment(VerticalAlignment.MIDDLE);

        Table tablaTotales = new Table(UnitValue.createPercentArray(new float[]{55f, 45f})).setWidth(UnitValue.createPercentValue(100));
        if (discriminaIva) {
            tablaTotales.addCell(celdaTotalLabel("Importe Neto Gravado:", regular, 8.5f));
            tablaTotales.addCell(celdaTotalValor(formatearMoneda(simbolo, neto), regular, 8.5f));
            java.util.Map<BigDecimal, BigDecimal> ivaPorAlicuota = new java.util.TreeMap<>(java.util.Collections.reverseOrder());
            for (FacturaVentaDetalle d : detallesList) {
                BigDecimal alic = d.getAlicuotaIva() != null ? d.getAlicuotaIva().setScale(1, RoundingMode.HALF_UP) : BigDecimal.ZERO;
                BigDecimal impIva = d.getImporteIva() != null ? d.getImporteIva() : BigDecimal.ZERO;
                if (alic.compareTo(BigDecimal.ZERO) > 0 && impIva.compareTo(BigDecimal.ZERO) > 0) {
                    ivaPorAlicuota.merge(alic, impIva, BigDecimal::add);
                }
            }
            if (ivaPorAlicuota.isEmpty()) {
                tablaTotales.addCell(celdaTotalLabel("IVA Discriminado:", regular, 8.5f));
                tablaTotales.addCell(celdaTotalValor(formatearMoneda(simbolo, iva), regular, 8.5f));
            } else {
                Locale esAr = Locale.forLanguageTag("es-AR");
                for (var entry : ivaPorAlicuota.entrySet()) {
                    String etiquetaAlic = String.format(esAr, "IVA %.1f%%:", entry.getKey()).replace(",0%", "%");
                    tablaTotales.addCell(celdaTotalLabel(etiquetaAlic, regular, 8.5f));
                    tablaTotales.addCell(celdaTotalValor(formatearMoneda(simbolo, entry.getValue().setScale(2, RoundingMode.HALF_UP)), regular, 8.5f));
                }
            }
        } else {
            tablaTotales.addCell(celdaTotalLabel("Subtotal:", regular, 8.5f));
            tablaTotales.addCell(celdaTotalValor(formatearMoneda(simbolo, total), regular, 8.5f));
        }
        tablaTotales.addCell(celdaTotalLabel("Importe Otros Tributos:", regular, 8.5f));
        tablaTotales.addCell(celdaTotalValor(formatearMoneda(simbolo, BigDecimal.ZERO), regular, 8.5f));
        tablaTotales.addCell(celdaTotalLabel("Importe Total:", negrita, 11f).setPaddingTop(5f));
        tablaTotales.addCell(celdaTotalValor(formatearMoneda(simbolo, total), negrita, 11f).setPaddingTop(5f));

        totalesCell.add(tablaTotales);
        bloque.addCell(obsCell).addCell(totalesCell);
        document.add(bloque);
    }

    private void agregarPieFiscalYQr(Document document, PdfDocument pdf, FacturaVenta factura, PdfFont regular, PdfFont negrita) {
        Table pie = new Table(UnitValue.createPercentArray(new float[]{22f, 42f, 36f}))
                .setWidth(UnitValue.createPercentValue(100)).setMarginTop(14f).setKeepTogether(true);

        boolean tieneCae = factura.getCae() != null && !factura.getCae().isBlank();
        if (tieneCae) {
            BarcodeQRCode qrCode = new BarcodeQRCode(construirUrlQrArca(factura));
            Image qrImage = new Image(qrCode.createFormXObject(ColorConstants.BLACK, pdf))
                    .setWidth(80f).setHeight(80f).setHorizontalAlignment(HorizontalAlignment.LEFT);
            pie.addCell(new Cell().setBorder(new SolidBorder(COLOR_BORDE, 0.5f)).setBackgroundColor(ColorConstants.WHITE)
                    .setPadding(5f).setVerticalAlignment(VerticalAlignment.MIDDLE).add(qrImage));

            Cell celdaArca = new Cell().setBorder(Border.NO_BORDER).setVerticalAlignment(VerticalAlignment.MIDDLE).setPaddingLeft(10f);
            celdaArca.add(new Paragraph("ARCA Comprobante Autorizado").setFont(negrita).setFontSize(10f).setFontColor(COLOR_PRIMARIO).setMarginBottom(3f));
            celdaArca.add(new Paragraph("Esta Administración Federal no se responsabiliza por los datos ingresados en el detalle de la operación.")
                    .setFont(regular).setFontSize(7.5f).setFontColor(COLOR_GRIS_TEXTO));
            pie.addCell(celdaArca);

            Cell celdaCae = new Cell().setBorder(Border.NO_BORDER).setVerticalAlignment(VerticalAlignment.MIDDLE).setTextAlignment(TextAlignment.RIGHT);
            celdaCae.add(new Paragraph("CAE N°: " + factura.getCae()).setFont(negrita).setFontSize(9.5f).setFontColor(COLOR_PRIMARIO)
                    .setTextAlignment(TextAlignment.RIGHT).setMarginBottom(4f));
            String vtoCae = factura.getCaeFechaVencimiento() != null ? formatearFecha(factura.getCaeFechaVencimiento()) : "—";
            celdaCae.add(new Paragraph("Fecha de Vto. de CAE: " + vtoCae).setFont(negrita).setFontSize(9f).setFontColor(COLOR_PRIMARIO)
                    .setTextAlignment(TextAlignment.RIGHT));
            pie.addCell(celdaCae);
        } else {
            Cell celdaSinCae = new Cell(1, 3).setBorder(new SolidBorder(COLOR_BORDE, 0.8f)).setBackgroundColor(COLOR_FONDO_SUAVE)
                    .setPadding(10f).setTextAlignment(TextAlignment.CENTER);
            celdaSinCae.add(new Paragraph("COMPROBANTE PROVISORIO — SIN AUTORIZACIÓN ELECTRÓNICA (CAE)")
                    .setFont(negrita).setFontSize(9.5f).setFontColor(COLOR_GRIS_TEXTO));
            celdaSinCae.add(new Paragraph("Documento generado únicamente con fines informativos. Informar a ARCA para obtener validez fiscal y Código QR.")
                    .setFont(regular).setFontSize(8f).setFontColor(COLOR_GRIS_TEXTO));
            pie.addCell(celdaSinCae);
        }
        document.add(pie);
    }

    private void estamparNumeracionPaginas(Document document, PdfDocument pdf, PdfFont regular) {
        byte[] logoBytes = cargarLogoPdf();
        int totalPaginas = pdf.getNumberOfPages();
        for (int i = 1; i <= totalPaginas; i++) {
            PdfPage page = pdf.getPage(i);
            Rectangle pageSize = page.getPageSize();
            if (logoBytes != null) {
                try {
                    Image logoImg = new Image(ImageDataFactory.create(logoBytes))
                            .setHeight(11f)
                            .setFixedPosition(i, 28f, 15f);
                    document.add(logoImg);
                } catch (Exception ignored) {
                    // Si falla la carga del recurso visual, no bloquea el PDF fiscal
                }
                Paragraph marcaTexto = new Paragraph("Emitido con Facturitas")
                        .setFont(regular).setFontSize(7.5f).setFontColor(COLOR_GRIS_TEXTO);
                document.showTextAligned(marcaTexto, 43f, 16f, i, TextAlignment.LEFT, VerticalAlignment.BOTTOM, 0);
            }
            Paragraph pagTexto = new Paragraph("Pág. " + i + "/" + totalPaginas)
                    .setFont(regular).setFontSize(8f).setFontColor(COLOR_GRIS_TEXTO);
            document.showTextAligned(pagTexto, pageSize.getWidth() - 28f, 16f, i, TextAlignment.RIGHT, VerticalAlignment.BOTTOM, 0);
        }
    }

    private byte[] cargarLogoPdf() {
        try (var is = getClass().getResourceAsStream("/brand/facturitas-symbol-132520.png")) {
            return is != null ? is.readAllBytes() : null;
        } catch (IOException ex) {
            return null;
        }
    }

    public String construirUrlQrArca(FacturaVenta factura) {
        return URL_QR_AFIP + Base64.getEncoder().encodeToString(construirJsonQrArca(factura).getBytes(StandardCharsets.UTF_8));
    }

    public String construirJsonQrArca(FacturaVenta factura) {
        String fecha = factura.getFechaEmision() != null
                ? new SimpleDateFormat("yyyy-MM-dd").format(factura.getFechaEmision())
                : new SimpleDateFormat("yyyy-MM-dd").format(new Date());
        ConfiguracionEmisor cfg = obtenerConfig();
        long cuitEmisor = extraerCuitNumerico(cfg.getCuit());
        int ptoVta = factura.getPuntoVenta() != null ? factura.getPuntoVenta().getNumero() : 1;
        int tipoCmp = factura.getTipoComprobante() != null ? factura.getTipoComprobante().getCodigoAfip() : 11;
        long nroCmp = factura.getNumero() != null ? factura.getNumero() : 0L;
        BigDecimal totalFactura = factura.getImporteTotal() != null ? factura.getImporteTotal() : BigDecimal.ZERO;
        String importe = String.format(Locale.US, "%.2f", totalFactura);

        int tipoDocRec = 99;
        long nroDocRec = 0L;
        Cliente cliente = factura.getCliente();
        if (cliente != null && cliente.getCuitCuil() != null && !cliente.getCuitCuil().isBlank()) {
            String docLimpio = cliente.getCuitCuil().replaceAll("\\D", "");
            if (!docLimpio.isEmpty() && docLimpio.length() <= 18) {
                nroDocRec = Long.parseLong(docLimpio);
                tipoDocRec = docLimpio.length() == 11 ? 80 : 96;
            }
        }
        String caeStr = factura.getCae() != null ? factura.getCae().replaceAll("\\D", "") : "";
        long codAutNum = 0L;
        if (!caeStr.isEmpty() && caeStr.length() <= 18) {
            try {
                codAutNum = Long.parseLong(caeStr);
            } catch (NumberFormatException ignored) {
                codAutNum = 0L;
            }
        }

        return String.format(Locale.US,
                "{\"ver\":1,\"fecha\":\"%s\",\"cuit\":%d,\"ptoVta\":%d,\"tipoCmp\":%d,"
                        + "\"nroCmp\":%d,\"importe\":%s,\"moneda\":\"PES\",\"ctz\":1,"
                        + "\"tipoDocRec\":%d,\"nroDocRec\":%d,\"tipoCodAut\":\"E\",\"codAut\":%d}",
                fecha, cuitEmisor, ptoVta, tipoCmp, nroCmp, importe, tipoDocRec, nroDocRec, codAutNum);
    }

    private String construirNombreArchivo(FacturaVenta factura) {
        TipoComprobante tc = factura.getTipoComprobante() != null ? factura.getTipoComprobante() : TipoComprobante.FACTURA_C;
        String prefijo = tc.isNotaCredito() ? "nota_credito_" : (tc.isNotaDebito() ? "nota_debito_" : "factura_");
        if (factura.getNumero() != null) {
            int ptoVta = factura.getPuntoVenta() != null ? factura.getPuntoVenta().getNumero() : 1;
            return prefijo + FormatoComprobante.formatearNumeroComprobante(ptoVta, factura.getNumero()) + ".pdf";
        }
        long id = factura.getId() != null ? factura.getId() : 0L;
        return prefijo + "borrador_" + id + ".pdf";
    }

    private long extraerCuitNumerico(String cuitStr) {
        if (cuitStr != null) {
            String digits = cuitStr.replaceAll("\\D", "");
            if (!digits.isEmpty() && digits.length() <= 18) {
                try {
                    return Long.parseLong(digits);
                } catch (NumberFormatException ignored) {
                    // fallback abajo
                }
            }
        }
        return arcaCuitFallback != null ? arcaCuitFallback : 0L;
    }

    private static String formatearCondicionIvaEmisor(String raw) {
        if (raw == null || raw.isBlank()) return "Responsable Monotributo";
        return switch (raw.trim().toUpperCase()) {
            case "RESPONSABLE_INSCRIPTO" -> "IVA Responsable Inscripto";
            case "EXENTO" -> "IVA Sujeto Exento";
            case "MONOTRIBUTO" -> "Responsable Monotributo";
            default -> raw;
        };
    }

    private static String formatearCuitLong(Long cuitValor) {
        if (cuitValor == null || cuitValor <= 0) return "No configurado";
        String raw = String.format("%011d", cuitValor);
        return raw.length() == 11 ? raw.substring(0, 2) + "-" + raw.substring(2, 10) + "-" + raw.substring(10) : raw;
    }

    private static String formatearDomicilioCliente(Cliente cliente) {
        if (cliente == null || cliente.getDomicilio() == null) return "—";
        Domicilio dom = cliente.getDomicilio();
        String calle = dom.getNombreCalle() != null ? dom.getNombreCalle().trim() : "";
        String numero = dom.getNumeroCalle() != null ? dom.getNumeroCalle().trim() : "";
        String combinado = (calle + " " + numero).trim();
        return combinado.isEmpty() ? "—" : combinado;
    }

    private static Paragraph lineaDato(String etiqueta, String valor, PdfFont negrita, PdfFont regular, float size) {
        return new Paragraph()
                .add(new Text(etiqueta).setFont(negrita).setFontSize(size).setFontColor(COLOR_PRIMARIO))
                .add(new Text(valor != null ? valor : "—").setFont(regular).setFontSize(size).setFontColor(COLOR_GRIS_TEXTO))
                .setMarginBottom(2.5f);
    }

    private static Cell celdaHeaderTabla(String texto, PdfFont negrita, TextAlignment align) {
        return new Cell().add(new Paragraph(texto).setFont(negrita).setFontSize(8.5f).setFontColor(ColorConstants.WHITE))
                .setBackgroundColor(COLOR_PRIMARIO).setBorder(Border.NO_BORDER).setPadding(6f)
                .setTextAlignment(align).setVerticalAlignment(VerticalAlignment.MIDDLE);
    }

    private static Cell celdaDetalle(String texto, PdfFont font, TextAlignment align, DeviceRgb fondo) {
        Cell cell = new Cell().add(new Paragraph(texto != null ? texto : "—").setFont(font).setFontSize(8.5f).setFontColor(COLOR_PRIMARIO))
                .setBorder(Border.NO_BORDER).setBorderBottom(new SolidBorder(COLOR_BORDE, 0.5f))
                .setPaddingTop(5f).setPaddingBottom(5f).setPaddingLeft(6f).setPaddingRight(6f)
                .setTextAlignment(align).setVerticalAlignment(VerticalAlignment.MIDDLE);
        if (fondo != null) cell.setBackgroundColor(fondo);
        return cell;
    }

    private static Cell celdaTotalLabel(String texto, PdfFont font, float size) {
        return new Cell().add(new Paragraph(texto).setFont(font).setFontSize(size).setFontColor(COLOR_PRIMARIO))
                .setBorder(Border.NO_BORDER).setPadding(2f).setTextAlignment(TextAlignment.LEFT);
    }

    private static Cell celdaTotalValor(String texto, PdfFont font, float size) {
        return new Cell().add(new Paragraph(texto).setFont(font).setFontSize(size).setFontColor(COLOR_PRIMARIO))
                .setBorder(Border.NO_BORDER).setPadding(2f).setTextAlignment(TextAlignment.RIGHT);
    }

    private static String formatearFecha(Date fecha) {
        return fecha == null ? "—" : new SimpleDateFormat("dd/MM/yyyy").format(fecha);
    }

    private static String formatearCantidad(double cantidad) {
        return cantidad == Math.floor(cantidad)
                ? String.format(Locale.forLanguageTag("es-AR"), "%.0f", cantidad)
                : String.format(Locale.forLanguageTag("es-AR"), "%.2f", cantidad);
    }

    private static String formatearMoneda(String simbolo, BigDecimal monto) {
        return simbolo + " " + String.format(Locale.forLanguageTag("es-AR"), "%,.2f", monto != null ? monto : BigDecimal.ZERO);
    }
}
