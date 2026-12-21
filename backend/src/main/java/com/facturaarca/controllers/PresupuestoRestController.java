package com.facturaarca.controllers;

import com.facturaarca.dto.EnlacePublicoDTO;
import com.facturaarca.dto.FacturaVentaDTO;
import com.facturaarca.dto.PresupuestoDTO;
import com.facturaarca.dto.PresupuestoRequestDTO;
import com.facturaarca.dto.RespuestaPaginadaDTO;
import com.facturaarca.enums.EstadoPresupuesto;
import com.facturaarca.services.EnlacePublicoService;
import com.facturaarca.services.FacturaPdfService;
import com.facturaarca.services.PresupuestoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api/presupuestos")
@RequiredArgsConstructor
@Tag(name = "Presupuestos", description = "Gestión de cotizaciones y conversión en 1 clic a comprobante fiscal")
public class PresupuestoRestController {

    private final PresupuestoService presupuestoService;
    private final FacturaPdfService facturaPdfService;
    private final EnlacePublicoService enlacePublicoService;

    @GetMapping
    @Operation(summary = "Lista presupuestos paginados con filtros")
    public RespuestaPaginadaDTO<PresupuestoDTO> listar(
            @RequestParam(required = false) EstadoPresupuesto estado,
            @RequestParam(required = false) Long clienteId,
            @RequestParam(required = false, defaultValue = "") String busqueda,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "20") int tamanio) {
        return presupuestoService.listar(estado, clienteId, busqueda, pagina, tamanio);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtiene detalle completo de un presupuesto")
    public PresupuestoDTO obtenerDetalle(@PathVariable Long id) {
        return presupuestoService.obtenerDetalle(id);
    }

    @GetMapping("/{id}/pdf")
    @Operation(summary = "Descarga el presupuesto en PDF A4 (no fiscal)")
    public ResponseEntity<byte[]> descargarPdf(@PathVariable Long id) throws IOException {
        FacturaPdfService.PdfComprobante pdf = facturaPdfService.generarPresupuestoPdf(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + pdf.filename() + "\"")
                .contentType(MediaType.APPLICATION_PDF)
                .contentLength(pdf.bytes().length)
                .body(pdf.bytes());
    }

    @PostMapping
    @Operation(summary = "Crea un nuevo presupuesto")
    public ResponseEntity<PresupuestoDTO> crear(@Valid @RequestBody PresupuestoRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(presupuestoService.crear(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualiza un presupuesto no facturado")
    public ResponseEntity<PresupuestoDTO> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody PresupuestoRequestDTO request) {
        return ResponseEntity.ok(presupuestoService.actualizar(id, request));
    }

    @PatchMapping("/{id}/estado")
    @Operation(summary = "Cambia el estado de un presupuesto (BORRADOR, ENVIADO, ACEPTADO, RECHAZADO, VENCIDO)")
    public ResponseEntity<PresupuestoDTO> cambiarEstado(
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, String> body) {
        String raw = body != null ? body.get("estado") : null;
        if (raw == null || raw.isBlank()) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Indicá un estado válido para el presupuesto");
        }
        EstadoPresupuesto estado;
        try {
            estado = EstadoPresupuesto.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Estado de presupuesto inválido: " + raw);
        }
        return ResponseEntity.ok(presupuestoService.cambiarEstado(id, estado));
    }

    @PostMapping("/{id}/convertir-factura")
    @Operation(summary = "Convierte un presupuesto en un borrador de factura listo para autorizar ante ARCA")
    public ResponseEntity<FacturaVentaDTO> convertirAFactura(@PathVariable Long id) {
        return ResponseEntity.status(HttpStatus.CREATED).body(presupuestoService.convertirAFactura(id));
    }

    @PostMapping("/{id}/enlace-publico")
    @Operation(summary = "Obtiene o genera el enlace público compartible del presupuesto")
    public ResponseEntity<EnlacePublicoDTO> generarEnlacePublico(
            @PathVariable Long id,
            @RequestParam(defaultValue = "false") boolean regenerar) {
        return ResponseEntity.ok(enlacePublicoService.obtenerOGenerarEnlacePresupuesto(id, regenerar));
    }

    @DeleteMapping("/{id}/enlace-publico")
    @Operation(summary = "Revoca el enlace público compartible del presupuesto")
    public ResponseEntity<Void> revocarEnlacePublico(@PathVariable Long id) {
        enlacePublicoService.revocarEnlacePresupuesto(id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Elimina lógicamente un presupuesto no facturado")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        presupuestoService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
