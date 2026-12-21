package com.facturaarca.services;

import com.facturaarca.dto.ActualizacionMasivaPreciosRequestDTO;
import com.facturaarca.dto.ActualizacionMasivaPreciosResponseDTO;
import com.facturaarca.entities.Articulo;
import com.facturaarca.entities.ListaPrecio;
import com.facturaarca.entities.ListaPrecioArticulo;
import com.facturaarca.entities.Usuario;
import com.facturaarca.repository.ListaPrecioArticuloRepository;
import com.facturaarca.repository.ListaPrecioRepository;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ListaPrecioMasivaServiceTest {

    @Mock private ListaPrecioRepository listaPrecioRepository;
    @Mock private ListaPrecioArticuloRepository lpaRepository;
    @Mock private AuditorAware<Usuario> auditorAware;

    private ListaPrecioMasivaService service;

    @BeforeEach
    void setUp() {
        service = new ListaPrecioMasivaService(listaPrecioRepository, lpaRepository, auditorAware);
    }

    @Test
    void dryRunCalculaRedondeoSinPersistirYAplicarPersiste() {
        ListaPrecio lp = ListaPrecio.builder().codigo("LP001").denominacion("Lista General").build();
        lp.setId(1L);
        Articulo art = Articulo.builder().codigo("ART001").denominacion("Mouse").build();
        art.setId(10L);
        ListaPrecioArticulo lpa = ListaPrecioArticulo.builder()
                .articulo(art).listaPrecio(lp).precioVenta(new BigDecimal("1500.00")).build();
        lpa.setId(100L);

        when(listaPrecioRepository.findByIdAndFechaBajaIsNull(1L)).thenReturn(Optional.of(lp));
        when(lpaRepository.buscarActivosPorListaYFiltros(1L, null, null)).thenReturn(List.of(lpa));

        ActualizacionMasivaPreciosResponseDTO preview = service.procesarActualizacionMasiva(
                ActualizacionMasivaPreciosRequestDTO.builder()
                        .listaPrecioId(1L).porcentaje(new BigDecimal("12")).redondeoMultiplo(100).aplicar(false).build());

        assertThat(preview.isAplicado()).isFalse();
        assertThat(preview.getItems()).hasSize(1);
        assertThat(preview.getItems().get(0).getPrecioNuevo()).isEqualByComparingTo("1700.00");
        verify(lpaRepository, never()).save(lpa);

        ActualizacionMasivaPreciosResponseDTO applied = service.procesarActualizacionMasiva(
                ActualizacionMasivaPreciosRequestDTO.builder()
                        .listaPrecioId(1L).porcentaje(new BigDecimal("12")).redondeoMultiplo(100).aplicar(true).build());

        assertThat(applied.isAplicado()).isTrue();
        assertThat(lpa.getPrecioVenta()).isEqualByComparingTo("1700.00");
        verify(lpaRepository).save(lpa);
    }
}
