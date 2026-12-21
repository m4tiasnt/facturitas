package com.facturaarca.controllers;

import com.facturaarca.dto.AuditoriaEventoDTO;
import com.facturaarca.dto.RespuestaPaginadaDTO;
import com.facturaarca.services.AuditoriaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/auditoria")
@RequiredArgsConstructor
@Tag(name = "Auditoría", description = "Registro de actividad, trazabilidad y control interno")
public class AuditoriaRestController {

    private final AuditoriaService auditoriaService;

    @GetMapping
    @Operation(summary = "Consultar registro de actividad con filtros")
    public ResponseEntity<RespuestaPaginadaDTO<AuditoriaEventoDTO>> listar(
            @RequestParam(required = false) String modulo,
            @RequestParam(required = false) String accion,
            @RequestParam(required = false) String severidad,
            @RequestParam(required = false) Long usuarioId,
            @RequestParam(required = false) String entidadTipo,
            @RequestParam(required = false) Long entidadId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaDesde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaHasta,
            @RequestParam(required = false) String busqueda,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "25") int tamanio) {
        return ResponseEntity.ok(auditoriaService.buscar(
                modulo, accion, severidad, usuarioId, entidadTipo, entidadId,
                fechaDesde, fechaHasta, busqueda, pagina, tamanio));
    }

    private static final Set<String> ENTIDADES_RESTRINGIDAS = Set.of("USUARIO", "CONFIGURACION_EMISOR");

    @GetMapping("/entidad/{entidadTipo}/{entidadId}")
    @Operation(summary = "Historial cronológico de eventos de una entidad puntual")
    public ResponseEntity<List<AuditoriaEventoDTO>> historialEntidad(
            @PathVariable String entidadTipo,
            @PathVariable Long entidadId,
            Authentication authentication) {
        String tipoNorm = entidadTipo.trim().toUpperCase();
        if (ENTIDADES_RESTRINGIDAS.contains(tipoNorm) && !esAdminOContador(authentication)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "No tenés permisos suficientes para consultar el historial de esta entidad");
        }
        return ResponseEntity.ok(auditoriaService.listarPorEntidad(tipoNorm, entidadId));
    }

    @GetMapping("/export/csv")
    @Operation(summary = "Exportar registro de actividad filtrado a CSV (UTF-8 Excel)")
    public ResponseEntity<byte[]> exportarCsv(
            @RequestParam(required = false) String modulo,
            @RequestParam(required = false) String accion,
            @RequestParam(required = false) String severidad,
            @RequestParam(required = false) Long usuarioId,
            @RequestParam(required = false) String entidadTipo,
            @RequestParam(required = false) Long entidadId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaDesde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaHasta,
            @RequestParam(required = false) String busqueda) {
        byte[] csv = auditoriaService.exportarCsv(
                modulo, accion, severidad, usuarioId, entidadTipo, entidadId, fechaDesde, fechaHasta, busqueda);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"auditoria-facturitas.csv\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(csv);
    }

    private static boolean esAdminOContador(Authentication auth) {
        if (auth == null || auth.getAuthorities() == null) return false;
        return auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()) || "ROLE_CONTADOR".equals(a.getAuthority()));
    }
}
