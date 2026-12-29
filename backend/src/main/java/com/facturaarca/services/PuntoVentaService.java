package com.facturaarca.services;

import com.facturaarca.dto.PuntoVentaDTO;
import com.facturaarca.dto.PuntoVentaRequestDTO;
import com.facturaarca.entities.PuntoVenta;
import com.facturaarca.entities.Usuario;
import com.facturaarca.repository.FacturaVentaRepository;
import com.facturaarca.repository.PuntoVentaRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.AuditorAware;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Date;
import java.util.List;

/**
 * Servicio de consulta y gestión ABM de puntos de venta.
 */
@Service
@Transactional(readOnly = true)
public class PuntoVentaService {

    private static final String TIPO_EMISION_DEFAULT = "Electronica";

    private final PuntoVentaRepository puntoVentaRepository;
    private final AuditorAware<Usuario> auditorAware;
    private final FacturaVentaRepository facturaVentaRepository;

    @Autowired
    public PuntoVentaService(
            PuntoVentaRepository puntoVentaRepository,
            AuditorAware<Usuario> auditorAware,
            FacturaVentaRepository facturaVentaRepository) {
        this.puntoVentaRepository = puntoVentaRepository;
        this.auditorAware = auditorAware;
        this.facturaVentaRepository = facturaVentaRepository;
    }

    /**
     * Constructor de compatibilidad para tests unitarios existentes.
     */
    public PuntoVentaService(PuntoVentaRepository puntoVentaRepository, AuditorAware<Usuario> auditorAware) {
        this(puntoVentaRepository, auditorAware, null);
    }

    public List<PuntoVentaDTO> listar(boolean incluirInactivos) {
        List<PuntoVenta> entidades = incluirInactivos
                ? puntoVentaRepository.findAllByOrderByNumeroAsc()
                : puntoVentaRepository.findByFechaBajaIsNullOrderByNumeroAsc();
        return entidades.stream()
                .map(PuntoVentaService::toDTO)
                .toList();
    }

    @Transactional
    public PuntoVentaDTO crear(PuntoVentaRequestDTO dto) {
        int numero = dto.getNumero();
        if (puntoVentaRepository.existsByNumero(numero)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya existe un punto de venta con el número " + numero);
        }

        Date ahora = new Date();
        Usuario usuario = obtenerUsuarioAuditoria();

        PuntoVenta pv = PuntoVenta.builder()
                .numero(numero)
                .descripcion(dto.getDescripcion().trim())
                .tipoEmision(limpiarTextoODefault(dto.getTipoEmision(), TIPO_EMISION_DEFAULT))
                .domicilioComercial(limpiarTextoOpcional(dto.getDomicilioComercial()))
                .build();
        pv.setFechaAlta(ahora);
        pv.setFechaModificacion(ahora);
        if (usuario != null) {
            pv.setUsuarioCarga(usuario);
            pv.setUsuarioModificacion(usuario);
        }

        return toDTO(puntoVentaRepository.save(pv));
    }

    @Transactional
    public PuntoVentaDTO actualizar(Long id, PuntoVentaRequestDTO dto) {
        PuntoVenta pv = buscarPorId(id);
        if (pv.getFechaBaja() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No podés editar un punto de venta dado de baja. Restauralo primero.");
        }

        int numero = dto.getNumero();
        if (puntoVentaRepository.existsByNumeroAndIdNot(numero, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya existe otro punto de venta con el número " + numero);
        }
        if (pv.getNumero() != numero
                && facturaVentaRepository != null
                && facturaVentaRepository.existsByPuntoVentaIdAndFechaBajaIsNull(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No podés cambiar el número de un punto de venta que ya tiene comprobantes emitidos");
        }

        pv.setNumero(numero);
        pv.setDescripcion(dto.getDescripcion().trim());
        pv.setTipoEmision(limpiarTextoODefault(dto.getTipoEmision(), TIPO_EMISION_DEFAULT));
        pv.setDomicilioComercial(limpiarTextoOpcional(dto.getDomicilioComercial()));
        pv.setFechaModificacion(new Date());
        Usuario usuario = obtenerUsuarioAuditoria();
        if (usuario != null) {
            pv.setUsuarioModificacion(usuario);
        }

        return toDTO(puntoVentaRepository.save(pv));
    }

    @Transactional
    public void eliminar(Long id) {
        PuntoVenta pv = buscarPorId(id);
        if (pv.getFechaBaja() != null) {
            return;
        }
        if (puntoVentaRepository.countByFechaBajaIsNull() <= 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Debe quedar al menos un punto de venta activo para emitir comprobantes");
        }
        Date ahora = new Date();
        Usuario usuario = obtenerUsuarioAuditoria();
        pv.setFechaBaja(ahora);
        pv.setUsuarioBaja(usuario);
        pv.setFechaModificacion(ahora);
        if (usuario != null) {
            pv.setUsuarioModificacion(usuario);
        }
        puntoVentaRepository.save(pv);
    }

    @Transactional
    public PuntoVentaDTO restaurar(Long id) {
        PuntoVenta pv = buscarPorId(id);
        Date ahora = new Date();
        Usuario usuario = obtenerUsuarioAuditoria();
        pv.setFechaBaja(null);
        pv.setUsuarioBaja(null);
        pv.setFechaModificacion(ahora);
        if (usuario != null) {
            pv.setUsuarioModificacion(usuario);
        }
        return toDTO(puntoVentaRepository.save(pv));
    }

    private PuntoVenta buscarPorId(Long id) {
        return puntoVentaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "El punto de venta solicitado no existe"));
    }

    private Usuario obtenerUsuarioAuditoria() {
        return auditorAware != null ? auditorAware.getCurrentAuditor().orElse(null) : null;
    }

    private static String limpiarTextoOpcional(String valor) {
        if (valor == null) {
            return null;
        }
        String trimmed = valor.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static String limpiarTextoODefault(String valor, String fallback) {
        String limpio = limpiarTextoOpcional(valor);
        return limpio != null ? limpio : fallback;
    }

    private static PuntoVentaDTO toDTO(PuntoVenta pv) {
        return PuntoVentaDTO.builder()
                .id(pv.getId())
                .numero(pv.getNumero())
                .descripcion(pv.getDescripcion())
                .tipoEmision(pv.getTipoEmision())
                .domicilioComercial(pv.getDomicilioComercial())
                .activo(pv.getFechaBaja() == null)
                .fechaBaja(pv.getFechaBaja())
                .build();
    }
}
