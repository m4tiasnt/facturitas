package com.facturaarca.services;

import com.facturaarca.dto.AjusteStockRequestDTO;
import com.facturaarca.dto.MovimientoStockDTO;
import com.facturaarca.entities.Articulo;
import com.facturaarca.entities.FacturaVenta;
import com.facturaarca.entities.FacturaVentaDetalle;
import com.facturaarca.entities.ListaPrecioArticulo;
import com.facturaarca.entities.MovimientoStock;
import com.facturaarca.entities.PuntoVenta;
import com.facturaarca.entities.Usuario;
import com.facturaarca.enums.TipoComprobante;
import com.facturaarca.enums.TipoMovimientoStock;
import com.facturaarca.repository.ArticuloRepository;
import com.facturaarca.repository.MovimientoStockRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.AuditorAware;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StockServiceTest {

    @Mock private ArticuloRepository articuloRepository;
    @Mock private MovimientoStockRepository movimientoStockRepository;
    @Mock private AuditorAware<Usuario> auditorAware;

    private StockService stockService;

    @BeforeEach
    void setUp() {
        stockService = new StockService(articuloRepository, movimientoStockRepository, auditorAware);
    }

    @Test
    void ingresoYEgresoManualActualizanStockYCreanMovimiento() {
        Articulo art = Articulo.builder()
                .codigo("ART001").denominacion("Mouse")
                .controlaStock(true).stockActual(new BigDecimal("10.000")).unidadMedida("u.")
                .build();
        art.setId(1L);

        when(articuloRepository.findById(1L)).thenReturn(Optional.of(art));
        when(articuloRepository.save(any(Articulo.class))).thenAnswer(inv -> inv.getArgument(0));
        when(movimientoStockRepository.save(any(MovimientoStock.class))).thenAnswer(inv -> {
            MovimientoStock m = inv.getArgument(0);
            m.setId(100L);
            return m;
        });

        MovimientoStockDTO res = stockService.registrarMovimientoManual(AjusteStockRequestDTO.builder()
                .articuloId(1L).tipo(TipoMovimientoStock.INGRESO).cantidad(new BigDecimal("5")).motivo("Compra").build());

        assertThat(res.getStockAnterior()).isEqualByComparingTo("10.000");
        assertThat(res.getStockPosterior()).isEqualByComparingTo("15.000");
        assertThat(art.getStockActual()).isEqualByComparingTo("15.000");
    }

    @Test
    void rechazaMovimientoEnServicioSinControlDeStock() {
        Articulo srv = Articulo.builder().codigo("SRV01").denominacion("Soporte").controlaStock(false).build();
        srv.setId(2L);
        when(articuloRepository.findById(2L)).thenReturn(Optional.of(srv));

        assertThatThrownBy(() -> stockService.registrarMovimientoManual(AjusteStockRequestDTO.builder()
                .articuloId(2L).tipo(TipoMovimientoStock.INGRESO).cantidad(BigDecimal.ONE).build()))
                .isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void facturaAutorizadaDescuentaYNotaCreditoReintegra() {
        Articulo art = Articulo.builder()
                .codigo("ART001").denominacion("Mouse")
                .controlaStock(true).stockActual(new BigDecimal("10.000")).unidadMedida("u.")
                .build();
        ListaPrecioArticulo lpa = ListaPrecioArticulo.builder().articulo(art).precioVenta(new BigDecimal("1500.00")).build();
        PuntoVenta pv = PuntoVenta.builder().numero(1).build();

        FacturaVenta fc = FacturaVenta.builder().tipoComprobante(TipoComprobante.FACTURA_C).puntoVenta(pv).numero(1L).build();
        fc.addDetalle(FacturaVentaDetalle.builder().listaPrecioArticulo(lpa).cantidad(3).build());

        when(articuloRepository.save(any(Articulo.class))).thenAnswer(inv -> inv.getArgument(0));
        when(movimientoStockRepository.save(any(MovimientoStock.class))).thenAnswer(inv -> inv.getArgument(0));

        stockService.aplicarImpactoComprobanteAutorizado(fc, null);
        assertThat(art.getStockActual()).isEqualByComparingTo("7.000");

        FacturaVenta nc = FacturaVenta.builder().tipoComprobante(TipoComprobante.NOTA_CREDITO_C).puntoVenta(pv).numero(1L).build();
        nc.addDetalle(FacturaVentaDetalle.builder().listaPrecioArticulo(lpa).cantidad(3).build());

        stockService.aplicarImpactoComprobanteAutorizado(nc, null);
        assertThat(art.getStockActual()).isEqualByComparingTo("10.000");
    }
}
