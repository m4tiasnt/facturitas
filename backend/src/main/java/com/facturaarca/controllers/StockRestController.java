package com.facturaarca.controllers;

import com.facturaarca.dto.AjusteStockRequestDTO;
import com.facturaarca.dto.MovimientoStockDTO;
import com.facturaarca.dto.RespuestaPaginadaDTO;
import com.facturaarca.services.StockService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/stock")
@RequiredArgsConstructor
@Tag(name = "Stock e Inventario", description = "Movimientos, ingresos, egresos y ajustes de stock")
public class StockRestController {

    private final StockService stockService;

    @GetMapping("/movimientos")
    @Operation(summary = "Lista movimientos de stock paginados (opcionalmente filtrados por artículo)")
    public RespuestaPaginadaDTO<MovimientoStockDTO> listarMovimientos(
            @RequestParam(required = false) Long articuloId,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "20") int tamanio) {
        return stockService.listarMovimientos(articuloId, pagina, tamanio);
    }

    @PostMapping("/movimientos")
    @Operation(summary = "Registra un ingreso, egreso o ajuste manual de stock")
    public ResponseEntity<MovimientoStockDTO> registrarMovimiento(@Valid @RequestBody AjusteStockRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(stockService.registrarMovimientoManual(request));
    }
}
