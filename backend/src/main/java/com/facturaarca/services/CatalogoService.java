package com.facturaarca.services;

import com.facturaarca.dto.ArticuloPrecioDTO;
import com.facturaarca.dto.CondicionIvaDTO;
import com.facturaarca.dto.ListaPrecioArticuloDTO;
import com.facturaarca.dto.ListaPrecioDTO;
import com.facturaarca.dto.ListaPrecioRequestDTO;
import com.facturaarca.dto.MarcaDTO;
import com.facturaarca.dto.MarcaRequestDTO;
import com.facturaarca.dto.RespuestaPaginadaDTO;
import com.facturaarca.dto.RubroDTO;
import com.facturaarca.dto.RubroRequestDTO;
import com.facturaarca.dto.TipoMonedaDTO;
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
import com.facturaarca.util.SqlUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Date;
import java.util.List;

/**
 * Servicio de consulta y gestión de catálogos auxiliares (rubros, marcas,
 * listas de precios, búsqueda de artículos en facturación, condiciones de IVA y monedas).
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CatalogoService {

    private static final int MINIMO_CARACTERES_BUSQUEDA = 3;
    private static final int LIMITE_AUTOCOMPLETADO = 15;

    private final ArticuloRepository articuloRepository;
    private final CondicionIvaRepository condicionIvaRepository;
    private final ListaPrecioRepository listaPrecioRepository;
    private final ListaPrecioArticuloRepository listaPrecioArticuloRepository;
    private final TipoMonedaRepository tipoMonedaRepository;
    private final RubroRepository rubroRepository;
    private final MarcaRepository marcaRepository;
    private final AuditorAware<Usuario> auditorAware;

    public List<ListaPrecioDTO> listarListasPrecio() {
        return listaPrecioRepository.findByFechaBajaIsNullOrderByIdAsc().stream()
                .map(CatalogoService::toListaPrecioDTO)
                .toList();
    }

    @Transactional
    public ListaPrecioDTO crearListaPrecio(ListaPrecioRequestDTO dto) {
        String codigo = dto.getCodigo().trim();
        if (listaPrecioRepository.existsByCodigoIgnoreCase(codigo)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya existe una lista de precios con el código '" + codigo + "'");
        }
        Date ahora = new Date();
        Usuario usuario = obtenerUsuarioAuditoria();

        ListaPrecio lp = ListaPrecio.builder()
                .codigo(codigo)
                .denominacion(dto.getDenominacion().trim())
                .build();
        lp.setFechaAlta(ahora);
        lp.setFechaModificacion(ahora);
        if (usuario != null) {
            lp.setUsuarioCarga(usuario);
            lp.setUsuarioModificacion(usuario);
        }
        return toListaPrecioDTO(listaPrecioRepository.save(lp));
    }

    @Transactional
    public ListaPrecioDTO actualizarListaPrecio(Long id, ListaPrecioRequestDTO dto) {
        ListaPrecio lp = listaPrecioRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "La lista de precios solicitada no existe"));
        if (lp.getFechaBaja() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No podés editar una lista de precios dada de baja");
        }
        String codigo = dto.getCodigo().trim();
        if (listaPrecioRepository.existsByCodigoIgnoreCaseAndIdNot(codigo, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya existe otra lista de precios con el código '" + codigo + "'");
        }
        lp.setCodigo(codigo);
        lp.setDenominacion(dto.getDenominacion().trim());
        lp.setFechaModificacion(new Date());
        Usuario usuario = obtenerUsuarioAuditoria();
        if (usuario != null) {
            lp.setUsuarioModificacion(usuario);
        }
        return toListaPrecioDTO(listaPrecioRepository.save(lp));
    }

    public List<RubroDTO> listarRubros() {
        return rubroRepository.findByFechaBajaIsNullOrderByCodigoAscDenominacionAsc().stream()
                .map(CatalogoService::toRubroDTO)
                .toList();
    }

    @Transactional
    public RubroDTO crearRubro(RubroRequestDTO dto) {
        if (rubroRepository.existsByCodigo(dto.getCodigo())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya existe un rubro con el código " + dto.getCodigo());
        }
        Date ahora = new Date();
        Usuario usuario = obtenerUsuarioAuditoria();

        Rubro rubro = Rubro.builder()
                .codigo(dto.getCodigo())
                .denominacion(dto.getDenominacion().trim())
                .build();
        rubro.setFechaAlta(ahora);
        rubro.setFechaModificacion(ahora);
        if (usuario != null) {
            rubro.setUsuarioCarga(usuario);
            rubro.setUsuarioModificacion(usuario);
        }
        return toRubroDTO(rubroRepository.save(rubro));
    }

    @Transactional
    public RubroDTO actualizarRubro(Long id, RubroRequestDTO dto) {
        Rubro rubro = rubroRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "El rubro solicitado no existe"));
        if (rubro.getFechaBaja() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No podés editar un rubro dado de baja");
        }
        if (rubroRepository.existsByCodigoAndIdNot(dto.getCodigo(), id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya existe otro rubro con el código " + dto.getCodigo());
        }
        rubro.setCodigo(dto.getCodigo());
        rubro.setDenominacion(dto.getDenominacion().trim());
        rubro.setFechaModificacion(new Date());
        Usuario usuario = obtenerUsuarioAuditoria();
        if (usuario != null) {
            rubro.setUsuarioModificacion(usuario);
        }
        return toRubroDTO(rubroRepository.save(rubro));
    }

    public List<MarcaDTO> listarMarcas() {
        return marcaRepository.findByFechaBajaIsNullOrderByCodigoAscDenominacionAsc().stream()
                .map(CatalogoService::toMarcaDTO)
                .toList();
    }

    @Transactional
    public MarcaDTO crearMarca(MarcaRequestDTO dto) {
        if (marcaRepository.existsByCodigo(dto.getCodigo())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya existe una marca con el código " + dto.getCodigo());
        }
        Date ahora = new Date();
        Usuario usuario = obtenerUsuarioAuditoria();

        Marca marca = Marca.builder()
                .codigo(dto.getCodigo())
                .denominacion(dto.getDenominacion().trim())
                .build();
        marca.setFechaAlta(ahora);
        marca.setFechaModificacion(ahora);
        if (usuario != null) {
            marca.setUsuarioCarga(usuario);
            marca.setUsuarioModificacion(usuario);
        }
        return toMarcaDTO(marcaRepository.save(marca));
    }

    @Transactional
    public MarcaDTO actualizarMarca(Long id, MarcaRequestDTO dto) {
        Marca marca = marcaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "La marca solicitada no existe"));
        if (marca.getFechaBaja() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No podés editar una marca dada de baja");
        }
        if (marcaRepository.existsByCodigoAndIdNot(dto.getCodigo(), id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya existe otra marca con el código " + dto.getCodigo());
        }
        marca.setCodigo(dto.getCodigo());
        marca.setDenominacion(dto.getDenominacion().trim());
        marca.setFechaModificacion(new Date());
        Usuario usuario = obtenerUsuarioAuditoria();
        if (usuario != null) {
            marca.setUsuarioModificacion(usuario);
        }
        return toMarcaDTO(marcaRepository.save(marca));
    }

    public List<CondicionIvaDTO> listarCondicionesIva() {
        return condicionIvaRepository.findByFechaBajaIsNullOrderByIdAsc().stream()
                .map(ci -> new CondicionIvaDTO(ci.getId(), ci.getCodigoAfip(), ci.getDenominacion()))
                .toList();
    }

    public List<TipoMonedaDTO> listarTiposMoneda() {
        return tipoMonedaRepository.findByFechaBajaIsNullOrderByIdAsc().stream()
                .map(tm -> new TipoMonedaDTO(tm.getId(), tm.getCodigoAfip(), tm.getDenominacion(), tm.getSimbolo()))
                .toList();
    }

    public List<ArticuloPrecioDTO> buscarArticulos(String search, Long listaPrecioId) {
        String q = search != null ? search.trim() : "";
        if (q.length() < MINIMO_CARACTERES_BUSQUEDA) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Ingresá al menos " + MINIMO_CARACTERES_BUSQUEDA + " caracteres para buscar artículos");
        }
        return articuloRepository.buscarPorTermino(
                SqlUtils.escaparLike(q),
                listaPrecioId,
                PageRequest.of(0, LIMITE_AUTOCOMPLETADO));
    }

    public RespuestaPaginadaDTO<ArticuloPrecioDTO> buscarArticulosPaginados(
            Long listaPrecioId, String codigo, String termino, int page, int size) {
        String qCodigo = SqlUtils.escaparLike(codigo);
        String qTermino = SqlUtils.escaparLike(termino);
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(100, Math.max(1, size)));

        Page<ArticuloPrecioDTO> resultado = articuloRepository
                .buscarPaginadoPorListaPrecio(qCodigo, qTermino, listaPrecioId, pageable);

        return RespuestaPaginadaDTO.from(resultado);
    }

    public List<ListaPrecioArticuloDTO> obtenerListasPrecioDeArticulo(Long articuloId) {
        if (!articuloRepository.existsByIdAndFechaBajaIsNull(articuloId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "El artículo solicitado no existe");
        }
        return listaPrecioArticuloRepository.buscarListasPrecioPorArticulo(articuloId);
    }

    private Usuario obtenerUsuarioAuditoria() {
        return auditorAware != null ? auditorAware.getCurrentAuditor().orElse(null) : null;
    }

    private static ListaPrecioDTO toListaPrecioDTO(ListaPrecio lp) {
        return ListaPrecioDTO.builder()
                .id(lp.getId())
                .codigo(lp.getCodigo())
                .denominacion(lp.getDenominacion())
                .activo(lp.getFechaBaja() == null)
                .build();
    }

    private static RubroDTO toRubroDTO(Rubro r) {
        return RubroDTO.builder()
                .id(r.getId())
                .codigo(r.getCodigo())
                .denominacion(r.getDenominacion())
                .activo(r.getFechaBaja() == null)
                .build();
    }

    private static MarcaDTO toMarcaDTO(Marca m) {
        return MarcaDTO.builder()
                .id(m.getId())
                .codigo(m.getCodigo())
                .denominacion(m.getDenominacion())
                .activo(m.getFechaBaja() == null)
                .build();
    }
}
