package com.facturaarca.services;

import com.facturaarca.dto.ClienteDetalleDTO;
import com.facturaarca.dto.ClienteRequestDTO;
import com.facturaarca.entities.Cliente;
import com.facturaarca.entities.CondicionIva;
import com.facturaarca.entities.Contacto;
import com.facturaarca.entities.Domicilio;
import com.facturaarca.entities.Usuario;
import com.facturaarca.repository.ClienteRepository;
import com.facturaarca.repository.CondicionIvaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.AuditorAware;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Date;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClienteServiceTest {

    @Mock
    private ClienteRepository clienteRepository;

    @Mock
    private CondicionIvaRepository condicionIvaRepository;

    @Mock
    private AuditorAware<Usuario> auditorAware;

    @InjectMocks
    private ClienteService clienteService;

    @Test
    void crearNormalizaCuitCreaContactoYDomicilioPorDefectoYAsignaCondicionIva() {
        CondicionIva ri = CondicionIva.builder().codigoAfip(1).denominacion("Responsable Inscripto").build();
        ri.setId(1L);
        Usuario admin = Usuario.builder().usuario("admin").build();
        admin.setId(1L);

        when(clienteRepository.existsByCuitCuil("30-12345678-1")).thenReturn(false);
        when(condicionIvaRepository.findById(1L)).thenReturn(Optional.of(ri));
        when(auditorAware.getCurrentAuditor()).thenReturn(Optional.of(admin));
        when(clienteRepository.save(any(Cliente.class))).thenAnswer(inv -> {
            Cliente c = inv.getArgument(0);
            c.setId(99L);
            return c;
        });

        ClienteRequestDTO request = ClienteRequestDTO.builder()
                .cuitCuil("30123456781")
                .denominacion("  Comercio Sur S.R.L.  ")
                .condicionIvaId(1L)
                .build();

        ClienteDetalleDTO res = clienteService.crear(request);

        assertThat(res.getId()).isEqualTo(99L);
        assertThat(res.getCuitCuil()).isEqualTo("30-12345678-1");
        assertThat(res.getDenominacion()).isEqualTo("Comercio Sur S.R.L.");
        assertThat(res.getCondicionIvaId()).isEqualTo(1L);
        assertThat(res.isActivo()).isTrue();
        assertThat(res.getContacto()).isNotNull();
        assertThat(res.getDomicilio()).isNotNull();
    }

    @Test
    void crearRechazaCuitDuplicadoCon409() {
        when(clienteRepository.existsByCuitCuil("30-12345678-1")).thenReturn(true);

        ClienteRequestDTO request = ClienteRequestDTO.builder()
                .cuitCuil("30-12345678-1")
                .denominacion("Duplicado S.A.")
                .build();

        assertThatThrownBy(() -> clienteService.crear(request))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void actualizarRechazaClienteDadoDeBajaCon409() {
        Cliente inactivo = Cliente.builder()
                .cuitCuil("30-12345678-1")
                .denominacion("Vieja")
                .contacto(new Contacto())
                .domicilio(new Domicilio())
                .build();
        inactivo.setId(5L);
        inactivo.setFechaBaja(new Date());

        when(clienteRepository.buscarDetallePorId(5L)).thenReturn(Optional.of(inactivo));

        ClienteRequestDTO request = ClienteRequestDTO.builder()
                .cuitCuil("30-12345678-1")
                .denominacion("Nueva")
                .build();

        assertThatThrownBy(() -> clienteService.actualizar(5L, request))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void eliminarYRestaurarGestionanFechaYUsuarioBaja() {
        Usuario admin = Usuario.builder().usuario("admin").build();
        admin.setId(1L);

        Cliente cliente = Cliente.builder()
                .cuitCuil("20-12345678-6")
                .denominacion("Juan Gómez")
                .contacto(new Contacto())
                .domicilio(new Domicilio())
                .build();
        cliente.setId(2L);

        when(clienteRepository.buscarDetallePorId(2L)).thenReturn(Optional.of(cliente));
        when(auditorAware.getCurrentAuditor()).thenReturn(Optional.of(admin));
        when(clienteRepository.save(any(Cliente.class))).thenAnswer(inv -> inv.getArgument(0));

        clienteService.eliminar(2L);
        assertThat(cliente.getFechaBaja()).isNotNull();
        assertThat(cliente.getUsuarioBaja()).isEqualTo(admin);
        verify(clienteRepository).save(cliente);

        ClienteDetalleDTO restaurado = clienteService.restaurar(2L);
        assertThat(restaurado.isActivo()).isTrue();
        assertThat(restaurado.getFechaBaja()).isNull();
        assertThat(cliente.getUsuarioBaja()).isNull();
    }
}
