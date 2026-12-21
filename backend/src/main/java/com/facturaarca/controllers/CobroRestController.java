package com.facturaarca.controllers;

import com.facturaarca.dto.CobroDTO;
import com.facturaarca.dto.CobroRequestDTO;
import com.facturaarca.dto.CuentaCorrienteClienteDTO;
import com.facturaarca.dto.RespuestaPaginadaDTO;
import com.facturaarca.services.CobroService;
import com.facturaarca.services.FacturaPdfService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/cobros")
@RequiredArgsConstructor
@Tag(name = "Cobros y Cuenta Corriente", description = "Registro de pagos parciales/totales y estado de cuenta por cliente")
public class CobroRestController {

    private final CobroService cobroService;

    @Autowired(required = false)
    private FacturaPdfService facturaPdfService;

    @GetMapping
    @Operation(summary = "Lista cobros registrados paginados (opcionalmente filtrados por cliente)")
    public RespuestaPaginadaDTO<CobroDTO> listarCobros(
            @RequestParam(required = false) Long clienteId,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "20") int tamanio) {
        return cobroService.listarCobros(clienteId, pagina, tamanio);
    }

    @GetMapping("/factura/{facturaId}")
    @Operation(summary = "Lista los cobros aplicados a un comprobante específico")
    public List<CobroDTO> listarPorFactura(@PathVariable Long facturaId) {
        return cobroService.listarPorFactura(facturaId);
    }

    @PostMapping
    @Operation(summary = "Registra un cobro total o parcial sobre una factura autorizada")
    public ResponseEntity<CobroDTO> registrarCobro(@Valid @RequestBody CobroRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(cobroService.registrarCobro(request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Anula un cobro y recalcula el saldo del comprobante")
    public ResponseEntity<Void> anularCobro(@PathVariable Long id) {
        cobroService.anularCobro(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/cuenta-corriente/{clienteId}")
    @Operation(summary = "Devuelve el resumen y movimientos de cuenta corriente de un cliente")
    public CuentaCorrienteClienteDTO obtenerCuentaCorriente(@PathVariable Long clienteId) {
        return cobroService.obtenerCuentaCorriente(clienteId);
    }

    @GetMapping("/{id}/pdf")
    @Operation(summary = "Descarga el Recibo X en PDF correspondiente a un cobro registrado")
    public ResponseEntity<byte[]> descargarReciboPdf(@PathVariable Long id) throws IOException {
        FacturaPdfService.PdfComprobante pdf = facturaPdfService.generarReciboPdf(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + pdf.filename() + "\"")
                .contentType(MediaType.APPLICATION_PDF)
                .contentLength(pdf.bytes().length)
                .body(pdf.bytes());
    }
}
