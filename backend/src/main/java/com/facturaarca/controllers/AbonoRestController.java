package com.facturaarca.controllers;

import com.facturaarca.dto.AbonoMensualDTO;
import com.facturaarca.dto.AbonoMensualRequestDTO;
import com.facturaarca.services.AbonoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/abonos")
@RequiredArgsConstructor
@Tag(name = "Abonos mensuales", description = "Facturación recurrente y generación en lote de borradores")
public class AbonoRestController {

    private final AbonoService abonoService;

    @GetMapping
    @Operation(summary = "Lista todos los abonos recurrentes activos y pausados")
    public List<AbonoMensualDTO> listar() {
        return abonoService.listar();
    }

    @PostMapping
    @Operation(summary = "Crea un nuevo abono recurrente")
    public ResponseEntity<AbonoMensualDTO> crear(@Valid @RequestBody AbonoMensualRequestDTO req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(abonoService.crear(req));
    }

    @PostMapping("/desde-factura/{facturaId}")
    @Operation(summary = "Crea un abono mensual a partir de un comprobante existente")
    public ResponseEntity<AbonoMensualDTO> crearDesdeFactura(
            @PathVariable Long facturaId,
            @RequestBody(required = false) Map<String, Object> body) {
        String nombre = body != null && body.get("nombre") != null ? String.valueOf(body.get("nombre")) : null;
        Integer dia = null;
        if (body != null && body.get("diaEmision") instanceof Number n) {
            dia = n.intValue();
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(abonoService.crearDesdeFactura(facturaId, nombre, dia));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualiza un abono recurrente")
    public AbonoMensualDTO actualizar(@PathVariable Long id, @Valid @RequestBody AbonoMensualRequestDTO req) {
        return abonoService.actualizar(id, req);
    }

    @PatchMapping("/{id}/activo")
    @Operation(summary = "Pausa o reactiva un abono recurrente")
    public AbonoMensualDTO cambiarActivo(@PathVariable Long id, @RequestBody Map<String, Boolean> body) {
        boolean activo = Boolean.TRUE.equals(body.get("activo"));
        return abonoService.cambiarActivo(id, activo);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Da de baja lógica un abono recurrente")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        abonoService.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/generar-pendientes")
    @Operation(summary = "Genera los borradores de comprobante para los abonos pendientes del mes actual")
    public ResponseEntity<Map<String, Object>> generarPendientes(@RequestBody(required = false) Map<String, List<Long>> body) {
        List<Long> ids = body != null ? body.get("abonoIds") : null;
        return ResponseEntity.status(HttpStatus.CREATED).body(abonoService.generarBorradoresPendientes(ids));
    }
}
