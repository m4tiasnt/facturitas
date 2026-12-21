package com.facturaarca.controllers;

import com.facturaarca.dto.ComprobantePublicoDTO;
import com.facturaarca.dto.PresupuestoPublicoDTO;
import com.facturaarca.dto.ResponderPresupuestoPublicoRequestDTO;
import com.facturaarca.services.EnlacePublicoService;
import com.facturaarca.services.FacturaPdfService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;

@RestController
@RequestMapping("/api/public")
@RequiredArgsConstructor
@Tag(name = "Enlaces Públicos", description = "Acceso solo-lectura por token opaco a presupuestos y comprobantes compartidos (sin login)")
public class PublicDocumentoRestController {

    private final EnlacePublicoService enlacePublicoService;

    @GetMapping("/presupuestos/{token}")
    @Operation(summary = "Obtiene la vista pública de un presupuesto mediante su token compartible")
    public PresupuestoPublicoDTO obtenerPresupuesto(@PathVariable String token) {
        return enlacePublicoService.obtenerPresupuestoPublico(token);
    }

    @GetMapping("/presupuestos/{token}/pdf")
    @Operation(summary = "Descarga el PDF de un presupuesto compartido públicamente")
    public ResponseEntity<byte[]> descargarPdfPresupuesto(@PathVariable String token) throws IOException {
        FacturaPdfService.PdfComprobante pdf = enlacePublicoService.descargarPdfPresupuestoPublico(token);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + pdf.filename() + "\"")
                .contentType(MediaType.APPLICATION_PDF)
                .contentLength(pdf.bytes().length)
                .body(pdf.bytes());
    }

    @PostMapping("/presupuestos/{token}/responder")
    @Operation(summary = "Permite al cliente aceptar o rechazar un presupuesto desde su enlace público")
    public ResponseEntity<PresupuestoPublicoDTO> responderPresupuesto(
            @PathVariable String token,
            @Valid @RequestBody ResponderPresupuestoPublicoRequestDTO request) {
        return ResponseEntity.ok(enlacePublicoService.responderPresupuestoPublico(token, request));
    }

    @GetMapping("/comprobantes/{token}")
    @Operation(summary = "Obtiene la vista pública de un comprobante fiscal autorizado mediante su token compartible")
    public ComprobantePublicoDTO obtenerComprobante(@PathVariable String token) {
        return enlacePublicoService.obtenerComprobantePublico(token);
    }

    @GetMapping("/comprobantes/{token}/pdf")
    @Operation(summary = "Descarga el PDF oficial A4 de un comprobante autorizado compartido públicamente")
    public ResponseEntity<byte[]> descargarPdfComprobante(@PathVariable String token) throws IOException {
        FacturaPdfService.PdfComprobante pdf = enlacePublicoService.descargarPdfComprobantePublico(token);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + pdf.filename() + "\"")
                .contentType(MediaType.APPLICATION_PDF)
                .contentLength(pdf.bytes().length)
                .body(pdf.bytes());
    }
}
