package com.facturaarca.controllers;

import com.facturaarca.dto.RespuestaPaginadaDTO;
import com.facturaarca.dto.UsuarioCreateRequestDTO;
import com.facturaarca.dto.UsuarioDTO;
import com.facturaarca.dto.UsuarioResetClaveRequestDTO;
import com.facturaarca.dto.UsuarioUpdateRequestDTO;
import com.facturaarca.enums.RolUsuario;
import com.facturaarca.security.CustomUserDetails;
import com.facturaarca.services.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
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
@RequestMapping("/api/usuarios")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Usuarios", description = "Gestión de usuarios y roles del sistema (solo ADMIN)")
public class UsuarioRestController {

    private final UsuarioService usuarioService;

    @GetMapping
    @Operation(summary = "Listado paginado de usuarios con filtros opcionales (nunca devuelve clave)")
    public ResponseEntity<RespuestaPaginadaDTO<UsuarioDTO>> listar(
            @RequestParam(required = false, defaultValue = "") String busqueda,
            @RequestParam(required = false) RolUsuario rol,
            @RequestParam(required = false) Boolean activo,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "El número de página no puede ser negativo") int pagina,
            @RequestParam(defaultValue = "20") @Min(value = 1, message = "El tamaño de página debe ser al menos 1")
            @Max(value = 100, message = "El tamaño de página no puede ser superior a 100") int tamanio) {
        return ResponseEntity.ok(usuarioService.listarPaginado(busqueda, rol, activo, pagina, tamanio));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtiene un usuario por su identificador (sin clave)")
    public ResponseEntity<UsuarioDTO> obtenerPorId(@PathVariable Long id) {
        return ResponseEntity.ok(usuarioService.obtenerPorId(id));
    }

    @PostMapping
    @Operation(summary = "Crea un nuevo usuario con contraseña encriptada en BCrypt")
    public ResponseEntity<UsuarioDTO> crear(@Valid @RequestBody UsuarioCreateRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(usuarioService.crear(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualiza nombre, apellido, email, rol y estado activo (impide auto-desactivación o auto-degradación)")
    public ResponseEntity<UsuarioDTO> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody UsuarioUpdateRequestDTO request,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        Long actorId = currentUser != null ? currentUser.getId() : null;
        return ResponseEntity.ok(usuarioService.actualizar(id, request, actorId));
    }

    @PutMapping("/{id}/clave")
    @Operation(summary = "Restablece la contraseña de un usuario (BCrypt)")
    public ResponseEntity<Void> resetearClave(
            @PathVariable Long id,
            @Valid @RequestBody UsuarioResetClaveRequestDTO request) {
        usuarioService.resetearClave(id, request);
        return ResponseEntity.noContent().build();
    }
}
