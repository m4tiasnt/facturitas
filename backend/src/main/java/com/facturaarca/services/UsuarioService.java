package com.facturaarca.services;

import com.facturaarca.dto.RespuestaPaginadaDTO;
import com.facturaarca.dto.UsuarioCreateRequestDTO;
import com.facturaarca.dto.UsuarioDTO;
import com.facturaarca.dto.UsuarioResetClaveRequestDTO;
import com.facturaarca.dto.UsuarioUpdateRequestDTO;
import com.facturaarca.entities.Usuario;
import com.facturaarca.enums.RolUsuario;
import com.facturaarca.repository.UsuarioRepository;
import com.facturaarca.util.SqlUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Servicio de gestión de usuarios del sistema (solo ADMIN).
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public RespuestaPaginadaDTO<UsuarioDTO> listarPaginado(
            String busqueda, RolUsuario rol, Boolean activo, int pagina, int tamanio) {
        Pageable pageable = PageRequest.of(Math.max(0, pagina), Math.min(100, Math.max(1, tamanio)));
        String qBusqueda = SqlUtils.escaparLike(busqueda);
        Page<UsuarioDTO> resultado = usuarioRepository.buscarPaginado(qBusqueda, rol, activo, pageable);
        return RespuestaPaginadaDTO.from(resultado);
    }

    public UsuarioDTO obtenerPorId(Long id) {
        return UsuarioDTO.from(buscarUsuarioPorId(id));
    }

    @Transactional
    public UsuarioDTO crear(UsuarioCreateRequestDTO dto) {
        String username = dto.getUsuario().trim();
        String email = normalizarEmail(dto.getEmail());

        if (usuarioRepository.existsByUsuarioIgnoreCase(username)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya existe un usuario registrado con el nombre '" + username + "'");
        }
        if (email != null && usuarioRepository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya existe un usuario registrado con el email '" + email + "'");
        }

        Usuario usuario = Usuario.builder()
                .usuario(username)
                .clave(passwordEncoder.encode(dto.getClave()))
                .nombre(dto.getNombre().trim())
                .apellido(dto.getApellido().trim())
                .email(email)
                .rol(dto.getRol())
                .activo(dto.getActivo() == null || dto.getActivo())
                .build();

        return UsuarioDTO.from(usuarioRepository.save(usuario));
    }

    @Transactional
    public UsuarioDTO actualizar(Long id, UsuarioUpdateRequestDTO dto, Long actorUsuarioId) {
        Usuario usuario = buscarUsuarioPorId(id);

        if (actorUsuarioId != null && actorUsuarioId.equals(id)) {
            if (!Boolean.TRUE.equals(dto.getActivo())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "No podés desactivar tu propio usuario");
            }
            if (dto.getRol() != RolUsuario.ADMIN) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "No podés quitar tu propio rol de administrador");
            }
        }

        String email = normalizarEmail(dto.getEmail());
        if (email != null && usuarioRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya existe otro usuario registrado con el email '" + email + "'");
        }

        usuario.setNombre(dto.getNombre().trim());
        usuario.setApellido(dto.getApellido().trim());
        usuario.setEmail(email);
        usuario.setRol(dto.getRol());
        usuario.setActivo(Boolean.TRUE.equals(dto.getActivo()));

        return UsuarioDTO.from(usuarioRepository.save(usuario));
    }

    @Transactional
    public void resetearClave(Long id, UsuarioResetClaveRequestDTO dto) {
        Usuario usuario = buscarUsuarioPorId(id);
        usuario.setClave(passwordEncoder.encode(dto.getClave()));
        usuarioRepository.save(usuario);
    }

    private Usuario buscarUsuarioPorId(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "El usuario solicitado no existe"));
    }

    private static String normalizarEmail(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim().toLowerCase();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
