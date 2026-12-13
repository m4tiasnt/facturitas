package com.facturaarca.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RubroDTO {
    private Long id;
    private Integer codigo;
    private String denominacion;
    private boolean activo;
}
