package com.facturaarca.services;

import com.facturaarca.dto.RespuestaPaginadaDTO;
import com.facturaarca.dto.UsuarioCreateRequestDTO;
import com.facturaarca.dto.UsuarioDTO;
import com.facturaarca.dto.UsuarioResetClaveRequestDTO;
import com.facturaarca.dto.UsuarioUpdateRequestDTO;
import com.facturaarca.entities.Usuario;
import com.facturaarca.enums.RolUsuario;
import com.facturaarca.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UsuarioService usuarioService;

    @Test
    void listarPaginadoDevuelveDtosSinClave() {
        UsuarioDTO dto = UsuarioDTO.builder()
                .id(1L).usuario("admin").nombre("Admin").apellido("Sistema")
                .email("admin@facturitas.local").rol(RolUsuario.ADMIN).activo(true).build();
        when(usuarioRepository.buscarPaginado(eq("adm!%"), eq(RolUsuario.ADMIN), eq(true), eq(PageRequest.of(0, 10))))
                .thenReturn(new PageImpl<>(List.of(dto), PageRequest.of(0, 10), 1));

        RespuestaPaginadaDTO<UsuarioDTO> res = usuarioService.listarPaginado("adm%", RolUsuario.ADMIN, true, 0, 10);

        assertThat(res.getContenido()).hasSize(1);
        assertThat(res.getContenido().get(0).getUsuario()).isEqualTo("admin");
    }

    @Test
    void crearUsuarioHasheaClaveYNormalizaCampos() {
        UsuarioCreateRequestDTO request = UsuarioCreateRequestDTO.builder()
                .usuario("  nuevoUser  ")
                .clave("secreto123")
                .nombre("  Juan ")
                .apellido(" Pérez ")
                .email("  JUAN@MAIL.COM ")
                .rol(RolUsuario.FACTURADOR)
                .build();

        when(usuarioRepository.existsByUsuarioIgnoreCase("nuevoUser")).thenReturn(false);
        when(usuarioRepository.existsByEmailIgnoreCase("juan@mail.com")).thenReturn(false);
        when(passwordEncoder.encode("secreto123")).thenReturn("$2a$10$hashed");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> {
            Usuario u = inv.getArgument(0);
            u.setId(10L);
            return u;
        });

        UsuarioDTO creado = usuarioService.crear(request);

        assertThat(creado.getId()).isEqualTo(10L);
        assertThat(creado.getUsuario()).isEqualTo("nuevoUser");
        assertThat(creado.getEmail()).isEqualTo("juan@mail.com");
        assertThat(creado.isActivo()).isTrue();

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captor.capture());
        assertThat(captor.getValue().getClave()).isEqualTo("$2a$10$hashed");
    }

    @Test
    void crearUsuarioRechazaUsuarioDuplicadoCon409() {
        UsuarioCreateRequestDTO request = UsuarioCreateRequestDTO.builder()
                .usuario("admin").clave("123456").nombre("A").apellido("B")
                .rol(RolUsuario.ADMIN).build();
        when(usuarioRepository.existsByUsuarioIgnoreCase("admin")).thenReturn(true);

        assertThatThrownBy(() -> usuarioService.crear(request))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void crearUsuarioRechazaEmailDuplicadoCon409() {
        UsuarioCreateRequestDTO request = UsuarioCreateRequestDTO.builder()
                .usuario("otro").clave("123456").nombre("A").apellido("B")
                .email("admin@facturitas.local").rol(RolUsuario.FACTURADOR).build();
        when(usuarioRepository.existsByUsuarioIgnoreCase("otro")).thenReturn(false);
        when(usuarioRepository.existsByEmailIgnoreCase("admin@facturitas.local")).thenReturn(true);

        assertThatThrownBy(() -> usuarioService.crear(request))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void actualizarImpideAutoDesactivacionDeAdmin() {
        Usuario admin = Usuario.builder()
                .usuario("admin").clave("x").nombre("Admin").apellido("Sis")
                .rol(RolUsuario.ADMIN).activo(true).build();
        admin.setId(1L);
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(admin));

        UsuarioUpdateRequestDTO dto = UsuarioUpdateRequestDTO.builder()
                .nombre("Admin").apellido("Sis").email("admin@facturitas.local")
                .rol(RolUsuario.ADMIN).activo(false).build();

        assertThatThrownBy(() -> usuarioService.actualizar(1L, dto, 1L))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void actualizarImpideAutoDegradacionDeRolAdmin() {
        Usuario admin = Usuario.builder()
                .usuario("admin").clave("x").nombre("Admin").apellido("Sis")
                .rol(RolUsuario.ADMIN).activo(true).build();
        admin.setId(1L);
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(admin));

        UsuarioUpdateRequestDTO dto = UsuarioUpdateRequestDTO.builder()
                .nombre("Admin").apellido("Sis").email("admin@facturitas.local")
                .rol(RolUsuario.FACTURADOR).activo(true).build();

        assertThatThrownBy(() -> usuarioService.actualizar(1L, dto, 1L))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void actualizarPermiteModificarOtroUsuarioYResetearClave() {
        Usuario otro = Usuario.builder()
                .usuario("clopez").clave("old").nombre("Carlos").apellido("López")
                .email("clopez@facturitas.local").rol(RolUsuario.FACTURADOR).activo(true).build();
        otro.setId(3L);
        when(usuarioRepository.findById(3L)).thenReturn(Optional.of(otro));
        when(usuarioRepository.existsByEmailIgnoreCaseAndIdNot("carlos@mail.com", 3L)).thenReturn(false);
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));
        when(passwordEncoder.encode("nuevaClave99")).thenReturn("$2a$10$nueva");

        UsuarioUpdateRequestDTO dto = UsuarioUpdateRequestDTO.builder()
                .nombre("Carlos Alberto").apellido("López").email("Carlos@Mail.com")
                .rol(RolUsuario.ADMIN).activo(false).build();

        UsuarioDTO actualizado = usuarioService.actualizar(3L, dto, 1L);
        assertThat(actualizado.getRol()).isEqualTo(RolUsuario.ADMIN);
        assertThat(actualizado.isActivo()).isFalse();
        assertThat(actualizado.getEmail()).isEqualTo("carlos@mail.com");

        usuarioService.resetearClave(3L, new UsuarioResetClaveRequestDTO("nuevaClave99"));
        assertThat(otro.getClave()).isEqualTo("$2a$10$nueva");
    }

    @Test
    void modoDemoProtegeCuentasSemillaContraCambioDeRolDesactivacionYClave() {
        ConfiguracionService configService = org.mockito.Mockito.mock(ConfiguracionService.class);
        when(configService.esUsuarioDemoProtegido("facturador")).thenReturn(true);
        ReflectionTestUtils.setField(usuarioService, "configuracionService", configService);

        Usuario demoUser = Usuario.builder()
                .usuario("facturador").clave("$2a$10$hash").nombre("María").apellido("García")
                .email("facturador@facturitas.local").rol(RolUsuario.FACTURADOR).activo(true).build();
        demoUser.setId(2L);
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(demoUser));

        UsuarioUpdateRequestDTO desactivar = UsuarioUpdateRequestDTO.builder()
                .nombre("María").apellido("García").email("facturador@facturitas.local")
                .rol(RolUsuario.FACTURADOR).activo(false).build();
        assertThatThrownBy(() -> usuarioService.actualizar(2L, desactivar, 1L))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN));

        UsuarioUpdateRequestDTO cambiarRol = UsuarioUpdateRequestDTO.builder()
                .nombre("María").apellido("García").email("facturador@facturitas.local")
                .rol(RolUsuario.CONTADOR).activo(true).build();
        assertThatThrownBy(() -> usuarioService.actualizar(2L, cambiarRol, 1L))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN));

        assertThatThrownBy(() -> usuarioService.resetearClave(2L, new UsuarioResetClaveRequestDTO("otraClave123")))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN));

        assertThatThrownBy(() -> usuarioService.cambiarClavePropia(2L, "facturador123", "otraClave123"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN));
    }
}
