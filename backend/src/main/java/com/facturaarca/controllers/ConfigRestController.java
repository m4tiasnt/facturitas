package com.facturaarca.controllers;

import com.facturaarca.arca.ArcaGateway;
import com.facturaarca.dto.ConfigSistemaDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/config")
@Tag(name = "Configuración del Sistema", description = "Información pública del emisor y modo ARCA activo")
public class ConfigRestController {

    private final ArcaGateway arcaGateway;

    @Value("${arca.emisor.nombre-fantasia:Facturitas}")
    private String nombreFantasia;

    @Value("${arca.emisor.razon-social:Martín Alejandro Gómez}")
    private String razonSocial;

    @Value("${arca.cuit:20123456789}")
    private Long cuit;

    @Value("${arca.emisor.condicion-iva:Responsable Monotributo}")
    private String condicionIva;

    public ConfigRestController(ArcaGateway arcaGateway) {
        this.arcaGateway = arcaGateway;
    }

    @GetMapping("/sistema")
    @Operation(summary = "Devuelve el modo ARCA activo (SIMULACION | HOMOLOGACION) y los datos fiscales del emisor")
    public ResponseEntity<ConfigSistemaDTO> obtenerConfigSistema() {
        ConfigSistemaDTO dto = ConfigSistemaDTO.builder()
                .modoArca(arcaGateway.getModoOperacion())
                .emisor(ConfigSistemaDTO.EmisorDTO.builder()
                        .nombreFantasia(nombreFantasia)
                        .razonSocial(razonSocial)
                        .cuit(formatearCuit(cuit))
                        .condicionIva(condicionIva)
                        .build())
                .build();
        return ResponseEntity.ok(dto);
    }

    private static String formatearCuit(Long cuitValor) {
        if (cuitValor == null || cuitValor <= 0) {
            return "No configurado";
        }
        String raw = String.format("%011d", cuitValor);
        if (raw.length() != 11) {
            return raw;
        }
        return raw.substring(0, 2) + "-" + raw.substring(2, 10) + "-" + raw.substring(10);
    }
}
