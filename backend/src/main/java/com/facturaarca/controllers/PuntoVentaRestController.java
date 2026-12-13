package com.facturaarca.controllers;

import com.facturaarca.dto.PuntoVentaDTO;
import com.facturaarca.dto.PuntoVentaRequestDTO;
import com.facturaarca.services.PuntoVentaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/puntos-venta")
@RequiredArgsConstructor
@Tag(name = "Puntos de Venta", description = "Consulta y gestión ABM de puntos de venta (escritura solo ADMIN)")
public class PuntoVentaRestController {

    private final PuntoVentaService puntoVentaService;

    @GetMapping
    @Operation(summary = "Lista los puntos de venta (por defecto solo activos; opcional incluirInactivos=true)")
    public List<PuntoVentaDTO> listar(@RequestParam(defaultValue = "false") boolean incluirInactivos) {
        return puntoVentaService.listar(incluirInactivos);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Crea un nuevo punto de venta (solo ADMIN)")
    public ResponseEntity<PuntoVentaDTO> crear(@Valid @RequestBody PuntoVentaRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(puntoVentaService.crear(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Actualiza un punto de venta existente (solo ADMIN)")
    public ResponseEntity<PuntoVentaDTO> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody PuntoVentaRequestDTO request) {
        return ResponseEntity.ok(puntoVentaService.actualizar(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Da de baja lógica a un punto de venta (solo ADMIN)")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        puntoVentaService.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/restaurar")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Restaura un punto de venta dado de baja (solo ADMIN)")
    public ResponseEntity<PuntoVentaDTO> restaurar(@PathVariable Long id) {
        return ResponseEntity.ok(puntoVentaService.restaurar(id));
    }
}
