package com.facturaarca.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CuentaCorrienteClienteDTO {
    private Long clienteId;
    private String clienteDenominacion;
    private String clienteCuitCuil;
    private String clienteTelefono;
    private BigDecimal totalFacturado;
    private BigDecimal totalCobrado;
    private BigDecimal saldoPendiente;
    private List<MovimientoCuentaDTO> movimientos;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MovimientoCuentaDTO {
        private Date fecha;
        private String tipo; // FACTURA, NOTA_CREDITO, NOTA_DEBITO, COBRO
        private Long referenciaId;
        private String comprobante;
        private String detalle;
        private BigDecimal debe;
        private BigDecimal haber;
        private BigDecimal saldoAcumulado;
    }
}
