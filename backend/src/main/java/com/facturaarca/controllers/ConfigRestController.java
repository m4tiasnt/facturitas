package com.facturaarca.controllers;

import com.facturaarca.dto.ConfigSistemaDTO;
import com.facturaarca.dto.ConfiguracionEmisorDTO;
import com.facturaarca.dto.ConfiguracionEmisorRequestDTO;
import com.facturaarca.services.ConfiguracionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/config")
@RequiredArgsConstructor
@Tag(name = "Configuración del Sistema", description = "Estado público mínimo del sistema y configuración fiscal del emisor")
public class ConfigRestController {

    private final ConfiguracionService configuracionService;

    /**
     * Endpoint público sin PII del contribuyente (no expone Razón Social ni CUIT antes de autenticarse).
     */
    @GetMapping("/sistema")
    @Operation(summary = "Devuelve el modo ARCA activo y si el entorno demo está habilitado, sin exponer datos privados")
    public ResponseEntity<ConfigSistemaDTO> obtenerConfigSistema() {
        String nombreFantasia = "Facturitas";
        var entidad = configuracionService.obtenerEntidad();
        if (entidad != null && entidad.getNombreFantasia() != null && !entidad.getNombreFantasia().isBlank()) {
            nombreFantasia = entidad.getNombreFantasia().trim();
        }
        ConfigSistemaDTO dto = ConfigSistemaDTO.builder()
                .modoArca(configuracionService.getModoArca())
                .modoDemo(configuracionService.isModoDemo())
                .emisor(ConfigSistemaDTO.EmisorDTO.builder()
                        .nombreFantasia(nombreFantasia)
                        .build())
                .build();
        return ResponseEntity.ok(dto);
    }

    @GetMapping("/emisor")
    @Operation(summary = "Devuelve los datos fiscales y parámetros de Monotributo / defaults del emisor (autenticado)")
    public ResponseEntity<ConfiguracionEmisorDTO> obtenerConfiguracionEmisor() {
        return ResponseEntity.ok(configuracionService.obtenerConfiguracionEmisor());
    }

    @PutMapping("/emisor")
    @Operation(summary = "Actualiza los datos fiscales, categoría de Monotributo y defaults del emisor (solo ADMIN)")
    public ResponseEntity<ConfiguracionEmisorDTO> actualizarConfiguracionEmisor(
            @Valid @RequestBody ConfiguracionEmisorRequestDTO request) {
        return ResponseEntity.ok(configuracionService.actualizar(request));
    }
}
