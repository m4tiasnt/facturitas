package com.facturaarca.dto;

import com.facturaarca.enums.MedioPago;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Date;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CobroDTO {
    private Long id;
    private Long facturaVentaId;
    private String facturaNumero;
    private Long clienteId;
    private String clienteDenominacion;
    private String clienteTelefono;
    private Date fecha;
    private BigDecimal monto;
    private BigDecimal facturaSaldoActual;
    private MedioPago medioPago;
    private String referencia;
    private String observaciones;
    private String usuario;
}
