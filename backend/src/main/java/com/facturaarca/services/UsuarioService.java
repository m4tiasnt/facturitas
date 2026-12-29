package com.facturaarca.services;

import com.facturaarca.dto.RespuestaPaginadaDTO;
import com.facturaarca.dto.UsuarioCreateRequestDTO;
import com.facturaarca.dto.UsuarioDTO;
import com.facturaarca.dto.UsuarioResetClaveRequestDTO;
import com.facturaarca.dto.UsuarioUpdateRequestDTO;
import com.facturaarca.entities.ListaPrecio;
import com.facturaarca.entities.PuntoVenta;
import com.facturaarca.entities.Usuario;
import com.facturaarca.enums.RolUsuario;
import com.facturaarca.repository.ListaPrecioRepository;
import com.facturaarca.repository.PuntoVentaRepository;
import com.facturaarca.repository.UsuarioRepository;
import com.facturaarca.util.SqlUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

@Service
@Transactional(readOnly = true)
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final PuntoVentaRepository puntoVentaRepository;
    private final ListaPrecioRepository listaPrecioRepository;

    @Autowired(required = false)
    private AuditoriaService auditoriaService;

    @Autowired(required = false)
    private ConfiguracionService configuracionService;

    @Autowired
    public UsuarioService(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            PuntoVentaRepository puntoVentaRepository,
            ListaPrecioRepository listaPrecioRepository) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.puntoVentaRepository = puntoVentaRepository;
        this.listaPrecioRepository = listaPrecioRepository;
    }

    /**
     * Constructor de compatibilidad para tests unitarios existentes.
     */
    public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this(usuarioRepository, passwordEncoder, null, null);
    }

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

        PuntoVenta pvDefault = resolverPuntoVentaDefault(dto.getPuntoVentaDefaultId());
        ListaPrecio lpDefault = resolverListaPrecioDefault(dto.getListaPrecioDefaultId());

        Usuario usuario = Usuario.builder()
                .usuario(username)
                .clave(passwordEncoder.encode(dto.getClave()))
                .nombre(dto.getNombre().trim())
                .apellido(dto.getApellido().trim())
                .email(email)
                .rol(dto.getRol())
                .activo(dto.getActivo() == null || dto.getActivo())
                .puntoVentaDefault(pvDefault)
                .listaPrecioDefault(lpDefault)
                .build();

        Usuario saved = usuarioRepository.save(usuario);
        if (auditoriaService != null) {
            auditoriaService.registrar(
                    "USUARIOS", "CREAR", "USUARIO", saved.getId(), "@" + saved.getUsuario(),
                    "Creó usuario @" + saved.getUsuario() + " con rol " + saved.getRol().name(),
                    "IMPORTANTE",
                    Map.of("rol", saved.getRol().name(), "activo", saved.isActivo()));
        }
        return UsuarioDTO.from(saved);
    }

    @Transactional
    public UsuarioDTO actualizar(Long id, UsuarioUpdateRequestDTO dto, Long actorUsuarioId) {
        Usuario usuario = buscarUsuarioPorId(id);

        if (esCuentaDemoProtegida(usuario)) {
            if (!Boolean.TRUE.equals(dto.getActivo())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "En el entorno de demostración no se puede desactivar una cuenta de prueba");
            }
            if (!Objects.equals(usuario.getRol(), dto.getRol())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "En el entorno de demostración no se puede cambiar el rol de una cuenta de prueba");
            }
        }

        if (actorUsuarioId != null && actorUsuarioId.equals(id)) {
            if (!Boolean.TRUE.equals(dto.getActivo())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "No podés desactivar tu propio usuario");
            }
            if (dto.getRol() != RolUsuario.ADMIN) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "No podés quitar tu propio rol de administrador");
            }
        }

        String email = normalizarEmail(dto.getEmail());
        if (email != null && usuarioRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya existe otro usuario registrado con el email '" + email + "'");
        }

        RolUsuario rolAnterior = usuario.getRol();
        boolean activoAnterior = usuario.isActivo();

        usuario.setNombre(dto.getNombre().trim());
        usuario.setApellido(dto.getApellido().trim());
        usuario.setEmail(email);
        usuario.setRol(dto.getRol());
        usuario.setActivo(Boolean.TRUE.equals(dto.getActivo()));

        if (puntoVentaRepository != null) {
            usuario.setPuntoVentaDefault(resolverPuntoVentaDefault(dto.getPuntoVentaDefaultId()));
        }
        if (listaPrecioRepository != null) {
            usuario.setListaPrecioDefault(resolverListaPrecioDefault(dto.getListaPrecioDefaultId()));
        }

        Usuario saved = usuarioRepository.save(usuario);
        if (auditoriaService != null) {
            Map<String, Object> diff = new LinkedHashMap<>();
            if (!Objects.equals(rolAnterior, saved.getRol())) {
                diff.put("rol", Map.of("antes", rolAnterior != null ? rolAnterior.name() : "—", "despues", saved.getRol().name()));
            }
            if (activoAnterior != saved.isActivo()) {
                diff.put("activo", Map.of("antes", activoAnterior ? "Activo" : "Inactivo", "despues", saved.isActivo() ? "Activo" : "Inactivo"));
            }
            boolean critico = !diff.isEmpty();
            auditoriaService.registrar(
                    "USUARIOS", "EDITAR", "USUARIO", saved.getId(), "@" + saved.getUsuario(),
                    "Editó usuario @" + saved.getUsuario() + (critico ? " (cambió permisos o estado)" : ""),
                    critico ? "CRITICO" : "INFO",
                    diff.isEmpty() ? null : diff);
        }
        return UsuarioDTO.from(saved);
    }

    @Transactional
    public void resetearClave(Long id, UsuarioResetClaveRequestDTO dto) {
        Usuario usuario = buscarUsuarioPorId(id);
        if (esCuentaDemoProtegida(usuario)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "En el entorno de demostración no se puede cambiar la contraseña de las cuentas de prueba");
        }
        usuario.setClave(passwordEncoder.encode(dto.getClave()));
        usuarioRepository.save(usuario);
        if (auditoriaService != null) {
            auditoriaService.registrar(
                    "USUARIOS", "RESETEAR_CLAVE", "USUARIO", usuario.getId(), "@" + usuario.getUsuario(),
                    "Restableció la contraseña de @" + usuario.getUsuario(),
                    "CRITICO", null);
        }
    }

    @Transactional
    public void cambiarClavePropia(Long usuarioId, String claveActual, String claveNueva) {
        Usuario usuario = buscarUsuarioPorId(usuarioId);
        if (esCuentaDemoProtegida(usuario)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "En el entorno de demostración no se puede cambiar la contraseña de las cuentas de prueba");
        }
        if (!passwordEncoder.matches(claveActual, usuario.getClave())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La contraseña actual no es correcta");
        }
        if (passwordEncoder.matches(claveNueva, usuario.getClave())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La nueva contraseña debe ser distinta a la actual");
        }
        usuario.setClave(passwordEncoder.encode(claveNueva));
        usuarioRepository.save(usuario);
        if (auditoriaService != null) {
            auditoriaService.registrarConActor(
                    usuario, "ACCESO", "CAMBIAR_CLAVE", "USUARIO", usuario.getId(), "@" + usuario.getUsuario(),
                    "Cambió su propia contraseña de acceso",
                    "IMPORTANTE", null);
        }
    }

    private PuntoVenta resolverPuntoVentaDefault(Long id) {
        if (id == null || puntoVentaRepository == null) return null;
        return puntoVentaRepository.findById(id)
                .filter(p -> p.getFechaBaja() == null)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "El punto de venta por defecto no existe o está inactivo"));
    }

    private ListaPrecio resolverListaPrecioDefault(Long id) {
        if (id == null || listaPrecioRepository == null) return null;
        return listaPrecioRepository.findByIdAndFechaBajaIsNull(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "La lista de precios por defecto no existe o está inactiva"));
    }

    private boolean esCuentaDemoProtegida(Usuario usuario) {
        return configuracionService != null
                && usuario != null
                && configuracionService.esUsuarioDemoProtegido(usuario.getUsuario());
    }

    private Usuario buscarUsuarioPorId(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El usuario solicitado no existe"));
    }

    private static String normalizarEmail(String raw) {
        if (raw == null) return null;
        String trimmed = raw.trim().toLowerCase();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
