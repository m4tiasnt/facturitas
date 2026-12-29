package com.facturaarca.services;

import com.facturaarca.arca.ArcaGateway;
import com.facturaarca.dto.ConfiguracionEmisorDTO;
import com.facturaarca.dto.ConfiguracionEmisorRequestDTO;
import com.facturaarca.entities.ConfiguracionEmisor;
import com.facturaarca.repository.ConfiguracionEmisorRepository;
import com.facturaarca.repository.ListaPrecioRepository;
import com.facturaarca.repository.PuntoVentaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConfiguracionServiceTest {

    @Mock private ConfiguracionEmisorRepository configRepository;
    @Mock private PuntoVentaRepository puntoVentaRepository;
    @Mock private ListaPrecioRepository listaPrecioRepository;
    @Mock private ArcaGateway arcaGateway;

    private ConfiguracionService service;

    @BeforeEach
    void setUp() {
        service = new ConfiguracionService(configRepository, puntoVentaRepository, listaPrecioRepository, arcaGateway);
    }

    @Test
    void actualizarPermiteResponsableInscriptoSinDatosMonotributo() {
        ConfiguracionEmisor existing = ConfiguracionEmisor.builder()
                .nombreFantasia("Facturitas")
                .razonSocial("Martín Alejandro Gómez")
                .cuit("20-30456781-4")
                .condicionIva("MONOTRIBUTO")
                .categoriaMonotributo("E")
                .topeAnualMonotributo(new BigDecimal("26977793.00"))
                .build();
        existing.setId(1L);

        when(configRepository.findSingleton()).thenReturn(Optional.of(existing));
        when(configRepository.save(any(ConfiguracionEmisor.class))).thenAnswer(inv -> inv.getArgument(0));

        ConfiguracionEmisorRequestDTO req = ConfiguracionEmisorRequestDTO.builder()
                .nombreFantasia("Estudio Sur")
                .razonSocial("Estudio Sur S.R.L.")
                .cuit("20304567814")
                .condicionIva("RESPONSABLE_INSCRIPTO")
                .categoriaMonotributo(null)
                .topeAnualMonotributo(null)
                .build();

        ConfiguracionEmisorDTO res = service.actualizar(req);

        assertThat(res.getCondicionIva()).isEqualTo("RESPONSABLE_INSCRIPTO");
        assertThat(res.getCuit()).isEqualTo("20-30456781-4");
        assertThat(res.getCategoriaMonotributo()).isNull();
        assertThat(res.getTopeAnualMonotributo()).isNull();
    }

    @Test
    void actualizarRechazaCuitConDigitoVerificadorInvalido() {
        ConfiguracionEmisorRequestDTO req = ConfiguracionEmisorRequestDTO.builder()
                .nombreFantasia("Facturitas")
                .razonSocial("Demo")
                .cuit("20-12345678-9")
                .condicionIva("MONOTRIBUTO")
                .categoriaMonotributo("E")
                .topeAnualMonotributo(new BigDecimal("26977793.00"))
                .build();

        assertThatThrownBy(() -> service.actualizar(req))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void actualizarExigeCategoriaYTopeCuandoEsMonotributo() {
        ConfiguracionEmisor existing = ConfiguracionEmisor.builder()
                .cuit("20-30456781-4")
                .condicionIva("RESPONSABLE_INSCRIPTO")
                .build();
        existing.setId(1L);
        when(configRepository.findSingleton()).thenReturn(Optional.of(existing));

        ConfiguracionEmisorRequestDTO req = ConfiguracionEmisorRequestDTO.builder()
                .nombreFantasia("Facturitas")
                .razonSocial("Demo")
                .cuit("20-30456781-4")
                .condicionIva("MONOTRIBUTO")
                .categoriaMonotributo("")
                .topeAnualMonotributo(null)
                .build();

        assertThatThrownBy(() -> service.actualizar(req))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void actualizarBloqueaCambiosCuandoModoDemoEstaActivo() {
        ReflectionTestUtils.setField(service, "demoModeEnabled", true);
        when(arcaGateway.getModoOperacion()).thenReturn("SIMULACION");

        ConfiguracionEmisorRequestDTO req = ConfiguracionEmisorRequestDTO.builder()
                .nombreFantasia("Hackeado")
                .razonSocial("Hackeado S.A.")
                .cuit("20-30456781-4")
                .condicionIva("MONOTRIBUTO")
                .categoriaMonotributo("E")
                .topeAnualMonotributo(new BigDecimal("26977793.00"))
                .build();

        assertThatThrownBy(() -> service.actualizar(req))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN));
        assertThat(service.esUsuarioDemoProtegido("admin")).isTrue();
        assertThat(service.esUsuarioDemoProtegido("FACTURADOR")).isTrue();
        assertThat(service.esUsuarioDemoProtegido("clopez")).isFalse();
    }
}
