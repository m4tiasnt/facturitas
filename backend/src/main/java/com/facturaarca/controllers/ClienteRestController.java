package com.facturaarca.controllers;

import com.facturaarca.dto.ClienteDTO;
import com.facturaarca.dto.ClienteDetalleDTO;
import com.facturaarca.dto.ClienteRequestDTO;
import com.facturaarca.dto.RespuestaPaginadaDTO;
import com.facturaarca.services.ClienteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/clientes")
@RequiredArgsConstructor
@Tag(name = "Clientes", description = "Búsqueda y gestión ABM de clientes")
public class ClienteRestController {

    private final ClienteService clienteService;

    @GetMapping("/buscar")
    @Operation(summary = "Búsqueda paginada de clientes activos para el selector de facturación")
    public ResponseEntity<RespuestaPaginadaDTO<ClienteDTO>> listarClientes(
            @RequestParam(required = false, defaultValue = "") String cuit,
            @RequestParam(required = false, defaultValue = "") String razonSocial,
            @PageableDefault(page = 0, size = 10, sort = "denominacion") Pageable pageable) {
        return ResponseEntity.ok(clienteService.buscarClientes(cuit, razonSocial, pageable));
    }

    @GetMapping
    @Operation(summary = "Listado paginado de clientes para gestión con detalle completo")
    public ResponseEntity<RespuestaPaginadaDTO<ClienteDetalleDTO>> listarGestion(
            @RequestParam(required = false, defaultValue = "") String busqueda,
            @RequestParam(defaultValue = "false") boolean incluirInactivos,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "El número de página no puede ser negativo") int pagina,
            @RequestParam(defaultValue = "20") @Min(value = 1, message = "El tamaño de página debe ser al menos 1")
            @Max(value = 100, message = "El tamaño de página no puede ser superior a 100") int tamanio) {
        return ResponseEntity.ok(clienteService.listarGestion(busqueda, incluirInactivos, pagina, tamanio));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtiene el detalle completo de un cliente incluyendo contacto, domicilio y condición de IVA")
    public ResponseEntity<ClienteDetalleDTO> obtenerDetalle(@PathVariable Long id) {
        return ResponseEntity.ok(clienteService.obtenerDetalle(id));
    }

    @PostMapping
    @Operation(summary = "Crea un nuevo cliente con su contacto, domicilio y condición de IVA opcional")
    public ResponseEntity<ClienteDetalleDTO> crear(@Valid @RequestBody ClienteRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(clienteService.crear(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualiza los datos de un cliente activo")
    public ResponseEntity<ClienteDetalleDTO> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody ClienteRequestDTO request) {
        return ResponseEntity.ok(clienteService.actualizar(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Da de baja lógica a un cliente")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        clienteService.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/restaurar")
    @Operation(summary = "Restaura un cliente dado de baja")
    public ResponseEntity<ClienteDetalleDTO> restaurar(@PathVariable Long id) {
        return ResponseEntity.ok(clienteService.restaurar(id));
    }
}
