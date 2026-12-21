package com.facturaarca.services;

import com.facturaarca.dto.AuditoriaEventoDTO;
import com.facturaarca.dto.RespuestaPaginadaDTO;
import com.facturaarca.entities.AuditoriaEvento;
import com.facturaarca.entities.Usuario;
import com.facturaarca.repository.AuditoriaEventoRepository;
import com.facturaarca.util.SqlUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuditoriaService {

    private final AuditoriaEventoRepository repository;
    private final AuditorAware<Usuario> auditorAware;
    private final ObjectMapper objectMapper;

    @Transactional
    public void registrar(
            String modulo,
            String accion,
            String entidadTipo,
            Long entidadId,
            String referencia,
            String resumen,
            String severidad,
            Map<String, Object> detalle) {
        Usuario actor = auditorAware != null ? auditorAware.getCurrentAuditor().orElse(null) : null;
        registrarConActor(actor, modulo, accion, entidadTipo, entidadId, referencia, resumen, severidad, detalle);
    }

    @Transactional
    public void registrarConActor(
            Usuario actor,
            String modulo,
            String accion,
            String entidadTipo,
            Long entidadId,
            String referencia,
            String resumen,
            String severidad,
            Map<String, Object> detalle) {
        try {
            String json = null;
            if (detalle != null && !detalle.isEmpty()) {
                json = objectMapper.writeValueAsString(detalle);
            }
            String actorNombre = actor != null ? actor.getUsuario() : "sistema";
            String actorRol = actor != null && actor.getRol() != null ? actor.getRol().name() : null;

            AuditoriaEvento ev = AuditoriaEvento.builder()
                    .fecha(new Date())
                    .usuario(actor)
                    .usuarioNombre(trunc(actorNombre, 120))
                    .usuarioRol(actorRol)
                    .modulo(trunc(modulo, 40))
                    .accion(trunc(accion, 50))
                    .entidadTipo(trunc(entidadTipo, 50))
                    .entidadId(entidadId)
                    .referencia(trunc(referencia, 160))
                    .resumen(trunc(resumen, 500))
                    .detalleJson(json)
                    .severidad(severidad != null ? severidad : "INFO")
                    .build();

            repository.save(ev);
        } catch (Exception ex) {
            log.warn("No se pudo persistir evento de auditoría ({}/{}): {}", modulo, accion, ex.getMessage());
        }
    }

    @Transactional
    public void registrarExterno(
            String actorNombre,
            String actorRol,
            String modulo,
            String accion,
            String entidadTipo,
            Long entidadId,
            String referencia,
            String resumen,
            String severidad,
            Map<String, Object> detalle) {
        try {
            String json = null;
            if (detalle != null && !detalle.isEmpty()) {
                json = objectMapper.writeValueAsString(detalle);
            }
            AuditoriaEvento ev = AuditoriaEvento.builder()
                    .fecha(new Date())
                    .usuario(null)
                    .usuarioNombre(trunc(actorNombre != null ? actorNombre : "Cliente externo", 120))
                    .usuarioRol(trunc(actorRol != null ? actorRol : "EXTERNO", 30))
                    .modulo(trunc(modulo, 40))
                    .accion(trunc(accion, 50))
                    .entidadTipo(trunc(entidadTipo, 50))
                    .entidadId(entidadId)
                    .referencia(trunc(referencia, 160))
                    .resumen(trunc(resumen, 500))
                    .detalleJson(json)
                    .severidad(severidad != null ? severidad : "INFO")
                    .build();
            repository.save(ev);
        } catch (Exception ex) {
            log.warn("No se pudo persistir evento externo de auditoría ({}/{}): {}", modulo, accion, ex.getMessage());
        }
    }

    @Transactional
    public void registrarLogin(Long userId, String username, String rol) {
        try {
            Usuario ref = null;
            if (userId != null) {
                ref = new Usuario();
                ref.setId(userId);
            }
            AuditoriaEvento ev = AuditoriaEvento.builder()
                    .fecha(new Date())
                    .usuario(ref)
                    .usuarioNombre(trunc(username != null ? username : "sistema", 120))
                    .usuarioRol(rol)
                    .modulo("ACCESO")
                    .accion("LOGIN")
                    .entidadTipo("USUARIO")
                    .entidadId(userId)
                    .referencia("@" + (username != null ? username : "sistema"))
                    .resumen("Inició sesión en el sistema")
                    .severidad("INFO")
                    .build();
            repository.save(ev);
        } catch (Exception ex) {
            log.warn("No se pudo persistir evento de login: {}", ex.getMessage());
        }
    }

    public RespuestaPaginadaDTO<AuditoriaEventoDTO> buscar(
            String modulo,
            String accion,
            String severidad,
            Long usuarioId,
            String entidadTipo,
            Long entidadId,
            LocalDate fechaDesde,
            LocalDate fechaHasta,
            String busqueda,
            int pagina,
            int tamanio) {
        Date desde = fechaDesde != null
                ? Date.from(fechaDesde.atStartOfDay(ZoneId.systemDefault()).toInstant())
                : null;
        Date hasta = fechaHasta != null
                ? Date.from(fechaHasta.atTime(LocalTime.MAX).atZone(ZoneId.systemDefault()).toInstant())
                : null;
        String mod = blankToNull(modulo);
        String acc = blankToNull(accion);
        String sev = blankToNull(severidad);
        String entTipo = blankToNull(entidadTipo);
        String q = SqlUtils.escaparLike(busqueda);

        Specification<AuditoriaEvento> spec = (root, query, cb) -> {
            List<Predicate> preds = new ArrayList<>();
            if (mod != null) preds.add(cb.equal(root.get("modulo"), mod));
            if (acc != null) preds.add(cb.equal(root.get("accion"), acc));
            if (sev != null) preds.add(cb.equal(root.get("severidad"), sev));
            if (usuarioId != null) preds.add(cb.equal(root.get("usuario").get("id"), usuarioId));
            if (entTipo != null) preds.add(cb.equal(root.get("entidadTipo"), entTipo));
            if (entidadId != null) preds.add(cb.equal(root.get("entidadId"), entidadId));
            if (desde != null) preds.add(cb.greaterThanOrEqualTo(root.get("fecha"), desde));
            if (hasta != null) preds.add(cb.lessThanOrEqualTo(root.get("fecha"), hasta));
            if (q != null && !q.isEmpty()) {
                String pattern = "%" + q.toLowerCase() + "%";
                preds.add(cb.or(
                        cb.like(cb.lower(root.get("resumen")), pattern, '!'),
                        cb.like(cb.lower(cb.coalesce(root.get("referencia"), "")), pattern, '!'),
                        cb.like(cb.lower(root.get("usuarioNombre")), pattern, '!')
                ));
            }
            return cb.and(preds.toArray(new Predicate[0]));
        };

        PageRequest pr = PageRequest.of(
                Math.max(0, pagina),
                Math.min(100, Math.max(1, tamanio)),
                Sort.by(Sort.Order.desc("fecha"), Sort.Order.desc("id"))
        );
        Page<AuditoriaEventoDTO> page = repository.findAll(spec, pr).map(this::toDTO);

        return RespuestaPaginadaDTO.from(page);
    }

    public List<AuditoriaEventoDTO> listarPorEntidad(String entidadTipo, Long entidadId) {
        return repository.findTop50ByEntidadTipoAndEntidadIdOrderByFechaDescIdDesc(entidadTipo, entidadId)
                .stream()
                .map(this::toDTO)
                .toList();
    }

    public byte[] exportarCsv(
            String modulo,
            String accion,
            String severidad,
            Long usuarioId,
            LocalDate fechaDesde,
            LocalDate fechaHasta,
            String busqueda) {
        return exportarCsv(modulo, accion, severidad, usuarioId, null, null, fechaDesde, fechaHasta, busqueda);
    }

    public byte[] exportarCsv(
            String modulo,
            String accion,
            String severidad,
            Long usuarioId,
            String entidadTipo,
            Long entidadId,
            LocalDate fechaDesde,
            LocalDate fechaHasta,
            String busqueda) {
        Date desde = fechaDesde != null
                ? Date.from(fechaDesde.atStartOfDay(ZoneId.systemDefault()).toInstant())
                : null;
        Date hasta = fechaHasta != null
                ? Date.from(fechaHasta.atTime(LocalTime.MAX).atZone(ZoneId.systemDefault()).toInstant())
                : null;
        String mod = blankToNull(modulo);
        String acc = blankToNull(accion);
        String sev = blankToNull(severidad);
        String entTipo = blankToNull(entidadTipo);
        String q = SqlUtils.escaparLike(busqueda);

        Specification<AuditoriaEvento> spec = (root, query, cb) -> {
            List<Predicate> preds = new ArrayList<>();
            if (mod != null) preds.add(cb.equal(root.get("modulo"), mod));
            if (acc != null) preds.add(cb.equal(root.get("accion"), acc));
            if (sev != null) preds.add(cb.equal(root.get("severidad"), sev));
            if (usuarioId != null) preds.add(cb.equal(root.get("usuario").get("id"), usuarioId));
            if (entTipo != null) preds.add(cb.equal(root.get("entidadTipo"), entTipo));
            if (entidadId != null) preds.add(cb.equal(root.get("entidadId"), entidadId));
            if (desde != null) preds.add(cb.greaterThanOrEqualTo(root.get("fecha"), desde));
            if (hasta != null) preds.add(cb.lessThanOrEqualTo(root.get("fecha"), hasta));
            if (q != null && !q.isEmpty()) {
                String pattern = "%" + q.toLowerCase() + "%";
                preds.add(cb.or(
                        cb.like(cb.lower(root.get("resumen")), pattern, '!'),
                        cb.like(cb.lower(cb.coalesce(root.get("referencia"), "")), pattern, '!'),
                        cb.like(cb.lower(root.get("usuarioNombre")), pattern, '!')
                ));
            }
            return cb.and(preds.toArray(new Predicate[0]));
        };

        PageRequest pr = PageRequest.of(0, 5000, Sort.by(Sort.Order.desc("fecha"), Sort.Order.desc("id")));
        List<AuditoriaEventoDTO> rows = repository.findAll(spec, pr).map(this::toDTO).getContent();

        StringBuilder sb = new StringBuilder();
        sb.append('\uFEFF'); // BOM UTF-8 para abrir perfecto en Excel
        sb.append("Fecha;Usuario;Rol;Módulo;Acción;Severidad;Referencia;Resumen\n");
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");
        for (AuditoriaEventoDTO e : rows) {
            sb.append(csv(e.getFecha() != null ? sdf.format(e.getFecha()) : "")).append(';')
                    .append(csv(e.getUsuarioNombre())).append(';')
                    .append(csv(e.getUsuarioRol())).append(';')
                    .append(csv(e.getModulo())).append(';')
                    .append(csv(e.getAccion())).append(';')
                    .append(csv(e.getSeveridad())).append(';')
                    .append(csv(e.getReferencia())).append(';')
                    .append(csv(e.getResumen())).append('\n');
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private AuditoriaEventoDTO toDTO(AuditoriaEvento e) {
        return AuditoriaEventoDTO.builder()
                .id(e.getId())
                .fecha(e.getFecha())
                .usuarioId(e.getUsuario() != null ? e.getUsuario().getId() : null)
                .usuarioNombre(e.getUsuarioNombre())
                .usuarioRol(e.getUsuarioRol())
                .modulo(e.getModulo())
                .accion(e.getAccion())
                .entidadTipo(e.getEntidadTipo())
                .entidadId(e.getEntidadId())
                .referencia(e.getReferencia())
                .resumen(e.getResumen())
                .detalleJson(e.getDetalleJson())
                .severidad(e.getSeveridad())
                .build();
    }

    private static String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim().toUpperCase();
    }

    private static String trunc(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max);
    }

    private static String csv(String v) {
        if (v == null) return "";
        String clean = v.replace("\r", " ").replace("\n", " ");
        if (!clean.isEmpty()) {
            char first = clean.charAt(0);
            if (first == '=' || first == '+' || first == '-' || first == '@' || first == '\t') {
                clean = "'" + clean;
            }
        }
        clean = clean.replace("\"", "\"\"");
        return "\"" + clean + "\"";
    }
}
