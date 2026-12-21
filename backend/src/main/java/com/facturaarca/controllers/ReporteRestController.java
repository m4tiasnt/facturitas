package com.facturaarca.controllers;

import com.facturaarca.dto.LibroIvaVentasDTO;
import com.facturaarca.enums.EstadoCobro;
import com.facturaarca.enums.EstadoFactura;
import com.facturaarca.enums.TipoComprobante;
import com.facturaarca.services.LibroIvaVentasService;
import com.facturaarca.services.ReporteService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@RestController
@RequestMapping("/api/reportes")
public class ReporteRestController {

    private final ReporteService reporteService;

    @Autowired(required = false)
    private LibroIvaVentasService libroIvaVentasService;

    public ReporteRestController(ReporteService reporteService) {
        this.reporteService = reporteService;
    }

    /**
     * Descarga el reporte consolidado de facturas en formato PDF respetando los filtros activos.
     */
    @GetMapping("/facturas/pdf")
    public ResponseEntity<byte[]> descargarReportePdf(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaDesde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaHasta,
            @RequestParam(required = false) EstadoFactura estado,
            @RequestParam(required = false) BigDecimal montoMinimo,
            @RequestParam(required = false) BigDecimal montoMaximo,
            @RequestParam(required = false) Long clienteId,
            @RequestParam(required = false) Long puntoVentaId,
            @RequestParam(required = false) TipoComprobante tipoComprobante,
            @RequestParam(required = false) EstadoCobro estadoCobro,
            @RequestParam(required = false) Long usuarioCargaId,
            @RequestParam(required = false) String busqueda,
            @RequestParam(required = false) Boolean informadaArca) throws IOException {
        byte[] pdfBytes = reporteService.generarReportePdfBytes(
                fechaDesde, fechaHasta, estado, montoMinimo, montoMaximo,
                clienteId, puntoVentaId, tipoComprobante, estadoCobro, usuarioCargaId,
                busqueda, informadaArca);
        String filename = "reporte_facturas_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".pdf";

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.APPLICATION_PDF)
                .contentLength(pdfBytes.length)
                .body(pdfBytes);
    }

    /**
     * Descarga el reporte consolidado de facturas en formato Microsoft Excel (.xlsx) respetando los filtros activos.
     */
    @GetMapping("/facturas/excel")
    public ResponseEntity<byte[]> descargarReporteExcel(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaDesde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaHasta,
            @RequestParam(required = false) EstadoFactura estado,
            @RequestParam(required = false) BigDecimal montoMinimo,
            @RequestParam(required = false) BigDecimal montoMaximo,
            @RequestParam(required = false) Long clienteId,
            @RequestParam(required = false) Long puntoVentaId,
            @RequestParam(required = false) TipoComprobante tipoComprobante,
            @RequestParam(required = false) EstadoCobro estadoCobro,
            @RequestParam(required = false) Long usuarioCargaId,
            @RequestParam(required = false) String busqueda,
            @RequestParam(required = false) Boolean informadaArca) throws IOException {
        byte[] excelBytes = reporteService.generarReporteExcelBytes(
                fechaDesde, fechaHasta, estado, montoMinimo, montoMaximo,
                clienteId, puntoVentaId, tipoComprobante, estadoCobro, usuarioCargaId,
                busqueda, informadaArca);
        String filename = "reporte_facturas_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".xlsx";

        MediaType excelMediaType = MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(excelMediaType)
                .contentLength(excelBytes.length)
                .body(excelBytes);
    }

    @GetMapping("/libro-iva-ventas")
    public ResponseEntity<LibroIvaVentasDTO> obtenerLibroIvaVentas(
            @RequestParam int anio,
            @RequestParam int mes) {
        return ResponseEntity.ok(libroIvaVentasService.calcular(anio, mes));
    }

    @GetMapping("/libro-iva-ventas/excel")
    public ResponseEntity<byte[]> descargarLibroIvaVentasExcel(
            @RequestParam int anio,
            @RequestParam int mes) throws IOException {
        byte[] bytes = libroIvaVentasService.generarExcel(anio, mes);
        String filename = String.format("libro_iva_ventas_%04d_%02d.xlsx", anio, mes);
        MediaType excelMediaType = MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(excelMediaType)
                .contentLength(bytes.length)
                .body(bytes);
    }

    @GetMapping("/libro-iva-ventas/txt")
    public ResponseEntity<byte[]> descargarLibroIvaVentasTxt(
            @RequestParam int anio,
            @RequestParam int mes) {
        byte[] bytes = libroIvaVentasService.generarTxtLibroIvaDigital(anio, mes);
        String filename = String.format("LIBRO_IVA_DIGITAL_VENTAS_CBTE_%04d%02d.txt", anio, mes);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType("text/plain; charset=ISO-8859-1"))
                .contentLength(bytes.length)
                .body(bytes);
    }
}
