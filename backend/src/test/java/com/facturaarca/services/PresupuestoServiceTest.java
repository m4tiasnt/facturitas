package com.facturaarca.services;

import com.facturaarca.dto.FacturaVentaDTO;
import com.facturaarca.dto.FacturaVentaRequestDTO;
import com.facturaarca.entities.Articulo;
import com.facturaarca.entities.Cliente;
import com.facturaarca.entities.CondicionIva;
import com.facturaarca.entities.ListaPrecio;
import com.facturaarca.entities.ListaPrecioArticulo;
import com.facturaarca.entities.Presupuesto;
import com.facturaarca.entities.PresupuestoDetalle;
import com.facturaarca.entities.PuntoVenta;
import com.facturaarca.entities.TipoMoneda;
import com.facturaarca.entities.Usuario;
import com.facturaarca.enums.CondicionVenta;
import com.facturaarca.enums.EstadoPresupuesto;
import com.facturaarca.repository.ClienteRepository;
import com.facturaarca.repository.CondicionIvaRepository;
import com.facturaarca.repository.FacturaVentaRepository;
import com.facturaarca.repository.ListaPrecioArticuloRepository;
import com.facturaarca.repository.ListaPrecioRepository;
import com.facturaarca.repository.PresupuestoRepository;
import com.facturaarca.repository.PuntoVentaRepository;
import com.facturaarca.repository.TipoMonedaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.AuditorAware;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PresupuestoServiceTest {

    @Mock private PresupuestoRepository presupuestoRepository;
    @Mock private ClienteRepository clienteRepository;
    @Mock private CondicionIvaRepository condicionIvaRepository;
    @Mock private PuntoVentaRepository puntoVentaRepository;
    @Mock private TipoMonedaRepository tipoMonedaRepository;
    @Mock private ListaPrecioRepository listaPrecioRepository;
    @Mock private ListaPrecioArticuloRepository listaPrecioArticuloRepository;
    @Mock private FacturaService facturaService;
    @Mock private FacturaVentaRepository facturaVentaRepository;
    @Mock private AuditorAware<Usuario> auditorAware;

    private PresupuestoService service;

    @BeforeEach
    void setUp() {
        service = new PresupuestoService(
                presupuestoRepository,
                clienteRepository,
                condicionIvaRepository,
                puntoVentaRepository,
                tipoMonedaRepository,
                listaPrecioRepository,
                listaPrecioArticuloRepository,
                facturaService,
                facturaVentaRepository,
                auditorAware
        );
    }

    @Test
    void cambiarEstadoBloqueaMarcarManualmenteComoFacturado() {
        assertThatThrownBy(() -> service.cambiarEstado(5L, EstadoPresupuesto.FACTURADO))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void convertirAFacturaBloqueaRechazadoOVencido() {
        Presupuesto rechazado = Presupuesto.builder().estado(EstadoPresupuesto.RECHAZADO).build();
        rechazado.setId(6L);
        when(presupuestoRepository.buscarConDetalles(6L)).thenReturn(Optional.of(rechazado));

        assertThatThrownBy(() -> service.convertirAFactura(6L))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.CONFLICT));

        Presupuesto vencidoPorFecha = Presupuesto.builder()
                .estado(EstadoPresupuesto.ENVIADO)
                .fechaValidez(LocalDate.now().minusDays(2))
                .build();
        vencidoPorFecha.setId(7L);
        when(presupuestoRepository.buscarConDetalles(7L)).thenReturn(Optional.of(vencidoPorFecha));

        assertThatThrownBy(() -> service.convertirAFactura(7L))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void convertirAFacturaPreservaPrecioUnitarioCotizado() {
        Cliente cli = Cliente.builder().denominacion("Demo").cuitCuil("30-71589234-9").build();
        cli.setId(1L);
        CondicionIva iva = CondicionIva.builder().codigoAfip(1).denominacion("RI").build();
        iva.setId(1L);
        PuntoVenta pdv = PuntoVenta.builder().numero(1).descripcion("Central").build();
        pdv.setId(1L);
        TipoMoneda ars = TipoMoneda.builder().codigoAfip(1).denominacion("ARS").simbolo("$").build();
        ars.setId(1L);
        Articulo art = Articulo.builder().codigo("ART001").denominacion("Mouse").build();
        art.setId(1L);
        ListaPrecio lp = ListaPrecio.builder().codigo("GEN").denominacion("General").build();
        lp.setId(1L);
        ListaPrecioArticulo lpa = ListaPrecioArticulo.builder()
                .articulo(art).listaPrecio(lp).precioVenta(new BigDecimal("99999.00")).build();
        lpa.setId(10L);

        PresupuestoDetalle det = PresupuestoDetalle.builder()
                .listaPrecioArticulo(lpa)
                .descripcion("Mouse cotizado")
                .cantidad(2.0)
                .precioUnitario(new BigDecimal("15000.00"))
                .porcentajeBonificacion(0.0)
                .build();

        Presupuesto p = Presupuesto.builder()
                .numero(1L)
                .estado(EstadoPresupuesto.ACEPTADO)
                .cliente(cli)
                .condicionIva(iva)
                .puntoVenta(pdv)
                .tipoMoneda(ars)
                .condicionVenta(CondicionVenta.CONTADO)
                .fechaValidez(LocalDate.now().plusDays(10))
                .detalles(List.of(det))
                .build();
        p.setId(8L);

        when(presupuestoRepository.buscarConDetalles(8L)).thenReturn(Optional.of(p));
        when(facturaService.crearFactura(any(), org.mockito.ArgumentMatchers.eq(8L)))
                .thenReturn(FacturaVentaDTO.builder().id(88L).build());

        service.convertirAFactura(8L);

        ArgumentCaptor<FacturaVentaRequestDTO> captor = ArgumentCaptor.forClass(FacturaVentaRequestDTO.class);
        verify(facturaService).crearFactura(captor.capture(), org.mockito.ArgumentMatchers.eq(8L));
        assertThat(captor.getValue().getDetalles().get(0).getPrecioUnitario())
                .isEqualByComparingTo("15000.00");
    }
}
