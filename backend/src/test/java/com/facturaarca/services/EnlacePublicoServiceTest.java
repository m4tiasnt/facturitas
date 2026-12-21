package com.facturaarca.services;

import com.facturaarca.dto.ComprobantePublicoDTO;
import com.facturaarca.dto.EnlacePublicoDTO;
import com.facturaarca.dto.PresupuestoPublicoDTO;
import com.facturaarca.dto.ResponderPresupuestoPublicoRequestDTO;
import com.facturaarca.entities.Cliente;
import com.facturaarca.entities.CondicionIva;
import com.facturaarca.entities.ConfiguracionEmisor;
import com.facturaarca.entities.FacturaVenta;
import com.facturaarca.entities.Presupuesto;
import com.facturaarca.entities.PuntoVenta;
import com.facturaarca.entities.TipoMoneda;
import com.facturaarca.enums.CondicionVenta;
import com.facturaarca.enums.EstadoCobro;
import com.facturaarca.enums.EstadoFactura;
import com.facturaarca.enums.EstadoPresupuesto;
import com.facturaarca.enums.TipoComprobante;
import com.facturaarca.repository.FacturaVentaRepository;
import com.facturaarca.repository.PresupuestoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Date;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EnlacePublicoServiceTest {

    @Mock private PresupuestoRepository presupuestoRepository;
    @Mock private FacturaVentaRepository facturaVentaRepository;
    @Mock private ConfiguracionService configuracionService;
    @Mock private FacturaPdfService facturaPdfService;
    @Mock private AuditoriaService auditoriaService;

    private EnlacePublicoService service;
    private ConfiguracionEmisor emisor;

    @BeforeEach
    void setUp() {
        service = new EnlacePublicoService(
                presupuestoRepository,
                facturaVentaRepository,
                configuracionService,
                facturaPdfService
        );
        ReflectionTestUtils.setField(service, "auditoriaService", auditoriaService);

        emisor = ConfiguracionEmisor.builder()
                .nombreFantasia("Facturitas")
                .razonSocial("Martín Alejandro Gómez")
                .cuit("20-12345678-9")
                .condicionIva("MONOTRIBUTO")
                .domicilioFiscal("Av. San Martín 123, Mendoza")
                .aliasCbu("FACTURITAS.STUDIO.MP")
                .titularCuenta("Martín Alejandro Gómez")
                .build();
    }

    @Test
    void generaYReutilizaTokenSeguroParaPresupuesto() {
        Presupuesto p = presupuestoDemo(10L, EstadoPresupuesto.ENVIADO, LocalDate.now().plusDays(10));
        when(presupuestoRepository.buscarConDetalles(10L)).thenReturn(Optional.of(p));
        when(presupuestoRepository.existsByTokenPublico(anyString())).thenReturn(false);
        when(presupuestoRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        EnlacePublicoDTO primero = service.obtenerOGenerarEnlacePresupuesto(10L, false);
        assertNotNull(primero.getTokenPublico());
        assertEquals(32, primero.getTokenPublico().length());
        assertEquals("/p/" + primero.getTokenPublico(), primero.getRutaPublica());

        // Idempotente si regenerar=false
        EnlacePublicoDTO segundo = service.obtenerOGenerarEnlacePresupuesto(10L, false);
        assertEquals(primero.getTokenPublico(), segundo.getTokenPublico());

        // Regenera cuando regenerar=true
        EnlacePublicoDTO tercero = service.obtenerOGenerarEnlacePresupuesto(10L, true);
        assertNotEquals(primero.getTokenPublico(), tercero.getTokenPublico());
        verify(auditoriaService, times(2)).registrar(
                eq("PRESUPUESTOS"), anyString(), eq("PRESUPUESTO"), eq(10L), eq("P-00010"), anyString(), eq("INFO"), anyMap());
    }

    @Test
    void responderPresupuestoPublicoAceptaYRegistraAuditoriaExterna() {
        String token = "AbCdEfGhIjKlMnOpQrStUvWxYz012345";
        Presupuesto p = presupuestoDemo(5L, EstadoPresupuesto.ENVIADO, LocalDate.now().plusDays(5));
        p.setTokenPublico(token);

        when(presupuestoRepository.buscarConDetallesPorTokenPublico(token)).thenReturn(Optional.of(p));
        when(presupuestoRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(configuracionService.obtenerEntidad()).thenReturn(emisor);

        PresupuestoPublicoDTO res = service.responderPresupuestoPublico(
                token,
                ResponderPresupuestoPublicoRequestDTO.builder()
                        .accion("ACEPTAR")
                        .comentario("Ok, avanzamos el lunes")
                        .build()
        );

        assertEquals(EstadoPresupuesto.ACEPTADO, res.getEstado());
        assertFalse(res.isPuedeResponder());
        assertEquals("Ok, avanzamos el lunes", res.getComentarioCliente());
        assertNotNull(res.getFechaRespuestaCliente());
        verify(auditoriaService).registrarExterno(
                eq("Cliente (enlace público)"),
                eq("EXTERNO"),
                eq("PRESUPUESTOS"),
                eq("ACEPTAR_PUBLICO"),
                eq("PRESUPUESTO"),
                eq(5L),
                eq("P-00005"),
                contains("aprobó"),
                eq("IMPORTANTE"),
                anyMap()
        );
    }

    @Test
    void rechazaResponderPresupuestoVencidoOyaRespondido() {
        String token = "AbCdEfGhIjKlMnOpQrStUvWxYz012345";
        Presupuesto vencido = presupuestoDemo(7L, EstadoPresupuesto.ENVIADO, LocalDate.now().minusDays(1));
        vencido.setTokenPublico(token);
        when(presupuestoRepository.buscarConDetallesPorTokenPublico(token)).thenReturn(Optional.of(vencido));

        ResponseStatusException ex1 = assertThrows(ResponseStatusException.class, () ->
                service.responderPresupuestoPublico(token, ResponderPresupuestoPublicoRequestDTO.builder().accion("ACEPTAR").build()));
        assertEquals(HttpStatus.CONFLICT, ex1.getStatusCode());

        Presupuesto aceptado = presupuestoDemo(8L, EstadoPresupuesto.ACEPTADO, LocalDate.now().plusDays(10));
        aceptado.setTokenPublico(token);
        when(presupuestoRepository.buscarConDetallesPorTokenPublico(token)).thenReturn(Optional.of(aceptado));

        ResponseStatusException ex2 = assertThrows(ResponseStatusException.class, () ->
                service.responderPresupuestoPublico(token, ResponderPresupuestoPublicoRequestDTO.builder().accion("RECHAZAR").build()));
        assertEquals(HttpStatus.CONFLICT, ex2.getStatusCode());
    }

    @Test
    void comprobanteSoloSeComparteYConsultaSiEstaAutorizado() {
        FacturaVenta borrador = facturaDemo(1L, EstadoFactura.BORRADOR);
        when(facturaVentaRepository.buscarConDetalles(1L)).thenReturn(Optional.of(borrador));

        ResponseStatusException conflict = assertThrows(ResponseStatusException.class, () ->
                service.obtenerOGenerarEnlaceComprobante(1L, false));
        assertEquals(HttpStatus.CONFLICT, conflict.getStatusCode());

        String token = "ZyXwVuTsRqPoNmLkJiHgFeDcBa987654";
        FacturaVenta autorizada = facturaDemo(2L, EstadoFactura.AUTORIZADA);
        autorizada.setTokenPublico(token);
        when(facturaVentaRepository.buscarConDetallesPorTokenPublico(token)).thenReturn(Optional.of(autorizada));
        when(configuracionService.obtenerEntidad()).thenReturn(emisor);
        when(configuracionService.getModoArca()).thenReturn("SIMULACION");

        ComprobantePublicoDTO dto = service.obtenerComprobantePublico(token);
        assertEquals("00001-00000042", dto.getNumeroComprobante());
        assertEquals("74250100000042", dto.getCae());
        assertEquals("FACTURITAS.STUDIO.MP", dto.getEmisor().getAliasCbu());
        assertEquals("SIMULACION", dto.getModoArca());
    }

    @Test
    void tokenInvalidoOCortoDevuelve404Uniforme() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () ->
                service.obtenerPresupuestoPublico("123"));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        verifyNoInteractions(presupuestoRepository);
    }

    private Presupuesto presupuestoDemo(Long id, EstadoPresupuesto estado, LocalDate validez) {
        Cliente cli = Cliente.builder().denominacion("Acme S.A.").cuitCuil("30-71589234-9").build();
        CondicionIva iva = CondicionIva.builder().denominacion("Responsable Inscripto").build();
        TipoMoneda mon = TipoMoneda.builder().simbolo("$").build();
        Presupuesto p = Presupuesto.builder()
                .numero(id)
                .cliente(cli)
                .condicionIva(iva)
                .tipoMoneda(mon)
                .condicionVenta(CondicionVenta.CUENTA_CORRIENTE)
                .fechaEmision(LocalDate.now())
                .fechaValidez(validez)
                .importeTotal(new BigDecimal("125000.00"))
                .estado(estado)
                .build();
        p.setId(id);
        return p;
    }

    private FacturaVenta facturaDemo(Long id, EstadoFactura estado) {
        PuntoVenta pv = PuntoVenta.builder().numero(1).descripcion("Casa Central").build();
        Cliente cli = Cliente.builder().denominacion("Acme S.A.").cuitCuil("30-71589234-9").build();
        CondicionIva iva = CondicionIva.builder().denominacion("Responsable Inscripto").build();
        TipoMoneda mon = TipoMoneda.builder().simbolo("$").build();
        FacturaVenta f = FacturaVenta.builder()
                .numero(42L)
                .fechaEmision(new Date())
                .tipoComprobante(TipoComprobante.FACTURA_C)
                .puntoVenta(pv)
                .cliente(cli)
                .condicionIva(iva)
                .tipoMoneda(mon)
                .condicionVenta(CondicionVenta.CUENTA_CORRIENTE)
                .estadoCobro(EstadoCobro.PENDIENTE)
                .importeTotal(new BigDecimal("85000.00"))
                .importeCobrado(BigDecimal.ZERO)
                .importeSaldo(new BigDecimal("85000.00"))
                .estado(estado)
                .cae(estado == EstadoFactura.AUTORIZADA ? "74250100000042" : null)
                .caeFechaVencimiento(estado == EstadoFactura.AUTORIZADA ? new Date() : null)
                .build();
        f.setId(id);
        return f;
    }
}
