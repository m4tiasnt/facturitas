package com.facturaarca.services;

import com.facturaarca.dto.PuntoVentaDTO;
import com.facturaarca.dto.PuntoVentaRequestDTO;
import com.facturaarca.entities.PuntoVenta;
import com.facturaarca.entities.Usuario;
import com.facturaarca.repository.PuntoVentaRepository;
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
class PuntoVentaServiceTest {

    @Mock private PuntoVentaRepository puntoVentaRepository;
    @Mock private AuditorAware<Usuario> auditorAware;

    @InjectMocks
    private PuntoVentaService puntoVentaService;

    @Test
    void crearValidaNumeroUnicoYUsaTipoEmisionPorDefecto() {
        when(puntoVentaRepository.existsByNumero(9)).thenReturn(false);
        when(puntoVentaRepository.save(any(PuntoVenta.class))).thenAnswer(inv -> {
            PuntoVenta pv = inv.getArgument(0);
            pv.setId(8L);
            return pv;
        });

        PuntoVentaDTO creado = puntoVentaService.crear(PuntoVentaRequestDTO.builder()
                .numero(9)
                .descripcion("Sucursal Nueva")
                .domicilioComercial("Av. Colón 123")
                .build());

        assertThat(creado.getId()).isEqualTo(8L);
        assertThat(creado.getNumero()).isEqualTo(9);
        assertThat(creado.getTipoEmision()).isEqualTo("Electronica");
        assertThat(creado.isActivo()).isTrue();
    }

    @Test
    void crearRechazaNumeroDuplicadoCon409() {
        when(puntoVentaRepository.existsByNumero(1)).thenReturn(true);

        assertThatThrownBy(() -> puntoVentaService.crear(PuntoVentaRequestDTO.builder()
                .numero(1).descripcion("Repetido").build()))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void eliminarYRestaurarActualizanEstadoActivo() {
        PuntoVenta pv = PuntoVenta.builder().numero(4).descripcion("Depósito").build();
        pv.setId(4L);
        when(puntoVentaRepository.findById(4L)).thenReturn(Optional.of(pv));
        when(puntoVentaRepository.countByFechaBajaIsNull()).thenReturn(2L);
        when(puntoVentaRepository.save(any(PuntoVenta.class))).thenAnswer(inv -> inv.getArgument(0));

        puntoVentaService.eliminar(4L);
        assertThat(pv.getFechaBaja()).isNotNull();

        PuntoVentaDTO restaurado = puntoVentaService.restaurar(4L);
        assertThat(restaurado.isActivo()).isTrue();
        assertThat(restaurado.getFechaBaja()).isNull();
    }

    @Test
    void eliminarRechazaBajaDelUltimoPuntoDeVentaActivo() {
        PuntoVenta pv = PuntoVenta.builder().numero(1).descripcion("Casa Central").build();
        pv.setId(1L);
        when(puntoVentaRepository.findById(1L)).thenReturn(Optional.of(pv));
        when(puntoVentaRepository.countByFechaBajaIsNull()).thenReturn(1L);

        assertThatThrownBy(() -> puntoVentaService.eliminar(1L))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
    }
}
