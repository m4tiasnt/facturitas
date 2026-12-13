package com.facturaarca.arca;

import com.facturaarca.entities.FacturaVenta;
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
 * punto de venta (inicializada desde el máximo en BD) y genera CAEs realistas de 14 dígitos.
 */
@Slf4j
@Service
@Profile("!arca-real")
@RequiredArgsConstructor
public class ArcaSimuladoGateway implements ArcaGateway {

    private final FacturaVentaRepository facturaVentaRepository;

    private final ConcurrentHashMap<Integer, Object> locksPorPuntoVenta = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Integer, Long> ultimoNumeroPorPuntoVenta = new ConcurrentHashMap<>();

    @Override
    public String getModoOperacion() {
        return "SIMULACION";
    }

    @Override
    public ResultadoAutorizacionArca solicitarAutorizacion(FacturaVenta factura) {
        int ptoVta = (factura.getPuntoVenta() != null && factura.getPuntoVenta().getNumero() > 0)
                ? factura.getPuntoVenta().getNumero() : 1;

        Object lock = locksPorPuntoVenta.computeIfAbsent(ptoVta, k -> new Object());
        long nuevoNumero;
        synchronized (lock) {
            long ultimo = ultimoNumeroPorPuntoVenta.computeIfAbsent(ptoVta, pv -> {
                Long maxDb = facturaVentaRepository.findMaxNumeroByPuntoVentaNumero(pv);
                return maxDb != null ? maxDb : 0L;
            });
            nuevoNumero = ultimo + 1;
            ultimoNumeroPorPuntoVenta.put(ptoVta, nuevoNumero);
        }

        String caeSimulado = generarCae14Digitos();
        Date fechaEmision = new Date();
        Date caeVencimiento = Date.from(
                LocalDate.now().plusDays(10).atStartOfDay(ZoneId.systemDefault()).toInstant()
        );

        log.info("ARCA [SIMULACION]: Comprobante PtoVta {} Nro {} autorizado. CAE simulado: {}",
                ptoVta, nuevoNumero, caeSimulado);

        return ResultadoAutorizacionArca.builder()
                .autorizado(true)
                .numeroComprobante(nuevoNumero)
                .fechaEmision(fechaEmision)
                .cae(caeSimulado)
                .caeVencimiento(caeVencimiento)
                .mensaje("Autorizada en modo simulación. CAE: " + caeSimulado)
                .build();
    }

    private static String generarCae14Digitos() {
        long aleatorio12Digitos = ThreadLocalRandom.current().nextLong(100_000_000_000L, 1_000_000_000_000L);
        return "74" + aleatorio12Digitos;
    }
}
