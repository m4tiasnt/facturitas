package com.facturaarca.services;

import com.facturaarca.dto.AbonoMensualDTO;
import com.facturaarca.dto.AbonoMensualRequestDTO;
import com.facturaarca.dto.FacturaVentaDetalleRequestDTO;
import com.facturaarca.entities.Articulo;
import com.facturaarca.entities.Cliente;
import com.facturaarca.entities.CondicionIva;
import com.facturaarca.entities.ListaPrecio;
import com.facturaarca.entities.ListaPrecioArticulo;
import com.facturaarca.entities.PuntoVenta;
import com.facturaarca.entities.TipoMoneda;
import com.facturaarca.entities.Usuario;
import com.facturaarca.enums.TipoArticulo;
import com.facturaarca.repository.AbonoMensualRepository;
import com.facturaarca.repository.ClienteRepository;
import com.facturaarca.repository.CondicionIvaRepository;
import com.facturaarca.repository.FacturaVentaRepository;
import com.facturaarca.repository.ListaPrecioArticuloRepository;
import com.facturaarca.repository.ListaPrecioRepository;
import com.facturaarca.repository.PuntoVentaRepository;
import com.facturaarca.repository.TipoMonedaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.AuditorAware;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AbonoServiceTest {

    @Mock private AbonoMensualRepository abonoRepository;
    @Mock private ClienteRepository clienteRepository;
    @Mock private CondicionIvaRepository condicionIvaRepository;
    @Mock private PuntoVentaRepository puntoVentaRepository;
    @Mock private TipoMonedaRepository tipoMonedaRepository;
    @Mock private ListaPrecioRepository listaPrecioRepository;
    @Mock private ListaPrecioArticuloRepository listaPrecioArticuloRepository;
    @Mock private FacturaVentaRepository facturaVentaRepository;
    @Mock private FacturaService facturaService;
    @Mock private AuditorAware<Usuario> auditorAware;

    private AbonoService abonoService;

    @BeforeEach
    void setUp() {
        abonoService = new AbonoService(
                abonoRepository,
                clienteRepository,
                condicionIvaRepository,
                puntoVentaRepository,
                tipoMonedaRepository,
                listaPrecioRepository,
                listaPrecioArticuloRepository,
                facturaVentaRepository,
                facturaService,
                auditorAware
        );
    }

    @Test
    void crearAceptaPorcentajeBonificacionNuloSinNpe() {
        Cliente cliente = Cliente.builder().denominacion("Estudio Sur").cuitCuil("30-71589234-9").build();
        cliente.setId(1L);
        CondicionIva iva = CondicionIva.builder().codigoAfip(1).denominacion("Responsable Inscripto").build();
        iva.setId(1L);
        PuntoVenta pdv = PuntoVenta.builder().numero(1).descripcion("Casa Central").build();
        pdv.setId(1L);
        TipoMoneda ars = TipoMoneda.builder().codigoAfip(1).denominacion("Peso Argentino").simbolo("$").build();
        ars.setId(1L);
        ListaPrecio lp = ListaPrecio.builder().codigo("GEN").denominacion("General").build();
        lp.setId(1L);
        Articulo srv = Articulo.builder().codigo("SRV001").denominacion("Soporte mensual").tipo(TipoArticulo.SERVICIO).build();
        srv.setId(10L);
        ListaPrecioArticulo lpa = ListaPrecioArticulo.builder()
                .articulo(srv).listaPrecio(lp).precioVenta(new BigDecimal("48000.00")).build();
        lpa.setId(100L);
        Usuario admin = Usuario.builder().usuario("admin").build();
        admin.setId(1L);

        when(clienteRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(condicionIvaRepository.findById(1L)).thenReturn(Optional.of(iva));
        when(puntoVentaRepository.findById(1L)).thenReturn(Optional.of(pdv));
        when(tipoMonedaRepository.findById(1L)).thenReturn(Optional.of(ars));
        when(listaPrecioArticuloRepository.findById(100L)).thenReturn(Optional.of(lpa));
        when(auditorAware.getCurrentAuditor()).thenReturn(Optional.of(admin));
        when(abonoRepository.save(any())).thenAnswer(inv -> {
            com.facturaarca.entities.AbonoMensual a = inv.getArgument(0);
            a.setId(7L);
            return a;
        });

        AbonoMensualRequestDTO req = AbonoMensualRequestDTO.builder()
                .nombre("Abono mensual")
                .clienteId(1L)
                .condicionIvaId(1L)
                .puntoVentaId(1L)
                .tipoMonedaId(1L)
                .diaEmision(5)
                .detalles(List.of(FacturaVentaDetalleRequestDTO.builder()
                        .listaPrecioArticuloId(100L)
                        .cantidad(1.0)
                        .porcentajeBonificacion(null)
                        .build()))
                .build();

        AbonoMensualDTO dto = abonoService.crear(req);

        assertThat(dto.getId()).isEqualTo(7L);
        assertThat(dto.getImporteEstimado()).isEqualByComparingTo("48000.00");
        assertThat(dto.getDetalles()).hasSize(1);
        assertThat(dto.getDetalles().get(0).getPorcentajeBonificacion()).isEqualTo(0.0);
    }
}
