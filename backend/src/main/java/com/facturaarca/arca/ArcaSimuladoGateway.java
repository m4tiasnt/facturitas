package com.facturaarca.arca;

import com.facturaarca.entities.FacturaVenta;
import com.facturaarca.enums.TipoComprobante;
import com.facturaarca.repository.FacturaVentaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Implementación simulada de {@link ArcaGateway}, activa por defecto cuando no se
 * habilita el perfil 'arca-real'. Mantiene numeración correlativa thread-safe por
 * (punto de venta, tipo de comprobante) y genera CAEs de 14 dígitos.
 */
@Slf4j
@Service
@Profile("!arca-real")
@RequiredArgsConstructor
public class ArcaSimuladoGateway implements ArcaGateway {

    private final FacturaVentaRepository facturaVentaRepository;

    private final ConcurrentHashMap<String, Object> locks = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Long> ultimoNumero = new ConcurrentHashMap<>();

    @Override
    public String getModoOperacion() {
        return "SIMULACION";
    }

    @Override
    public ResultadoAutorizacionArca solicitarAutorizacion(FacturaVenta factura) {
        int ptoVta = (factura.getPuntoVenta() != null && factura.getPuntoVenta().getNumero() > 0)
                ? factura.getPuntoVenta().getNumero() : 1;
        TipoComprobante tipo = factura.getTipoComprobante() != null
                ? factura.getTipoComprobante() : TipoComprobante.FACTURA_C;

        String clave = ptoVta + ":" + tipo.name();
        Object lock = locks.computeIfAbsent(clave, k -> new Object());
        long nuevoNumero;
        synchronized (lock) {
            long ultimo = ultimoNumero.computeIfAbsent(clave, k -> {
                Long maxDb = facturaVentaRepository.findMaxNumeroByPuntoVentaNumeroAndTipoComprobante(ptoVta, tipo);
                return maxDb != null ? maxDb : 0L;
            });
            nuevoNumero = ultimo + 1;
            ultimoNumero.put(clave, nuevoNumero);
        }

        String caeSimulado = generarCae14Digitos();
        Date fechaEmision = new Date();
        Date caeVencimiento = Date.from(
                LocalDate.now().plusDays(10).atStartOfDay(ZoneId.systemDefault()).toInstant()
        );

        log.info("ARCA [SIMULACION]: {} PtoVta {} Nro {} autorizado. CAE simulado: {}",
                tipo.getCodigoCorto(), ptoVta, nuevoNumero, caeSimulado);

        return ResultadoAutorizacionArca.builder()
                .autorizado(true)
                .numeroComprobante(nuevoNumero)
                .fechaEmision(fechaEmision)
                .cae(caeSimulado)
                .caeVencimiento(caeVencimiento)
                .mensaje("Autorizada en modo simulación (" + tipo.getDenominacion() + "). CAE: " + caeSimulado)
                .build();
    }

    private static String generarCae14Digitos() {
        long aleatorio12Digitos = ThreadLocalRandom.current().nextLong(100_000_000_000L, 1_000_000_000_000L);
        return "74" + aleatorio12Digitos;
    }
}
