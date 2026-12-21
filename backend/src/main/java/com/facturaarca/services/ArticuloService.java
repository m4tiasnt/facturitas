package com.facturaarca.services;

import com.facturaarca.dto.ArticuloDetalleDTO;
import com.facturaarca.dto.ArticuloRequestDTO;
import com.facturaarca.dto.ListaPrecioArticuloDTO;
import com.facturaarca.dto.RespuestaPaginadaDTO;
import com.facturaarca.entities.Articulo;
import com.facturaarca.entities.ListaPrecio;
import com.facturaarca.entities.ListaPrecioArticulo;
import com.facturaarca.entities.Marca;
import com.facturaarca.entities.Rubro;
import com.facturaarca.entities.Usuario;
import com.facturaarca.enums.TipoArticulo;
import com.facturaarca.repository.ArticuloRepository;
import com.facturaarca.repository.ListaPrecioArticuloRepository;
import com.facturaarca.repository.ListaPrecioRepository;
import com.facturaarca.repository.MarcaRepository;
import com.facturaarca.repository.RubroRepository;
import com.facturaarca.util.SqlUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ArticuloService {

    private final ArticuloRepository articuloRepository;
    private final RubroRepository rubroRepository;
    private final MarcaRepository marcaRepository;
    private final ListaPrecioRepository listaPrecioRepository;
    private final ListaPrecioArticuloRepository listaPrecioArticuloRepository;
    private final AuditorAware<Usuario> auditorAware;

    private record PrecioResuelto(ListaPrecio listaPrecio, BigDecimal precioVenta) {}

    public RespuestaPaginadaDTO<ArticuloDetalleDTO> listarGestion(
            String busqueda, Long rubroId, Long marcaId, boolean incluirInactivos, int pagina, int tamanio) {
        return listarGestion(busqueda, rubroId, marcaId, false, incluirInactivos, pagina, tamanio);
    }

    public RespuestaPaginadaDTO<ArticuloDetalleDTO> listarGestion(
            String busqueda, Long rubroId, Long marcaId, boolean soloStockBajo,
            boolean incluirInactivos, int pagina, int tamanio) {
        Pageable pageable = PageRequest.of(Math.max(0, pagina), Math.min(100, Math.max(1, tamanio)));
        String qBusqueda = SqlUtils.escaparLike(busqueda);

        Page<Articulo> paginaArticulos = articuloRepository.buscarGestion(
                qBusqueda, rubroId, marcaId, soloStockBajo, incluirInactivos, pageable);

        List<Long> articuloIds = paginaArticulos.getContent().stream().map(Articulo::getId).toList();
        Map<Long, List<ListaPrecioArticuloDTO>> preciosPorArticulo = cargarPreciosEnLote(articuloIds);

        Page<ArticuloDetalleDTO> dtoPage = paginaArticulos.map(a ->
                convertirADetalleDTO(a, preciosPorArticulo.getOrDefault(a.getId(), List.of())));

        return RespuestaPaginadaDTO.from(dtoPage);
    }

    public ArticuloDetalleDTO obtenerDetalle(Long id) {
        Articulo articulo = buscarArticuloPorId(id);
        List<ListaPrecioArticuloDTO> precios = listaPrecioArticuloRepository.buscarListasPrecioPorArticulo(id);
        return convertirADetalleDTO(articulo, precios != null ? precios : List.of());
    }

    @Transactional
    public ArticuloDetalleDTO crear(ArticuloRequestDTO dto) {
        String codigo = dto.getCodigo().trim();
        String denominacion = dto.getDenominacion().trim();

        if (articuloRepository.existsByCodigoIgnoreCase(codigo)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya existe un artículo registrado con el código '" + codigo + "'");
        }

        Rubro rubro = resolverRubro(dto.getRubroId());
        Marca marca = resolverMarca(dto.getMarcaId());
        List<PrecioResuelto> preciosResueltos = validarYResolverPrecios(dto.getPrecios());

        Date ahora = new Date();
        Usuario usuario = obtenerUsuarioAuditoria();

        TipoArticulo tipo = dto.getTipo() != null ? dto.getTipo() : TipoArticulo.PRODUCTO;
        boolean controlaStock = tipo == TipoArticulo.SERVICIO
                ? false
                : (dto.getControlaStock() != null ? dto.getControlaStock() : true);

        Articulo articulo = Articulo.builder()
                .codigo(codigo)
                .denominacion(denominacion)
                .rubro(rubro)
                .marca(marca)
                .tipo(tipo)
                .controlaStock(controlaStock)
                .stockActual(dto.getStockActual() != null
                        ? dto.getStockActual().setScale(3, RoundingMode.HALF_UP)
                        : BigDecimal.ZERO.setScale(3, RoundingMode.HALF_UP))
                .stockMinimo(dto.getStockMinimo() != null
                        ? dto.getStockMinimo().setScale(3, RoundingMode.HALF_UP)
                        : new BigDecimal("5.000"))
                .unidadMedida(dto.getUnidadMedida() != null && !dto.getUnidadMedida().isBlank()
                        ? dto.getUnidadMedida().trim() : (tipo == TipoArticulo.SERVICIO ? "hs" : "u."))
                .costo(dto.getCosto() != null ? dto.getCosto().setScale(2, RoundingMode.HALF_UP) : null)
                .alicuotaIva(dto.getAlicuotaIva() != null
                        ? dto.getAlicuotaIva().setScale(2, RoundingMode.HALF_UP)
                        : new BigDecimal("21.00"))
                .build();
        articulo.setFechaAlta(ahora);
        articulo.setFechaModificacion(ahora);
        if (usuario != null) {
            articulo.setUsuarioCarga(usuario);
            articulo.setUsuarioModificacion(usuario);
        }

        Articulo guardado = articuloRepository.save(articulo);

        List<ListaPrecioArticuloDTO> preciosDto = new ArrayList<>();
        for (PrecioResuelto item : preciosResueltos) {
            ListaPrecioArticulo lpa = ListaPrecioArticulo.builder()
                    .articulo(guardado)
                    .listaPrecio(item.listaPrecio())
                    .precioVenta(item.precioVenta())
                    .build();
            lpa.setFechaAlta(ahora);
            lpa.setFechaModificacion(ahora);
            if (usuario != null) {
                lpa.setUsuarioCarga(usuario);
                lpa.setUsuarioModificacion(usuario);
            }
            ListaPrecioArticulo lpaGuardado = listaPrecioArticuloRepository.save(lpa);
            preciosDto.add(ListaPrecioArticuloDTO.builder()
                    .id(lpaGuardado.getId())
                    .listaPrecioId(item.listaPrecio().getId())
                    .listaPrecio(item.listaPrecio().getDenominacion())
                    .precioVenta(lpaGuardado.getPrecioVenta())
                    .build());
        }

        return convertirADetalleDTO(guardado, preciosDto);
    }

    @Transactional
    public ArticuloDetalleDTO actualizar(Long id, ArticuloRequestDTO dto) {
        Articulo articulo = buscarArticuloPorId(id);
        if (articulo.getFechaBaja() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No podés editar un artículo dado de baja. Restauralo primero.");
        }

        String codigo = dto.getCodigo().trim();
        String denominacion = dto.getDenominacion().trim();

        if (articuloRepository.existsByCodigoIgnoreCaseAndIdNot(codigo, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya existe otro artículo registrado con el código '" + codigo + "'");
        }

        Rubro rubro = resolverRubro(dto.getRubroId());
        Marca marca = resolverMarca(dto.getMarcaId());
        List<PrecioResuelto> preciosResueltos = validarYResolverPrecios(dto.getPrecios());

        Date ahora = new Date();
        Usuario usuario = obtenerUsuarioAuditoria();

        articulo.setCodigo(codigo);
        articulo.setDenominacion(denominacion);
        articulo.setRubro(rubro);
        articulo.setMarca(marca);
        if (dto.getTipo() != null) articulo.setTipo(dto.getTipo());
        if (articulo.getTipo() == TipoArticulo.SERVICIO) {
            articulo.setControlaStock(false);
        } else if (dto.getControlaStock() != null) {
            articulo.setControlaStock(dto.getControlaStock());
        }
        if (dto.getStockMinimo() != null) articulo.setStockMinimo(dto.getStockMinimo().setScale(3, RoundingMode.HALF_UP));
        if (dto.getUnidadMedida() != null && !dto.getUnidadMedida().isBlank()) {
            articulo.setUnidadMedida(dto.getUnidadMedida().trim());
        }
        if (dto.getCosto() != null) articulo.setCosto(dto.getCosto().setScale(2, RoundingMode.HALF_UP));
        if (dto.getAlicuotaIva() != null) articulo.setAlicuotaIva(dto.getAlicuotaIva().setScale(2, RoundingMode.HALF_UP));
        articulo.setFechaModificacion(ahora);
        if (usuario != null) {
            articulo.setUsuarioModificacion(usuario);
        }
        Articulo guardado = articuloRepository.save(articulo);

        List<ListaPrecioArticuloDTO> preciosActivos = sincronizarPrecios(guardado, preciosResueltos, ahora, usuario);
        return convertirADetalleDTO(guardado, preciosActivos);
    }

    @Transactional
    public void eliminar(Long id) {
        Articulo articulo = buscarArticuloPorId(id);
        if (articulo.getFechaBaja() != null) return;
        Date ahora = new Date();
        Usuario usuario = obtenerUsuarioAuditoria();
        articulo.setFechaBaja(ahora);
        articulo.setUsuarioBaja(usuario);
        articulo.setFechaModificacion(ahora);
        if (usuario != null) articulo.setUsuarioModificacion(usuario);
        articuloRepository.save(articulo);
    }

    @Transactional
    public ArticuloDetalleDTO restaurar(Long id) {
        Articulo articulo = buscarArticuloPorId(id);
        Date ahora = new Date();
        Usuario usuario = obtenerUsuarioAuditoria();
        articulo.setFechaBaja(null);
        articulo.setUsuarioBaja(null);
        articulo.setFechaModificacion(ahora);
        if (usuario != null) articulo.setUsuarioModificacion(usuario);
        Articulo guardado = articuloRepository.save(articulo);
        List<ListaPrecioArticuloDTO> precios = listaPrecioArticuloRepository.buscarListasPrecioPorArticulo(id);
        return convertirADetalleDTO(guardado, precios != null ? precios : List.of());
    }

    private List<ListaPrecioArticuloDTO> sincronizarPrecios(
            Articulo articulo, List<PrecioResuelto> preciosResueltos, Date ahora, Usuario usuario) {
        List<ListaPrecioArticulo> existentes = listaPrecioArticuloRepository.findByArticuloIdOrderByIdAsc(articulo.getId());

        Map<Long, ListaPrecioArticulo> porListaId = new LinkedHashMap<>();
        for (ListaPrecioArticulo lpa : existentes) {
            if (lpa.getListaPrecio() == null || lpa.getListaPrecio().getId() == null) continue;
            Long lpId = lpa.getListaPrecio().getId();
            ListaPrecioArticulo previo = porListaId.get(lpId);
            if (previo == null || (previo.getFechaBaja() != null && lpa.getFechaBaja() == null)) {
                porListaId.put(lpId, lpa);
            }
        }

        Set<Long> listasEnviadas = new HashSet<>();
        List<ListaPrecioArticuloDTO> resultado = new ArrayList<>();

        for (PrecioResuelto item : preciosResueltos) {
            Long lpId = item.listaPrecio().getId();
            listasEnviadas.add(lpId);

            ListaPrecioArticulo entidad = porListaId.get(lpId);
            if (entidad == null) {
                entidad = ListaPrecioArticulo.builder()
                        .articulo(articulo)
                        .listaPrecio(item.listaPrecio())
                        .precioVenta(item.precioVenta())
                        .build();
                entidad.setFechaAlta(ahora);
                if (usuario != null) entidad.setUsuarioCarga(usuario);
            } else {
                entidad.setPrecioVenta(item.precioVenta());
                entidad.setFechaBaja(null);
                entidad.setUsuarioBaja(null);
            }
            entidad.setFechaModificacion(ahora);
            if (usuario != null) entidad.setUsuarioModificacion(usuario);

            ListaPrecioArticulo guardada = listaPrecioArticuloRepository.save(entidad);
            resultado.add(ListaPrecioArticuloDTO.builder()
                    .id(guardada.getId())
                    .listaPrecioId(lpId)
                    .listaPrecio(item.listaPrecio().getDenominacion())
                    .precioVenta(guardada.getPrecioVenta())
                    .build());
        }

        for (ListaPrecioArticulo lpa : existentes) {
            Long lpId = lpa.getListaPrecio() != null ? lpa.getListaPrecio().getId() : null;
            if (lpa.getFechaBaja() == null && (lpId == null || !listasEnviadas.contains(lpId))) {
                lpa.setFechaBaja(ahora);
                lpa.setUsuarioBaja(usuario);
                lpa.setFechaModificacion(ahora);
                if (usuario != null) lpa.setUsuarioModificacion(usuario);
                listaPrecioArticuloRepository.save(lpa);
            }
        }

        return resultado;
    }

    private List<PrecioResuelto> validarYResolverPrecios(List<ArticuloRequestDTO.PrecioItemRequestDTO> items) {
        if (items == null || items.isEmpty()) return List.of();
        Set<Long> listasVistas = new HashSet<>();
        List<PrecioResuelto> resueltos = new ArrayList<>(items.size());

        for (ArticuloRequestDTO.PrecioItemRequestDTO item : items) {
            Long lpId = item.getListaPrecioId();
            if (!listasVistas.add(lpId)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "No podés repetir la misma lista de precios para el mismo artículo");
            }
            BigDecimal precioEscalado = item.getPrecioVenta() != null
                    ? item.getPrecioVenta().setScale(2, RoundingMode.HALF_UP) : null;
            if (precioEscalado == null || precioEscalado.compareTo(BigDecimal.ZERO) <= 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "El precio de venta debe ser mayor a cero");
            }
            ListaPrecio listaPrecio = listaPrecioRepository.findByIdAndFechaBajaIsNull(lpId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "La lista de precios seleccionada (ID " + lpId + ") no existe"));
            resueltos.add(new PrecioResuelto(listaPrecio, precioEscalado));
        }
        return resueltos;
    }

    private Map<Long, List<ListaPrecioArticuloDTO>> cargarPreciosEnLote(List<Long> articuloIds) {
        Map<Long, List<ListaPrecioArticuloDTO>> mapa = new HashMap<>();
        if (articuloIds == null || articuloIds.isEmpty()) return mapa;
        List<Object[]> filas = listaPrecioArticuloRepository.buscarPreciosActivosPorArticulos(articuloIds);
        if (filas == null) return mapa;
        for (Object[] fila : filas) {
            mapa.computeIfAbsent((Long) fila[0], k -> new ArrayList<>())
                    .add(new ListaPrecioArticuloDTO((Long) fila[1], (Long) fila[2], (String) fila[3], (BigDecimal) fila[4]));
        }
        return mapa;
    }

    private Articulo buscarArticuloPorId(Long id) {
        return articuloRepository.buscarDetallePorId(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El artículo solicitado no existe"));
    }

    private Rubro resolverRubro(Long rubroId) {
        if (rubroId == null) return null;
        return rubroRepository.findByIdAndFechaBajaIsNull(rubroId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "El rubro seleccionado no existe"));
    }

    private Marca resolverMarca(Long marcaId) {
        if (marcaId == null) return null;
        return marcaRepository.findByIdAndFechaBajaIsNull(marcaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "La marca seleccionada no existe"));
    }

    private Usuario obtenerUsuarioAuditoria() {
        return auditorAware != null ? auditorAware.getCurrentAuditor().orElse(null) : null;
    }

    private static boolean puedeVerCostoActual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth.getAuthorities() == null || auth.getAuthorities().isEmpty()) {
            return true;
        }
        return auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()) || "ROLE_ENCARGADO".equals(a.getAuthority()));
    }

    private ArticuloDetalleDTO convertirADetalleDTO(Articulo a, List<ListaPrecioArticuloDTO> precios) {
        Rubro rubro = a.getRubro();
        Marca marca = a.getMarca();
        return ArticuloDetalleDTO.builder()
                .id(a.getId())
                .codigo(a.getCodigo())
                .denominacion(a.getDenominacion())
                .rubroId(rubro != null ? rubro.getId() : null)
                .rubroDenominacion(rubro != null ? rubro.getDenominacion() : null)
                .marcaId(marca != null ? marca.getId() : null)
                .marcaDenominacion(marca != null ? marca.getDenominacion() : null)
                .tipo(a.getTipo() != null ? a.getTipo() : TipoArticulo.PRODUCTO)
                .controlaStock(a.isControlaStock())
                .stockActual(a.getStockActual())
                .stockMinimo(a.getStockMinimo())
                .stockBajo(a.tieneStockBajo())
                .unidadMedida(a.getUnidadMedida())
                .costo(puedeVerCostoActual() ? a.getCosto() : null)
                .alicuotaIva(a.getAlicuotaIva())
                .activo(a.getFechaBaja() == null)
                .fechaBaja(a.getFechaBaja())
                .precios(precios)
                .build();
    }
}
