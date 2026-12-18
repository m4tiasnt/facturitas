package com.facturaarca.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConfigSistemaDTO {

    private String modoArca;
    private boolean modoDemo;
    private EmisorDTO emisor;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class EmisorDTO {
        private String nombreFantasia;
    }
}
