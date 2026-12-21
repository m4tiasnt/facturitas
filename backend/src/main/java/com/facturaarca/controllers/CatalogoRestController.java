package com.facturaarca.controllers;

import com.facturaarca.dto.ActualizacionMasivaPreciosRequestDTO;
import com.facturaarca.dto.ActualizacionMasivaPreciosResponseDTO;
import com.facturaarca.dto.ArticuloPrecioDTO;
import com.facturaarca.dto.CondicionIvaDTO;
import com.facturaarca.dto.ListaPrecioDTO;
import com.facturaarca.dto.ListaPrecioRequestDTO;
import com.facturaarca.dto.MarcaDTO;
import com.facturaarca.dto.MarcaRequestDTO;
import com.facturaarca.dto.RubroDTO;
import com.facturaarca.dto.RubroRequestDTO;
import com.facturaarca.dto.TipoMonedaDTO;
import com.facturaarca.services.CatalogoService;
import com.facturaarca.services.ListaPrecioMasivaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Catálogos", description = "Listas de precios, actualización masiva, rubros, marcas, IVA y monedas")
public class CatalogoRestController {

    private final CatalogoService catalogoService;
    private final ListaPrecioMasivaService listaPrecioMasivaService;

    @GetMapping("/listas-precio")
    @Operation(summary = "Lista las listas de precios activas")
    public List<ListaPrecioDTO> listasPrecio() {
        return catalogoService.listarListasPrecio();
    }

    @PostMapping("/listas-precio")
    @Operation(summary = "Crea una nueva lista de precios")
    public ResponseEntity<ListaPrecioDTO> crearListaPrecio(@Valid @RequestBody ListaPrecioRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(catalogoService.crearListaPrecio(request));
    }

    @PutMapping("/listas-precio/{id}")
    @Operation(summary = "Actualiza una lista de precios")
    public ResponseEntity<ListaPrecioDTO> actualizarListaPrecio(
            @PathVariable Long id,
            @Valid @RequestBody ListaPrecioRequestDTO request) {
        return ResponseEntity.ok(catalogoService.actualizarListaPrecio(id, request));
    }

    @PostMapping("/listas-precio/actualizacion-masiva")
    @Operation(summary = "Previsualiza (aplicar=false) o aplica (aplicar=true) un ajuste porcentual masivo de precios")
    public ResponseEntity<ActualizacionMasivaPreciosResponseDTO> actualizacionMasivaPrecios(
            @Valid @RequestBody ActualizacionMasivaPreciosRequestDTO request) {
        return ResponseEntity.ok(listaPrecioMasivaService.procesarActualizacionMasiva(request));
    }

    @GetMapping("/rubros")
    @Operation(summary = "Lista los rubros activos")
    public List<RubroDTO> rubros() {
        return catalogoService.listarRubros();
    }

    @PostMapping("/rubros")
    @Operation(summary = "Crea un nuevo rubro")
    public ResponseEntity<RubroDTO> crearRubro(@Valid @RequestBody RubroRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(catalogoService.crearRubro(request));
    }

    @PutMapping("/rubros/{id}")
    @Operation(summary = "Actualiza un rubro")
    public ResponseEntity<RubroDTO> actualizarRubro(
            @PathVariable Long id,
            @Valid @RequestBody RubroRequestDTO request) {
        return ResponseEntity.ok(catalogoService.actualizarRubro(id, request));
    }

    @GetMapping("/marcas")
    @Operation(summary = "Lista las marcas activas")
    public List<MarcaDTO> marcas() {
        return catalogoService.listarMarcas();
    }

    @PostMapping("/marcas")
    @Operation(summary = "Crea una nueva marca")
    public ResponseEntity<MarcaDTO> crearMarca(@Valid @RequestBody MarcaRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(catalogoService.crearMarca(request));
    }

    @PutMapping("/marcas/{id}")
    @Operation(summary = "Actualiza una marca")
    public ResponseEntity<MarcaDTO> actualizarMarca(
            @PathVariable Long id,
            @Valid @RequestBody MarcaRequestDTO request) {
        return ResponseEntity.ok(catalogoService.actualizarMarca(id, request));
    }

    @GetMapping("/articulos")
    @Operation(summary = "Autocompletado rápido de artículos por término (mínimo 3 caracteres)")
    public List<ArticuloPrecioDTO> buscarArticulos(
            @RequestParam(required = false) String search,
            @RequestParam Long listaPrecioId) {
        return catalogoService.buscarArticulos(search, listaPrecioId);
    }

    @GetMapping("/condiciones-iva")
    @Operation(summary = "Lista las condiciones frente al IVA")
    public List<CondicionIvaDTO> condicionesIva() {
        return catalogoService.listarCondicionesIva();
    }

    @GetMapping("/tipos-moneda")
    @Operation(summary = "Lista los tipos de moneda disponibles")
    public List<TipoMonedaDTO> tiposMoneda() {
        return catalogoService.listarTiposMoneda();
    }
}
