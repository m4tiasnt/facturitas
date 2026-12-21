package com.facturaarca.controllers;

import com.facturaarca.dto.ArticuloDetalleDTO;
import com.facturaarca.dto.ArticuloPrecioDTO;
import com.facturaarca.dto.ArticuloRequestDTO;
import com.facturaarca.dto.ListaPrecioArticuloDTO;
import com.facturaarca.dto.RespuestaPaginadaDTO;
import com.facturaarca.services.ArticuloService;
import com.facturaarca.services.CatalogoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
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

import java.util.List;

@Validated
@RestController
@RequestMapping("/api/articulos")
@RequiredArgsConstructor
@Tag(name = "Artículos", description = "Búsqueda en facturación y gestión ABM de artículos y precios")
public class ArticuloRestController {

    private final CatalogoService catalogoService;
    private final ArticuloService articuloService;

    /**
     * Búsqueda paginada de artículos con precio dentro de la lista indicada.
     */
    @GetMapping("/buscar")
    @Operation(summary = "Búsqueda paginada de artículos con precio dentro de la lista indicada (formulario de factura)")
    public ResponseEntity<RespuestaPaginadaDTO<ArticuloPrecioDTO>> buscarArticulosPaginados(
            @RequestParam Long listaPrecioId,
            @RequestParam(required = false, defaultValue = "") String codigo,
            @RequestParam(required = false, defaultValue = "") String termino,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "El número de página no puede ser negativo") int page,
            @RequestParam(defaultValue = "5") @Min(value = 1, message = "El tamaño de página debe ser al menos 1")
            @Max(value = 100, message = "El tamaño de página no puede ser superior a 100") int size) {
        return ResponseEntity.ok(
                catalogoService.buscarArticulosPaginados(listaPrecioId, codigo, termino, page, size));
    }

    /**
     * Listas de precios disponibles para un artículo.
     */
    @GetMapping("/{id}/listas-precio")
    @Operation(summary = "Obtiene las listas de precios vigentes para un artículo")
    public List<ListaPrecioArticuloDTO> listasPrecio(@PathVariable Long id) {
        return catalogoService.obtenerListasPrecioDeArticulo(id);
    }

    @GetMapping("/gestion")
    @Operation(summary = "Listado paginado de artículos para gestión con filtros, stock y precios por lista")
    public ResponseEntity<RespuestaPaginadaDTO<ArticuloDetalleDTO>> listarGestion(
            @RequestParam(required = false, defaultValue = "") String busqueda,
            @RequestParam(required = false) Long rubroId,
            @RequestParam(required = false) Long marcaId,
            @RequestParam(defaultValue = "false") boolean soloStockBajo,
            @RequestParam(defaultValue = "false") boolean incluirInactivos,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "El número de página no puede ser negativo") int pagina,
            @RequestParam(defaultValue = "20") @Min(value = 1, message = "El tamaño de página debe ser al menos 1")
            @Max(value = 100, message = "El tamaño de página no puede ser superior a 100") int tamanio) {
        return ResponseEntity.ok(
                articuloService.listarGestion(busqueda, rubroId, marcaId, soloStockBajo, incluirInactivos, pagina, tamanio));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtiene el detalle completo de un artículo con sus precios")
    public ResponseEntity<ArticuloDetalleDTO> obtenerDetalle(@PathVariable Long id) {
        return ResponseEntity.ok(articuloService.obtenerDetalle(id));
    }

    @PostMapping
    @Operation(summary = "Crea un nuevo artículo y sus precios iniciales en listas de precios")
    public ResponseEntity<ArticuloDetalleDTO> crear(@Valid @RequestBody ArticuloRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(articuloService.crear(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualiza un artículo y sincroniza sus precios por lista")
    public ResponseEntity<ArticuloDetalleDTO> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody ArticuloRequestDTO request) {
        return ResponseEntity.ok(articuloService.actualizar(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Da de baja lógica a un artículo")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        articuloService.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/restaurar")
    @Operation(summary = "Restaura un artículo dado de baja")
    public ResponseEntity<ArticuloDetalleDTO> restaurar(@PathVariable Long id) {
        return ResponseEntity.ok(articuloService.restaurar(id));
    }
}
