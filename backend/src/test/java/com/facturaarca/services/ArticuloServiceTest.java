package com.facturaarca.services;

import com.facturaarca.dto.ArticuloDetalleDTO;
import com.facturaarca.dto.ArticuloRequestDTO;
import com.facturaarca.entities.Articulo;
import com.facturaarca.entities.ListaPrecio;
import com.facturaarca.entities.ListaPrecioArticulo;
import com.facturaarca.entities.Marca;
import com.facturaarca.entities.Rubro;
import com.facturaarca.entities.Usuario;
import com.facturaarca.repository.ArticuloRepository;
import com.facturaarca.repository.ListaPrecioArticuloRepository;
import com.facturaarca.repository.ListaPrecioRepository;
import com.facturaarca.repository.MarcaRepository;
import com.facturaarca.repository.RubroRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.AuditorAware;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ArticuloServiceTest {

    @Mock private ArticuloRepository articuloRepository;
    @Mock private RubroRepository rubroRepository;
    @Mock private MarcaRepository marcaRepository;
    @Mock private ListaPrecioRepository listaPrecioRepository;
    @Mock private ListaPrecioArticuloRepository listaPrecioArticuloRepository;
    @Mock private AuditorAware<Usuario> auditorAware;

    @InjectMocks
    private ArticuloService articuloService;

    @Test
    void crearArticuloValidaCodigoUnicoYGuardaPrecios() {
        Rubro rubro = Rubro.builder().codigo(1).denominacion("Electrónica").build();
        rubro.setId(1L);
        Marca marca = Marca.builder().codigo(2).denominacion("Samsung").build();
        marca.setId(2L);
        ListaPrecio lp1 = ListaPrecio.builder().codigo("LP001").denominacion("Lista General").build();
        lp1.setId(1L);

        when(articuloRepository.existsByCodigoIgnoreCase("ART999")).thenReturn(false);
        when(rubroRepository.findByIdAndFechaBajaIsNull(1L)).thenReturn(Optional.of(rubro));
        when(marcaRepository.findByIdAndFechaBajaIsNull(2L)).thenReturn(Optional.of(marca));
        when(listaPrecioRepository.findByIdAndFechaBajaIsNull(1L)).thenReturn(Optional.of(lp1));
        when(articuloRepository.save(any(Articulo.class))).thenAnswer(inv -> {
            Articulo a = inv.getArgument(0);
            a.setId(77L);
            return a;
        });
        when(listaPrecioArticuloRepository.save(any(ListaPrecioArticulo.class))).thenAnswer(inv -> {
            ListaPrecioArticulo lpa = inv.getArgument(0);
            lpa.setId(88L);
            return lpa;
        });

        ArticuloRequestDTO request = ArticuloRequestDTO.builder()
                .codigo("ART999")
                .denominacion("Auriculares Pro")
                .rubroId(1L)
                .marcaId(2L)
                .precios(List.of(ArticuloRequestDTO.PrecioItemRequestDTO.builder()
                        .listaPrecioId(1L)
                        .precioVenta(new BigDecimal("19999.99"))
                        .build()))
                .build();

        ArticuloDetalleDTO creado = articuloService.crear(request);

        assertThat(creado.getId()).isEqualTo(77L);
        assertThat(creado.getPrecios()).hasSize(1);
        assertThat(creado.getPrecios().get(0).getPrecioVenta()).isEqualByComparingTo("19999.99");
    }

    @Test
    void crearRechazaCodigoDuplicadoCon409() {
        when(articuloRepository.existsByCodigoIgnoreCase("ART001")).thenReturn(true);

        ArticuloRequestDTO request = ArticuloRequestDTO.builder()
                .codigo("ART001")
                .denominacion("Duplicado")
                .precios(List.of())
                .build();

        assertThatThrownBy(() -> articuloService.crear(request))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void actualizarSincronizaPreciosUpsertYSoftDeleteOmitidos() {
        Articulo articulo = Articulo.builder().codigo("ART001").denominacion("Mouse").build();
        articulo.setId(1L);

        ListaPrecio lp1 = ListaPrecio.builder().codigo("LP001").denominacion("General").build();
        lp1.setId(1L);
        ListaPrecio lp2 = ListaPrecio.builder().codigo("LP002").denominacion("Mayorista").build();
        lp2.setId(2L);
        ListaPrecio lp3 = ListaPrecio.builder().codigo("LP003").denominacion("Empleados").build();
        lp3.setId(3L);

        ListaPrecioArticulo lpa1 = ListaPrecioArticulo.builder().articulo(articulo).listaPrecio(lp1).precioVenta(new BigDecimal("1500.00")).build();
        lpa1.setId(10L);
        ListaPrecioArticulo lpa2 = ListaPrecioArticulo.builder().articulo(articulo).listaPrecio(lp2).precioVenta(new BigDecimal("1200.00")).build();
        lpa2.setId(20L);

        when(articuloRepository.buscarDetallePorId(1L)).thenReturn(Optional.of(articulo));
        when(articuloRepository.existsByCodigoIgnoreCaseAndIdNot("ART001", 1L)).thenReturn(false);
        when(listaPrecioRepository.findByIdAndFechaBajaIsNull(1L)).thenReturn(Optional.of(lp1));
        when(listaPrecioRepository.findByIdAndFechaBajaIsNull(3L)).thenReturn(Optional.of(lp3));
        when(articuloRepository.save(any(Articulo.class))).thenAnswer(inv -> inv.getArgument(0));
        when(listaPrecioArticuloRepository.findByArticuloIdOrderByIdAsc(1L)).thenReturn(List.of(lpa1, lpa2));
        when(listaPrecioArticuloRepository.save(any(ListaPrecioArticulo.class))).thenAnswer(inv -> inv.getArgument(0));

        ArticuloRequestDTO request = ArticuloRequestDTO.builder()
                .codigo("ART001")
                .denominacion("Mouse Actualizado")
                .precios(List.of(
                        ArticuloRequestDTO.PrecioItemRequestDTO.builder().listaPrecioId(1L).precioVenta(new BigDecimal("1800.00")).build(),
                        ArticuloRequestDTO.PrecioItemRequestDTO.builder().listaPrecioId(3L).precioVenta(new BigDecimal("1400.00")).build()
                ))
                .build();

        ArticuloDetalleDTO actualizado = articuloService.actualizar(1L, request);

        assertThat(actualizado.getDenominacion()).isEqualTo("Mouse Actualizado");
        assertThat(actualizado.getPrecios()).hasSize(2);
        assertThat(lpa1.getPrecioVenta()).isEqualByComparingTo("1800.00");
        assertThat(lpa2.getFechaBaja()).isNotNull();
    }
}
