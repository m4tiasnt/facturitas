package com.facturaarca.arca;

import com.facturaarca.entities.FacturaVenta;

/**
 * Contrato para la autorización fiscal de comprobantes ante ARCA / AFIP.
 * Permite alternar entre la integración real (perfil 'arca-real') y el modo simulado por defecto.
 */
public interface ArcaGateway {

    ResultadoAutorizacionArca solicitarAutorizacion(FacturaVenta factura);

    /**
     * Devuelve el modo de operación activo: "SIMULACION" o "HOMOLOGACION".
     */
    String getModoOperacion();
}
