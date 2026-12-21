package com.facturaarca.services;

import com.facturaarca.arca.ArcaGateway;
import com.facturaarca.arca.ResultadoAutorizacionArca;
import com.facturaarca.dto.FacturaVentaDTO;
import com.facturaarca.dto.FacturaVentaDetalleRequestDTO;
import com.facturaarca.dto.FacturaVentaRequestDTO;
import com.facturaarca.dto.RespuestaPaginadaDTO;
import com.facturaarca.dto.ResultadoAutorizacionDTO;
import com.facturaarca.entities.Articulo;
import com.facturaarca.entities.Cliente;
import com.facturaarca.entities.CondicionIva;
import com.facturaarca.entities.FacturaVenta;
import com.facturaarca.entities.ListaPrecio;
import com.facturaarca.entities.ListaPrecioArticulo;
import com.facturaarca.entities.PuntoVenta;
import com.facturaarca.entities.TipoMoneda;
import com.facturaarca.entities.Usuario;
import com.facturaarca.enums.EstadoFactura;
import com.facturaarca.repository.ClienteRepository;
import com.facturaarca.repository.CondicionIvaRepository;
import com.facturaarca.repository.FacturaRepository;
import com.facturaarca.repository.FacturaVentaRepository;
import com.facturaarca.repository.ListaPrecioArticuloRepository;
import com.facturaarca.repository.PuntoVentaRepository;
import com.facturaarca.repository.TipoMonedaRepository;
import com.facturaarca.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.AuditorAware;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Date;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FacturaServiceTest {

    @Mock private FacturaVentaRepository facturaVentaRepository;
    @Mock private FacturaRepository facturaRepository;
    @Mock private PuntoVentaRepository puntoVentaRepository;
    @Mock private CondicionIvaRepository condicionIvaRepository;
    @Mock private TipoMonedaRepository tipoMonedaRepository;
    @Mock private ClienteRepository clienteRepository;
    @Mock private ListaPrecioArticuloRepository listaPrecioArticuloRepository;
    @Mock private UsuarioRepository usuarioRepository;
    @Mock private AuditorAware<Usuario> auditorAware;
    @Mock private ArcaGateway arcaGateway;
    @Mock private PlatformTransactionManager transactionManager;

    @InjectMocks
    private FacturaService facturaService;

    private PuntoVenta puntoVenta;
    private CondicionIva condicionRi;
    private CondicionIva condicionCf;
    private TipoMoneda pesos;
    private Cliente cliente;
    private ListaPrecioArticulo lpaMouse;
    private Usuario admin;

    @BeforeEach
    void setUp() {
        puntoVenta = PuntoVenta.builder().numero(1).descripcion("Casa Central").build();
        puntoVenta.setId(1L);

        condicionRi = CondicionIva.builder().codigoAfip(1).denominacion("Responsable Inscripto").build();
        condicionRi.setId(1L);

        condicionCf = CondicionIva.builder().codigoAfip(5).denominacion("Consumidor Final").build();
        condicionCf.setId(3L);

        pesos = TipoMoneda.builder().codigoAfip(1).denominacion("Peso Argentino").simbolo("$").build();
        pesos.setId(1L);

        cliente = Cliente.builder().cuitCuil("30-12345678-1").denominacion("Empresa Demo S.A.").build();
        cliente.setId(1L);

        Articulo mouse = Articulo.builder().codigo("ART001").denominacion("Mouse Inalámbrico").build();
        mouse.setId(1L);
        ListaPrecio lp = ListaPrecio.builder().codigo("LP001").denominacion("Lista General").build();
        lp.setId(1L);
        lpaMouse = ListaPrecioArticulo.builder()
                .articulo(mouse)
                .listaPrecio(lp)
                .precioVenta(new BigDecimal("1210.00"))
                .build();
        lpaMouse.setId(10L);

        admin = Usuario.builder().usuario("admin").build();
        admin.setId(1L);
        lenient().when(auditorAware.getCurrentAuditor()).thenReturn(Optional.of(admin));
    }

    @Test
    void crearFacturaCalculaTotalesBigDecimalAgrupaDetallesYRespetaBonificacion() {
        when(puntoVentaRepository.findById(1L)).thenReturn(Optional.of(puntoVenta));
        when(condicionIvaRepository.findById(3L)).thenReturn(Optional.of(condicionCf));
        when(tipoMonedaRepository.findById(1L)).thenReturn(Optional.of(pesos));
        when(listaPrecioArticuloRepository.findById(10L)).thenReturn(Optional.of(lpaMouse));
        when(facturaVentaRepository.save(any(FacturaVenta.class))).thenAnswer(inv -> {
            FacturaVenta f = inv.getArgument(0);
            f.setId(50L);
            return f;
        });

        FacturaVentaRequestDTO request = FacturaVentaRequestDTO.builder()
                .puntoVentaId(1L)
                .condicionIvaId(3L)
                .tipoMonedaId(1L)
                .observaciones("  Factura de prueba  ")
                .detalles(List.of(
                        FacturaVentaDetalleRequestDTO.builder()
                                .listaPrecioArticuloId(10L)
                                .cantidad(2.0)
                                .porcentajeBonificacion(10.0)
                                .build(),
                        FacturaVentaDetalleRequestDTO.builder()
                                .listaPrecioArticuloId(10L)
                                .cantidad(1.0)
                                .porcentajeBonificacion(10.0)
                                .build()
                ))
                .build();

        FacturaVentaDTO creada = facturaService.crearFactura(request);

        // Factura C no discrimina IVA: 3 * 1210.00 * 0.90 = 3267.00; neto = 3267.00; iva = 0.00
        assertThat(creada.getEstado()).isEqualTo(EstadoFactura.BORRADOR);
        assertThat(creada.getClienteDenominacion()).isEqualTo("Consumidor Final");
        assertThat(creada.getDetalles()).hasSize(1);
        assertThat(creada.getDetalles().get(0).getCantidad()).isEqualTo(3.0);
        assertThat(creada.getImporteTotal()).isEqualByComparingTo("3267.00");
        assertThat(creada.getImporteNeto()).isEqualByComparingTo("3267.00");
        assertThat(creada.getImporteIva()).isEqualByComparingTo("0.00");
        assertThat(creada.getObservaciones()).isEqualTo("Factura de prueba");
    }

    @Test
    void crearFacturaExigeClienteSiCondicionNoEsConsumidorFinal() {
        when(puntoVentaRepository.findById(1L)).thenReturn(Optional.of(puntoVenta));
        when(condicionIvaRepository.findById(1L)).thenReturn(Optional.of(condicionRi));
        when(tipoMonedaRepository.findById(1L)).thenReturn(Optional.of(pesos));

        FacturaVentaRequestDTO request = FacturaVentaRequestDTO.builder()
                .puntoVentaId(1L)
                .condicionIvaId(1L)
                .tipoMonedaId(1L)
                .clienteId(null)
                .detalles(List.of(FacturaVentaDetalleRequestDTO.builder().listaPrecioArticuloId(10L).cantidad(1).build()))
                .build();

        assertThatThrownBy(() -> facturaService.crearFactura(request))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void crearFacturaRechazaImporteTotalCeroPorBonificacionTotal() {
        when(puntoVentaRepository.findById(1L)).thenReturn(Optional.of(puntoVenta));
        when(condicionIvaRepository.findById(1L)).thenReturn(Optional.of(condicionRi));
        when(tipoMonedaRepository.findById(1L)).thenReturn(Optional.of(pesos));
        when(clienteRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(listaPrecioArticuloRepository.findById(10L)).thenReturn(Optional.of(lpaMouse));

        FacturaVentaRequestDTO request = FacturaVentaRequestDTO.builder()
                .puntoVentaId(1L)
                .condicionIvaId(1L)
                .tipoMonedaId(1L)
                .clienteId(1L)
                .detalles(List.of(FacturaVentaDetalleRequestDTO.builder()
                        .listaPrecioArticuloId(10L)
                        .cantidad(1)
                        .porcentajeBonificacion(100.0)
                        .build()))
                .build();

        assertThatThrownBy(() -> facturaService.crearFactura(request))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void actualizarSoloPermiteBorradorORechazada() {
        FacturaVenta autorizada = FacturaVenta.builder().estado(EstadoFactura.AUTORIZADA).build();
        autorizada.setId(5L);
        when(facturaVentaRepository.buscarConDetalles(5L)).thenReturn(Optional.of(autorizada));

        FacturaVentaRequestDTO request = FacturaVentaRequestDTO.builder()
                .puntoVentaId(1L).condicionIvaId(3L).tipoMonedaId(1L)
                .detalles(List.of(FacturaVentaDetalleRequestDTO.builder().listaPrecioArticuloId(10L).cantidad(1).build()))
                .build();

        assertThatThrownBy(() -> facturaService.actualizarFactura(5L, request))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void eliminarSoloPermiteBorradorYAnularRespetaEstadosAnulables() {
        FacturaVenta rechazada = FacturaVenta.builder().estado(EstadoFactura.RECHAZADA).build();
        rechazada.setId(6L);
        when(facturaVentaRepository.findById(6L)).thenReturn(Optional.of(rechazada));

        assertThatThrownBy(() -> facturaService.eliminarFactura(6L))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
        verify(facturaVentaRepository, never()).delete(any());

        FacturaVenta borrador = FacturaVenta.builder().estado(EstadoFactura.BORRADOR).build();
        borrador.setId(7L);
        when(facturaVentaRepository.findById(7L)).thenReturn(Optional.of(borrador));
        facturaService.eliminarFactura(7L);
        verify(facturaVentaRepository).delete(borrador);

        FacturaVenta anulada = FacturaVenta.builder().estado(EstadoFactura.ANULADA).build();
        anulada.setId(8L);
        when(facturaVentaRepository.buscarConDetalles(8L)).thenReturn(Optional.of(anulada));
        assertThatThrownBy(() -> facturaService.anularFactura(8L))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.CONFLICT));

        FacturaVenta autorizada = FacturaVenta.builder()
                .estado(EstadoFactura.AUTORIZADA)
                .condicionIva(condicionRi)
                .puntoVenta(puntoVenta)
                .tipoMoneda(pesos)
                .importeTotal(new BigDecimal("1000.00"))
                .build();
        autorizada.setId(9L);
        when(facturaVentaRepository.buscarConDetalles(9L)).thenReturn(Optional.of(autorizada));

        // Una factura AUTORIZADA nunca se anula directamente: solo mediante Nota de Crédito
        assertThatThrownBy(() -> facturaService.anularFactura(9L))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.CONFLICT));

        FacturaVenta rechazadaParaAnular = FacturaVenta.builder()
                .estado(EstadoFactura.RECHAZADA)
                .condicionIva(condicionRi)
                .puntoVenta(puntoVenta)
                .tipoMoneda(pesos)
                .importeTotal(new BigDecimal("1000.00"))
                .build();
        rechazadaParaAnular.setId(10L);
        when(facturaVentaRepository.buscarConDetalles(10L)).thenReturn(Optional.of(rechazadaParaAnular));
        when(facturaVentaRepository.save(rechazadaParaAnular)).thenReturn(rechazadaParaAnular);

        FacturaVentaDTO dtoAnulada = facturaService.anularFactura(10L);
        assertThat(dtoAnulada.getEstado()).isEqualTo(EstadoFactura.ANULADA);
        assertThat(dtoAnulada.getFechaAnulacion()).isNotNull();
    }

    @Test
    void emitirNotaCreditoBloqueaSobreAcreditacionDuplicada() {
        FacturaVenta origen = FacturaVenta.builder()
                .estado(EstadoFactura.AUTORIZADA)
                .tipoComprobante(com.facturaarca.enums.TipoComprobante.FACTURA_C)
                .condicionIva(condicionCf)
                .puntoVenta(puntoVenta)
                .tipoMoneda(pesos)
                .importeTotal(new BigDecimal("1000.00"))
                .build();
        origen.setId(30L);

        when(facturaVentaRepository.buscarConDetalles(30L)).thenReturn(Optional.of(origen));
        when(facturaVentaRepository.sumarNotasCreditoPorComprobanteAsociado(eq(30L), any()))
                .thenReturn(new BigDecimal("1000.00"));

        com.facturaarca.dto.EmitirNotaCreditoRequestDTO req = com.facturaarca.dto.EmitirNotaCreditoRequestDTO.builder()
                .motivo("Duplicada")
                .autorizarInmediatamente(false)
                .build();
        assertThatThrownBy(() -> facturaService.emitirNotaCredito(30L, req))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void parseaCriteriosDeBusquedaYValidaFiltros() {
        when(facturaRepository.buscarFacturasPaginadas(any(), any(), any(), any(), any(), any(), any(), any(), any(Boolean.class), any(), eq(0), eq(20)))
                .thenReturn(RespuestaPaginadaDTO.<com.facturaarca.dto.FacturaVentaListadoDTO>builder().contenido(List.of()).build());

        facturaService.buscarFacturasPaginadas(null, null, null, null, null, "Borrador #15", null, 0, 20);
        verify(facturaRepository).buscarFacturasPaginadas(null, null, null, null, null, 15L, null, null, false, null, 0, 20);

        facturaService.buscarFacturasPaginadas(null, null, null, null, null, "00002-00000042", null, 0, 20);
        verify(facturaRepository).buscarFacturasPaginadas(null, null, null, null, null, null, 2, 42L, false, null, 0, 20);

        facturaService.buscarFacturasPaginadas(null, null, null, null, null, "3-", null, 0, 20);
        verify(facturaRepository).buscarFacturasPaginadas(null, null, null, null, null, null, 3, null, true, null, 0, 20);

        assertThatThrownBy(() -> facturaService.buscarFacturasPaginadas(
                null, null, null, null, null, "#invalido", null, 0, 20))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));

        assertThatThrownBy(() -> facturaService.buscarFacturasPaginadas(
                LocalDate.of(2026, 5, 10), LocalDate.of(2026, 5, 1), null, null, null, null, null, 0, 20))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));

        assertThatThrownBy(() -> facturaService.buscarFacturasPaginadas(
                null, null, null, new BigDecimal("-1"), null, null, null, 0, 20))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void informarArcaAutorizaIndividualmente() {
        FacturaVenta factura = FacturaVenta.builder()
                .estado(EstadoFactura.BORRADOR)
                .puntoVenta(puntoVenta)
                .condicionIva(condicionCf)
                .tipoMoneda(pesos)
                .importeTotal(new BigDecimal("1500.00"))
                .build();
        factura.setId(20L);

        when(facturaVentaRepository.marcarEnProceso(eq(20L), eq(EstadoFactura.EN_PROCESO), any(), any(), any())).thenReturn(1);
        when(facturaVentaRepository.buscarConDetalles(20L)).thenReturn(Optional.of(factura));
        when(arcaGateway.solicitarAutorizacion(factura)).thenReturn(ResultadoAutorizacionArca.builder()
                .autorizado(true)
                .numeroComprobante(10L)
                .fechaEmision(new Date())
                .cae("74123456789012")
                .caeVencimiento(new Date())
                .mensaje("Autorizada en modo simulación")
                .build());
        when(facturaVentaRepository.save(factura)).thenReturn(factura);

        ResultadoAutorizacionDTO res = facturaService.informarArca(20L);

        assertThat(res.getEstado()).isEqualTo(EstadoFactura.AUTORIZADA);
        assertThat(res.getNumero()).isEqualTo(10L);
        assertThat(res.getCae()).isEqualTo("74123456789012");
    }

    @Test
    void informarArcaLoteAislaFallosYContinuaConLasValidas() {
        FacturaVenta yaAutorizada = FacturaVenta.builder().estado(EstadoFactura.AUTORIZADA).build();
        yaAutorizada.setId(1L);

        FacturaVenta fallaGateway = FacturaVenta.builder()
                .estado(EstadoFactura.EN_PROCESO)
                .puntoVenta(puntoVenta)
                .importeTotal(new BigDecimal("2000.00"))
                .build();
        fallaGateway.setId(2L);

        FacturaVenta exitosa = FacturaVenta.builder()
                .estado(EstadoFactura.BORRADOR)
                .puntoVenta(puntoVenta)
                .importeTotal(new BigDecimal("3000.00"))
                .build();
        exitosa.setId(3L);

        when(facturaVentaRepository.marcarEnProceso(eq(1L), eq(EstadoFactura.EN_PROCESO), any(), any(), any())).thenReturn(0);
        when(facturaVentaRepository.buscarConDetalles(1L)).thenReturn(Optional.of(yaAutorizada));
        when(facturaVentaRepository.findById(1L)).thenReturn(Optional.of(yaAutorizada));

        when(facturaVentaRepository.marcarEnProceso(eq(2L), eq(EstadoFactura.EN_PROCESO), any(), any(), any())).thenReturn(1);
        when(facturaVentaRepository.buscarConDetalles(2L)).thenReturn(Optional.of(fallaGateway));
        when(facturaVentaRepository.findById(2L)).thenReturn(Optional.of(fallaGateway));
        when(arcaGateway.solicitarAutorizacion(fallaGateway)).thenThrow(new RuntimeException("Timeout ARCA"));

        when(facturaVentaRepository.marcarEnProceso(eq(3L), eq(EstadoFactura.EN_PROCESO), any(), any(), any())).thenReturn(1);
        when(facturaVentaRepository.buscarConDetalles(3L)).thenReturn(Optional.of(exitosa));
        when(arcaGateway.solicitarAutorizacion(exitosa)).thenReturn(ResultadoAutorizacionArca.builder()
                .autorizado(true)
                .numeroComprobante(11L)
                .fechaEmision(new Date())
                .cae("74999999999999")
                .caeVencimiento(new Date())
                .mensaje("OK")
                .build());
        when(facturaVentaRepository.save(any(FacturaVenta.class))).thenAnswer(inv -> inv.getArgument(0));

        List<ResultadoAutorizacionDTO> resultados = facturaService.informarArcaLote(List.of(1L, 2L, 3L, 3L));

        assertThat(resultados).hasSize(3);
        assertThat(resultados.get(0).getId()).isEqualTo(1L);
        assertThat(resultados.get(0).getEstado()).isEqualTo(EstadoFactura.AUTORIZADA);
        assertThat(resultados.get(0).getMotivoRechazo()).contains("no puede informarse");

        assertThat(resultados.get(1).getId()).isEqualTo(2L);
        assertThat(resultados.get(1).getEstado()).isEqualTo(EstadoFactura.RECHAZADA);

        assertThat(resultados.get(2).getId()).isEqualTo(3L);
        assertThat(resultados.get(2).getEstado()).isEqualTo(EstadoFactura.AUTORIZADA);
        assertThat(resultados.get(2).getNumero()).isEqualTo(11L);
    }
}
