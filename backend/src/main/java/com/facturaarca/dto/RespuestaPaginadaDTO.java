package com.facturaarca.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.domain.Page;

import java.util.List;

/**
 * Envuelve una lista de resultados con metadatos de paginación en español.
 * El frontend usa totalElementos y totalPaginas para dibujar el paginador.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RespuestaPaginadaDTO<T> {
    private List<T> contenido;
    private int paginaActual;
    private int tamanioPagina;
    private long totalElementos;
    private int totalPaginas;

    public static <T> RespuestaPaginadaDTO<T> from(Page<T> page) {
        return RespuestaPaginadaDTO.<T>builder()
                .contenido(page.getContent())
                .paginaActual(page.getNumber())
                .tamanioPagina(page.getSize())
                .totalElementos(page.getTotalElements())
                .totalPaginas(page.getTotalPages())
                .build();
    }
}
