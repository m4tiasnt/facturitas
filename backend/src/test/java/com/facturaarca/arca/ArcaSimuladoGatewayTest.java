package com.facturaarca.arca;

import com.facturaarca.entities.FacturaVenta;
import com.facturaarca.entities.PuntoVenta;
import com.facturaarca.enums.TipoComprobante;
import com.facturaarca.repository.FacturaVentaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ArcaSimuladoGatewayTest {

    @Mock
    private FacturaVentaRepository facturaVentaRepository;

    @InjectMocks
    private ArcaSimuladoGateway gateway;

    @Test
    void getModoOperacionDevuelveSimulacion() {
        assertThat(gateway.getModoOperacion()).isEqualTo("SIMULACION");
    }

    @Test
    void asignaNumeracionCorrelativaPorPuntoDeVentaYTipoYGeneraCaeValido() {
        when(facturaVentaRepository.findMaxNumeroByPuntoVentaNumeroAndTipoComprobante(1, TipoComprobante.FACTURA_C))
                .thenReturn(7L);
        when(facturaVentaRepository.findMaxNumeroByPuntoVentaNumeroAndTipoComprobante(2, TipoComprobante.FACTURA_C))
                .thenReturn(null);

        FacturaVenta fPv1A = FacturaVenta.builder()
                .puntoVenta(PuntoVenta.builder().numero(1).build())
                .tipoComprobante(TipoComprobante.FACTURA_C)
                .build();
        FacturaVenta fPv1B = FacturaVenta.builder()
                .puntoVenta(PuntoVenta.builder().numero(1).build())
                .tipoComprobante(TipoComprobante.FACTURA_C)
                .build();
        FacturaVenta fPv2 = FacturaVenta.builder()
                .puntoVenta(PuntoVenta.builder().numero(2).build())
                .tipoComprobante(TipoComprobante.FACTURA_C)
                .build();

        ResultadoAutorizacionArca res1A = gateway.solicitarAutorizacion(fPv1A);
        ResultadoAutorizacionArca res1B = gateway.solicitarAutorizacion(fPv1B);
        ResultadoAutorizacionArca res2 = gateway.solicitarAutorizacion(fPv2);

        assertThat(res1A.isAutorizado()).isTrue();
        assertThat(res1A.getNumeroComprobante()).isEqualTo(8L);
        assertThat(res1A.getCae()).matches("^74\\d{12}$");
        assertThat(res1A.getFechaEmision()).isNotNull();
        assertThat(res1A.getCaeVencimiento()).isAfter(new Date());

        assertThat(res1B.getNumeroComprobante()).isEqualTo(9L);
        assertThat(res2.getNumeroComprobante()).isEqualTo(1L);

        verify(facturaVentaRepository, times(1))
                .findMaxNumeroByPuntoVentaNumeroAndTipoComprobante(1, TipoComprobante.FACTURA_C);
        verify(facturaVentaRepository, times(1))
                .findMaxNumeroByPuntoVentaNumeroAndTipoComprobante(2, TipoComprobante.FACTURA_C);
    }

    @Test
    void esThreadSafeBajoConcurrenciaParaUnMismoPuntoDeVenta() throws Exception {
        when(facturaVentaRepository.findMaxNumeroByPuntoVentaNumeroAndTipoComprobante(5, TipoComprobante.FACTURA_C))
                .thenReturn(100L);

        int hilos = 20;
        ExecutorService pool = Executors.newFixedThreadPool(hilos);
        CountDownLatch ready = new CountDownLatch(hilos);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Long>> futures = new ArrayList<>();

        try {
            for (int i = 0; i < hilos; i++) {
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    start.await(5, TimeUnit.SECONDS);
                    FacturaVenta f = FacturaVenta.builder()
                            .puntoVenta(PuntoVenta.builder().numero(5).build())
                            .tipoComprobante(TipoComprobante.FACTURA_C)
                            .build();
                    return gateway.solicitarAutorizacion(f).getNumeroComprobante();
                }));
            }

            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();

            Set<Long> numerosGenerados = Collections.synchronizedSet(new HashSet<>());
            for (Future<Long> future : futures) {
                numerosGenerados.add(future.get(5, TimeUnit.SECONDS));
            }

            assertThat(numerosGenerados).hasSize(hilos);
            for (long n = 101L; n <= 120L; n++) {
                assertThat(numerosGenerados).contains(n);
            }
            verify(facturaVentaRepository, times(1))
                    .findMaxNumeroByPuntoVentaNumeroAndTipoComprobante(5, TipoComprobante.FACTURA_C);
        } finally {
            pool.shutdownNow();
        }
    }
}
