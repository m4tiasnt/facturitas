package com.facturaarca.services;

import com.facturaarca.dto.ListaPrecioDTO;
import com.facturaarca.dto.ListaPrecioRequestDTO;
import com.facturaarca.dto.MarcaDTO;
import com.facturaarca.dto.MarcaRequestDTO;
import com.facturaarca.dto.RubroDTO;
import com.facturaarca.dto.RubroRequestDTO;
import com.facturaarca.entities.ListaPrecio;
import com.facturaarca.entities.Marca;
import com.facturaarca.entities.Rubro;
import com.facturaarca.entities.Usuario;
import com.facturaarca.repository.ArticuloRepository;
import com.facturaarca.repository.CondicionIvaRepository;
import com.facturaarca.repository.ListaPrecioArticuloRepository;
import com.facturaarca.repository.ListaPrecioRepository;
import com.facturaarca.repository.MarcaRepository;
import com.facturaarca.repository.RubroRepository;
import com.facturaarca.repository.TipoMonedaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.AuditorAware;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CatalogoServiceTest {

    @Mock private ArticuloRepository articuloRepository;
    @Mock private CondicionIvaRepository condicionIvaRepository;
    @Mock private ListaPrecioRepository listaPrecioRepository;
    @Mock private ListaPrecioArticuloRepository listaPrecioArticuloRepository;
    @Mock private TipoMonedaRepository tipoMonedaRepository;
    @Mock private RubroRepository rubroRepository;
    @Mock private MarcaRepository marcaRepository;
    @Mock private AuditorAware<Usuario> auditorAware;

    @InjectMocks
    private CatalogoService catalogoService;

    @Test
    void crearYActualizarRubroValidaCodigoUnico() {
        when(rubroRepository.existsByCodigo(10)).thenReturn(false);
        when(rubroRepository.save(any(Rubro.class))).thenAnswer(inv -> {
            Rubro r = inv.getArgument(0);
            r.setId(8L);
            return r;
        });

        RubroDTO creado = catalogoService.crearRubro(new RubroRequestDTO(10, "  Servicios  "));
        assertThat(creado.getId()).isEqualTo(8L);
        assertThat(creado.getDenominacion()).isEqualTo("Servicios");

        Rubro existente = Rubro.builder().codigo(10).denominacion("Servicios").build();
        existente.setId(8L);
        when(rubroRepository.findById(8L)).thenReturn(Optional.of(existente));
        when(rubroRepository.existsByCodigoAndIdNot(1, 8L)).thenReturn(true);

        assertThatThrownBy(() -> catalogoService.actualizarRubro(8L, new RubroRequestDTO(1, "Otro")))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void crearMarcaRechazaCodigoDuplicadoCon409() {
        when(marcaRepository.existsByCodigo(2)).thenReturn(true);

        assertThatThrownBy(() -> catalogoService.crearMarca(new MarcaRequestDTO(2, "Samsung")))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void crearYActualizarListaPrecioValidaCodigoUnico() {
        when(listaPrecioRepository.existsByCodigoIgnoreCase("LP004")).thenReturn(false);
        when(listaPrecioRepository.save(any(ListaPrecio.class))).thenAnswer(inv -> {
            ListaPrecio lp = inv.getArgument(0);
            lp.setId(4L);
            return lp;
        });

        ListaPrecioDTO creada = catalogoService.crearListaPrecio(new ListaPrecioRequestDTO("  LP004 ", "Lista VIP "));
        assertThat(creada.getId()).isEqualTo(4L);
        assertThat(creada.getCodigo()).isEqualTo("LP004");
        assertThat(creada.getDenominacion()).isEqualTo("Lista VIP");

        when(listaPrecioRepository.existsByCodigoIgnoreCase("LP001")).thenReturn(true);
        assertThatThrownBy(() -> catalogoService.crearListaPrecio(new ListaPrecioRequestDTO("LP001", "Dup")))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void buscarArticulosRequiereMinimo3CaracteresYListasPrecioValidaArticuloActivo() {
        assertThatThrownBy(() -> catalogoService.buscarArticulos("ab", 1L))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));

        when(articuloRepository.existsByIdAndFechaBajaIsNull(99L)).thenReturn(false);
        assertThatThrownBy(() -> catalogoService.obtenerListasPrecioDeArticulo(99L))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    }
}
