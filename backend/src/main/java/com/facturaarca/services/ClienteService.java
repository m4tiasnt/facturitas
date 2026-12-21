package com.facturaarca.services;

import com.facturaarca.dto.ClienteDTO;
import com.facturaarca.dto.ClienteDetalleDTO;
import com.facturaarca.dto.ClienteRequestDTO;
import com.facturaarca.dto.ContactoDTO;
import com.facturaarca.dto.DomicilioDTO;
import com.facturaarca.dto.RespuestaPaginadaDTO;
import com.facturaarca.entities.Cliente;
import com.facturaarca.entities.CondicionIva;
import com.facturaarca.entities.Contacto;
import com.facturaarca.entities.Domicilio;
import com.facturaarca.entities.ListaPrecio;
import com.facturaarca.entities.Usuario;
import com.facturaarca.repository.ClienteRepository;
import com.facturaarca.repository.CondicionIvaRepository;
import com.facturaarca.repository.FacturaVentaRepository;
import com.facturaarca.repository.ListaPrecioRepository;
import com.facturaarca.util.SqlUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class ClienteService {

    private static final Set<String> CAMPOS_ORDEN_PERMITIDOS = Set.of("id", "denominacion", "cuitCuil");

    private final ClienteRepository clienteRepository;
    private final CondicionIvaRepository condicionIvaRepository;
    private final ListaPrecioRepository listaPrecioRepository;
    private final FacturaVentaRepository facturaVentaRepository;
    private final AuditorAware<Usuario> auditorAware;

    @Autowired
    public ClienteService(
            ClienteRepository clienteRepository,
            CondicionIvaRepository condicionIvaRepository,
            ListaPrecioRepository listaPrecioRepository,
            FacturaVentaRepository facturaVentaRepository,
            AuditorAware<Usuario> auditorAware) {
        this.clienteRepository = clienteRepository;
        this.condicionIvaRepository = condicionIvaRepository;
        this.listaPrecioRepository = listaPrecioRepository;
        this.facturaVentaRepository = facturaVentaRepository;
        this.auditorAware = auditorAware;
    }

    /**
     * Constructor de compatibilidad para tests unitarios existentes.
     */
    public ClienteService(
            ClienteRepository clienteRepository,
            CondicionIvaRepository condicionIvaRepository,
            AuditorAware<Usuario> auditorAware) {
        this(clienteRepository, condicionIvaRepository, null, null, auditorAware);
    }

    public List<ClienteDTO> listarActivos() {
        return clienteRepository.listarActivos();
    }

    public RespuestaPaginadaDTO<ClienteDTO> buscarClientes(String cuit, String razonSocial, Pageable pageable) {
        Pageable pageableSeguro = validarYSanitizarPageable(pageable);

        String cuitLimpio = cuit != null ? cuit.trim() : "";
        String qCuit = SqlUtils.escaparLike(cuitLimpio);
        String cuitSinGuiones = SqlUtils.escaparLike(cuitLimpio.replace("-", ""));
        String qRazon = SqlUtils.escaparLike(razonSocial);

        Page<ClienteDTO> resultado = clienteRepository
                .buscarPorCuitYRazonSocial(qCuit, cuitSinGuiones, qRazon, pageableSeguro);

        return RespuestaPaginadaDTO.from(resultado);
    }

    public RespuestaPaginadaDTO<ClienteDetalleDTO> listarGestion(
            String busqueda, boolean incluirInactivos, int pagina, int tamanio) {
        Pageable pageable = PageRequest.of(Math.max(0, pagina), Math.min(100, Math.max(1, tamanio)));
        String busquedaLimpia = busqueda != null ? busqueda.trim() : "";
        String qBusqueda = SqlUtils.escaparLike(busquedaLimpia);
        String qSinGuiones = SqlUtils.escaparLike(busquedaLimpia.replace("-", ""));

        Page<Cliente> paginaClientes = clienteRepository
                .buscarGestion(qBusqueda, qSinGuiones, incluirInactivos, pageable);

        Map<Long, BigDecimal> saldosPorCliente = cargarSaldosEnLote(
                paginaClientes.getContent().stream().map(Cliente::getId).toList());

        Page<ClienteDetalleDTO> resultado = paginaClientes.map(c ->
                convertirADetalleDTO(c, saldosPorCliente.getOrDefault(c.getId(), BigDecimal.ZERO)));

        return RespuestaPaginadaDTO.from(resultado);
    }

    public ClienteDetalleDTO obtenerDetalle(Long id) {
        return convertirADetalleDTO(buscarClientePorId(id));
    }

    @Transactional
    public ClienteDetalleDTO crear(ClienteRequestDTO dto) {
        String cuitNormalizado = normalizarCuit(dto.getCuitCuil());
        if (clienteRepository.existsByCuitCuil(cuitNormalizado)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya existe un cliente registrado con el CUIT/CUIL " + cuitNormalizado);
        }

        CondicionIva condicionIva = resolverCondicionIva(dto.getCondicionIvaId());
        ListaPrecio listaDefault = resolverListaPrecio(dto.getListaPrecioDefaultId());
        Contacto contacto = construirContacto(new Contacto(), dto.getContacto());
        Domicilio domicilio = construirDomicilio(new Domicilio(), dto.getDomicilio());

        Date ahora = new Date();
        Usuario usuario = obtenerUsuarioAuditoria();

        Cliente cliente = Cliente.builder()
                .cuitCuil(cuitNormalizado)
                .denominacion(dto.getDenominacion().trim())
                .contacto(contacto)
                .domicilio(domicilio)
                .condicionIva(condicionIva)
                .listaPrecioDefault(listaDefault)
                .build();
        cliente.setFechaAlta(ahora);
        cliente.setFechaModificacion(ahora);
        if (usuario != null) {
            cliente.setUsuarioCarga(usuario);
            cliente.setUsuarioModificacion(usuario);
        }

        return convertirADetalleDTO(clienteRepository.save(cliente));
    }

    @Transactional
    public ClienteDetalleDTO actualizar(Long id, ClienteRequestDTO dto) {
        Cliente cliente = buscarClientePorId(id);
        if (cliente.getFechaBaja() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No podés editar un cliente dado de baja. Restauralo primero.");
        }

        String cuitNormalizado = normalizarCuit(dto.getCuitCuil());
        if (clienteRepository.existsByCuitCuilAndIdNot(cuitNormalizado, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya existe otro cliente registrado con el CUIT/CUIL " + cuitNormalizado);
        }

        cliente.setCuitCuil(cuitNormalizado);
        cliente.setDenominacion(dto.getDenominacion().trim());
        cliente.setCondicionIva(resolverCondicionIva(dto.getCondicionIvaId()));
        cliente.setListaPrecioDefault(resolverListaPrecio(dto.getListaPrecioDefaultId()));

        if (dto.getContacto() != null) {
            Contacto contacto = cliente.getContacto() != null ? cliente.getContacto() : new Contacto();
            construirContacto(contacto, dto.getContacto());
            cliente.setContacto(contacto);
        }

        if (dto.getDomicilio() != null) {
            Domicilio domicilio = cliente.getDomicilio() != null ? cliente.getDomicilio() : new Domicilio();
            construirDomicilio(domicilio, dto.getDomicilio());
            cliente.setDomicilio(domicilio);
        }

        cliente.setFechaModificacion(new Date());
        Usuario usuario = obtenerUsuarioAuditoria();
        if (usuario != null) cliente.setUsuarioModificacion(usuario);

        return convertirADetalleDTO(clienteRepository.save(cliente));
    }

    @Transactional
    public void eliminar(Long id) {
        Cliente cliente = buscarClientePorId(id);
        if (cliente.getFechaBaja() != null) return;
        Date ahora = new Date();
        Usuario usuario = obtenerUsuarioAuditoria();
        cliente.setFechaBaja(ahora);
        cliente.setUsuarioBaja(usuario);
        cliente.setFechaModificacion(ahora);
        if (usuario != null) cliente.setUsuarioModificacion(usuario);
        clienteRepository.save(cliente);
    }

    @Transactional
    public ClienteDetalleDTO restaurar(Long id) {
        Cliente cliente = buscarClientePorId(id);
        Date ahora = new Date();
        Usuario usuario = obtenerUsuarioAuditoria();
        cliente.setFechaBaja(null);
        cliente.setUsuarioBaja(null);
        cliente.setFechaModificacion(ahora);
        if (usuario != null) cliente.setUsuarioModificacion(usuario);
        return convertirADetalleDTO(clienteRepository.save(cliente));
    }

    private Cliente buscarClientePorId(Long id) {
        return clienteRepository.buscarDetallePorId(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El cliente solicitado no existe"));
    }

    private CondicionIva resolverCondicionIva(Long condicionIvaId) {
        if (condicionIvaId == null) return null;
        return condicionIvaRepository.findById(condicionIvaId)
                .filter(ci -> ci.getFechaBaja() == null)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "La condición de IVA seleccionada no existe"));
    }

    private ListaPrecio resolverListaPrecio(Long listaPrecioId) {
        if (listaPrecioId == null || listaPrecioRepository == null) return null;
        return listaPrecioRepository.findByIdAndFechaBajaIsNull(listaPrecioId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "La lista de precios seleccionada no existe"));
    }

    private static Contacto construirContacto(Contacto destino, ClienteRequestDTO.ContactoRequestDTO dto) {
        if (dto != null) {
            destino.setEmail(limpiarTextoOpcional(dto.getEmail()));
            destino.setTelefono(limpiarTextoOpcional(dto.getTelefono()));
            destino.setCelular(limpiarTextoOpcional(dto.getCelular()));
        }
        return destino;
    }

    private static Domicilio construirDomicilio(Domicilio destino, ClienteRequestDTO.DomicilioRequestDTO dto) {
        if (dto != null) {
            destino.setNombreCalle(limpiarTextoOpcional(dto.getNombreCalle()));
            destino.setNumeroCalle(limpiarTextoOpcional(dto.getNumeroCalle()));
        }
        return destino;
    }

    private static String normalizarCuit(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El CUIT/CUIL es obligatorio");
        }
        String limpio = raw.trim();
        if (limpio.matches("^\\d{11}$")) {
            return limpio.substring(0, 2) + "-" + limpio.substring(2, 10) + "-" + limpio.substring(10);
        }
        if (!limpio.matches("^(\\d{2}-\\d{8}-\\d|\\d{7,10})$")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El CUIT/CUIL debe tener formato XX-XXXXXXXX-X o entre 7 y 11 dígitos");
        }
        return limpio;
    }

    private static String limpiarTextoOpcional(String valor) {
        if (valor == null) return null;
        String trimmed = valor.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private Usuario obtenerUsuarioAuditoria() {
        return auditorAware != null ? auditorAware.getCurrentAuditor().orElse(null) : null;
    }

    private Map<Long, BigDecimal> cargarSaldosEnLote(List<Long> clienteIds) {
        Map<Long, BigDecimal> mapa = new HashMap<>();
        if (facturaVentaRepository == null || clienteIds == null || clienteIds.isEmpty()) return mapa;
        List<Object[]> filas = facturaVentaRepository.sumarSaldoPendientePorClientes(clienteIds);
        if (filas == null) return mapa;
        for (Object[] fila : filas) {
            if (fila != null && fila.length >= 2 && fila[0] != null) {
                mapa.put(((Number) fila[0]).longValue(), fila[1] != null ? (BigDecimal) fila[1] : BigDecimal.ZERO);
            }
        }
        return mapa;
    }

    private ClienteDetalleDTO convertirADetalleDTO(Cliente c) {
        BigDecimal saldo = (facturaVentaRepository != null && c.getId() != null)
                ? facturaVentaRepository.sumarSaldoPendientePorCliente(c.getId())
                : BigDecimal.ZERO;
        return convertirADetalleDTO(c, saldo);
    }

    private ClienteDetalleDTO convertirADetalleDTO(Cliente c, BigDecimal saldo) {
        CondicionIva condIva = c.getCondicionIva();
        ListaPrecio lp = c.getListaPrecioDefault();
        Contacto contacto = c.getContacto();
        Domicilio domicilio = c.getDomicilio();

        return ClienteDetalleDTO.builder()
                .id(c.getId())
                .cuitCuil(c.getCuitCuil())
                .denominacion(c.getDenominacion())
                .condicionIvaId(condIva != null ? condIva.getId() : null)
                .condicionIvaDenominacion(condIva != null ? condIva.getDenominacion() : null)
                .listaPrecioDefaultId(lp != null ? lp.getId() : null)
                .listaPrecioDefaultDenominacion(lp != null ? lp.getDenominacion() : null)
                .saldoCuentaCorriente(saldo != null ? saldo.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP))
                .activo(c.getFechaBaja() == null)
                .fechaBaja(c.getFechaBaja())
                .contacto(contacto != null ? ContactoDTO.builder()
                        .id(contacto.getId())
                        .email(contacto.getEmail())
                        .telefono(contacto.getTelefono())
                        .celular(contacto.getCelular())
                        .build() : null)
                .domicilio(domicilio != null ? DomicilioDTO.builder()
                        .id(domicilio.getId())
                        .nombreCalle(domicilio.getNombreCalle())
                        .numeroCalle(domicilio.getNumeroCalle())
                        .build() : null)
                .build();
    }

    private static Pageable validarYSanitizarPageable(Pageable pageable) {
        for (Sort.Order order : pageable.getSort()) {
            if (!CAMPOS_ORDEN_PERMITIDOS.contains(order.getProperty())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Campo de ordenamiento inválido: '" + order.getProperty() + "'");
            }
        }
        int page = Math.max(0, pageable.getPageNumber());
        int size = Math.min(100, Math.max(1, pageable.getPageSize()));
        return PageRequest.of(page, size, pageable.getSort());
    }
}
