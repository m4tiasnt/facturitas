package com.facturaarca.controllers;

import com.facturaarca.dto.DashboardResumenDTO;
import com.facturaarca.services.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
@Tag(name = "Dashboard", description = "KPIs, evolución mensual y métricas generales de facturación")
public class DashboardRestController {

    private final DashboardService dashboardService;

    @GetMapping("/resumen")
    @Operation(summary = "Obtiene KPIs, facturación mensual de los últimos 6 meses, top clientes y últimas facturas")
    public ResponseEntity<DashboardResumenDTO> obtenerResumen() {
        return ResponseEntity.ok(dashboardService.obtenerResumen());
    }
}
