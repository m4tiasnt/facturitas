package com.facturaarca.services;

import com.facturaarca.dto.CobroDTO;
import com.facturaarca.dto.CobroRequestDTO;
import com.facturaarca.dto.CuentaCorrienteClienteDTO;
import com.facturaarca.dto.RespuestaPaginadaDTO;
import com.facturaarca.entities.Cliente;
import com.facturaarca.entities.Cobro;
import com.facturaarca.entities.FacturaVenta;
import com.facturaarca.entities.Usuario;
import com.facturaarca.enums.CondicionVenta;
import com.facturaarca.enums.EstadoCobro;
import com.facturaarca.enums.EstadoFactura;
import com.facturaarca.enums.MedioPago;
import com.facturaarca.repository.ClienteRepository;
import com.facturaarca.repository.CobroRepository;
import com.facturaarca.repository.FacturaVentaRepository;
import com.facturaarca.util.FormatoComprobante;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CobroService {

    private final CobroRepository cobroRepository;
    private final FacturaVentaRepository facturaVentaRepository;
    private final ClienteRepository clienteRepository;
    private final AuditorAware<Usuario> auditorAware;

    @Autowired(required = false)
    private AuditoriaService auditoriaService;

    public RespuestaPaginadaDTO<CobroDTO> listarCobros(Long clienteId, int pagina, int tamanio) {
        PageRequest pr = PageRequest.of(Math.max(0, pagina), Math.min(100, Math.max(1, tamanio)));
        Page<CobroDTO> page = cobroRepository.buscarActivos(clienteId, pr).map(this::convertirADTO);
        return RespuestaPaginadaDTO.from(page);
    }

    public List<CobroDTO> listarPorFactura(Long facturaId) {
        return cobroRepository.findActivosByFacturaId(facturaId).stream().map(this::convertirADTO).toList();
    }

    @Transactional
    public CobroDTO registrarCobro(CobroRequestDTO req) {
        FacturaVenta factura = facturaVentaRepository.buscarConDetalles(req.getFacturaVentaId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El comprobante solicitado no existe"));

        if (factura.getEstado() != EstadoFactura.AUTORIZADA) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Solo podés registrar cobros sobre comprobantes autorizados");
        }
        if (factura.getTipoComprobante() != null && factura.getTipoComprobante().isNotaCredito()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No podés registrar un cobro sobre una Nota de Crédito");
        }

        BigDecimal monto = req.getMonto().setScale(2, RoundingMode.HALF_UP);
        BigDecimal saldoActual = factura.getImporteSaldo() != null
                ? factura.getImporteSaldo().setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        if (saldoActual.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Este comprobante ya se encuentra cobrado en su totalidad");
        }
        if (monto.compareTo(saldoActual) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El monto ingresado ($" + monto + ") supera el saldo pendiente ($" + saldoActual + ")");
        }

        Cobro cobro = Cobro.builder()
                .facturaVenta(factura)
                .cliente(factura.getCliente())
                .fecha(new Date())
                .monto(monto)
                .medioPago(req.getMedioPago() != null ? req.getMedioPago() : MedioPago.EFECTIVO)
                .referencia(req.getReferencia() != null && !req.getReferencia().isBlank() ? req.getReferencia().trim() : null)
                .observaciones(req.getObservaciones() != null && !req.getObservaciones().isBlank() ? req.getObservaciones().trim() : null)
                .usuario(obtenerUsuario())
                .build();

        Cobro guardado = cobroRepository.save(cobro);

        BigDecimal totalAcreditado = obtenerTotalAcreditadoPorNC(factura.getId());
        BigDecimal nuevoCobrado = (factura.getImporteCobrado() != null ? factura.getImporteCobrado() : BigDecimal.ZERO)
                .add(monto).setScale(2, RoundingMode.HALF_UP);
        BigDecimal nuevoSaldo = factura.getImporteTotal().subtract(nuevoCobrado).subtract(totalAcreditado)
                .max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);

        factura.setImporteCobrado(nuevoCobrado);
        factura.setImporteSaldo(nuevoSaldo);
        if (totalAcreditado.compareTo(factura.getImporteTotal()) >= 0) {
            factura.setEstadoCobro(EstadoCobro.ACREDITADA);
        } else {
            factura.actualizarEstadoCobroPorSaldo();
        }
        factura.setFechaModificacion(new Date());
        facturaVentaRepository.save(factura);

        if (auditoriaService != null) {
            String nro = (factura.getPuntoVenta() != null && factura.getNumero() != null)
                    ? FormatoComprobante.formatearNumeroComprobante(factura.getPuntoVenta().getNumero(), factura.getNumero())
                    : "#" + factura.getId();
            auditoriaService.registrar(
                    "COBRANZAS", "REGISTRAR_COBRO", "FACTURA_VENTA", factura.getId(), nro,
                    "Registró cobro de $ " + monto + " (" + cobro.getMedioPago().getDenominacion() + ") sobre " + nro,
                    "INFO",
                    Map.of("cobroId", guardado.getId(), "monto", monto, "medioPago", cobro.getMedioPago().name(), "saldoRestante", nuevoSaldo));
        }

        return convertirADTO(guardado);
    }

    @Transactional
    public void registrarCobroAutomaticoSiContado(FacturaVenta factura, Usuario usuario) {
        if (factura == null || factura.getEstado() != EstadoFactura.AUTORIZADA) return;
        if (factura.getTipoComprobante() != null && factura.getTipoComprobante().isNotaCredito()) return;
        if (factura.getCondicionVenta() != CondicionVenta.CONTADO) return;
        if (factura.getImporteTotal() == null || factura.getImporteTotal().compareTo(BigDecimal.ZERO) <= 0) return;

        Cobro cobro = Cobro.builder()
                .facturaVenta(factura)
                .cliente(factura.getCliente())
                .fecha(factura.getFechaEmision() != null ? factura.getFechaEmision() : new Date())
                .monto(factura.getImporteTotal().setScale(2, RoundingMode.HALF_UP))
                .medioPago(MedioPago.EFECTIVO)
                .referencia("Cobro automático (Contado)")
                .usuario(usuario != null ? usuario : obtenerUsuario())
                .build();
        cobroRepository.save(cobro);
    }

    @Transactional
    public void anularCobro(Long cobroId) {
        Cobro cobro = cobroRepository.findById(cobroId)
                .filter(c -> c.getFechaBaja() == null)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El cobro solicitado no existe"));

        cobro.setFechaBaja(new Date());
        cobroRepository.save(cobro);

        FacturaVenta factura = cobro.getFacturaVenta();
        if (factura != null) {
            BigDecimal totalCobrado = cobroRepository.sumarActivosPorFactura(factura.getId());
            if (totalCobrado == null) totalCobrado = BigDecimal.ZERO;
            BigDecimal totalAcreditado = obtenerTotalAcreditadoPorNC(factura.getId());
            BigDecimal nuevoSaldo = factura.getImporteTotal().subtract(totalCobrado).subtract(totalAcreditado)
                    .max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
            factura.setImporteCobrado(totalCobrado.setScale(2, RoundingMode.HALF_UP));
            factura.setImporteSaldo(nuevoSaldo);
            if (totalAcreditado.compareTo(factura.getImporteTotal()) >= 0) {
                factura.setEstadoCobro(EstadoCobro.ACREDITADA);
            } else {
                factura.actualizarEstadoCobroPorSaldo();
            }
            factura.setFechaModificacion(new Date());
            facturaVentaRepository.save(factura);
        }

        if (auditoriaService != null) {
            String nro = (factura != null && factura.getPuntoVenta() != null && factura.getNumero() != null)
                    ? FormatoComprobante.formatearNumeroComprobante(factura.getPuntoVenta().getNumero(), factura.getNumero())
                    : (factura != null ? "#" + factura.getId() : "Cobro #" + cobro.getId());
            auditoriaService.registrar(
                    "COBRANZAS", "ANULAR_COBRO", "FACTURA_VENTA", factura != null ? factura.getId() : null, nro,
                    "Anuló cobro de $ " + cobro.getMonto() + " imputado a " + nro,
                    "CRITICO",
                    Map.of("cobroId", cobro.getId(), "monto", cobro.getMonto()));
        }
    }

    public CuentaCorrienteClienteDTO obtenerCuentaCorriente(Long clienteId) {
        Cliente cliente = clienteRepository.findById(clienteId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El cliente solicitado no existe"));

        List<FacturaVenta> comprobantes = facturaVentaRepository.findAutorizadasPorCliente(clienteId);
        List<Cobro> cobros = cobroRepository.findAllActivosByClienteId(clienteId);

        List<CuentaCorrienteClienteDTO.MovimientoCuentaDTO> movs = new ArrayList<>();
        BigDecimal totalFacturado = BigDecimal.ZERO;
        BigDecimal totalCobrado = BigDecimal.ZERO;

        for (FacturaVenta f : comprobantes) {
            String nro = (f.getPuntoVenta() != null && f.getNumero() != null)
                    ? FormatoComprobante.formatearNumeroComprobante(f.getPuntoVenta().getNumero(), f.getNumero())
                    : "#" + f.getId();
            boolean esNc = f.getTipoComprobante() != null && f.getTipoComprobante().isNotaCredito();
            BigDecimal monto = f.getImporteTotal() != null ? f.getImporteTotal() : BigDecimal.ZERO;

            if (esNc) {
                totalFacturado = totalFacturado.subtract(monto);
                movs.add(CuentaCorrienteClienteDTO.MovimientoCuentaDTO.builder()
                        .fecha(f.getFechaEmision() != null ? f.getFechaEmision() : f.getFechaAlta())
                        .tipo("NOTA_CREDITO")
                        .referenciaId(f.getId())
                        .comprobante(f.getTipoComprobante().getCodigoCorto() + " " + nro)
                        .detalle("Nota de Crédito")
                        .debe(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP))
                        .haber(monto.setScale(2, RoundingMode.HALF_UP))
                        .build());
            } else {
                totalFacturado = totalFacturado.add(monto);
                movs.add(CuentaCorrienteClienteDTO.MovimientoCuentaDTO.builder()
                        .fecha(f.getFechaEmision() != null ? f.getFechaEmision() : f.getFechaAlta())
                        .tipo(f.getTipoComprobante() != null && f.getTipoComprobante().isNotaDebito() ? "NOTA_DEBITO" : "FACTURA")
                        .referenciaId(f.getId())
                        .comprobante((f.getTipoComprobante() != null ? f.getTipoComprobante().getCodigoCorto() : "FC C") + " " + nro)
                        .detalle(f.getCondicionVenta() != null ? f.getCondicionVenta().getDenominacion() : "Contado")
                        .debe(monto.setScale(2, RoundingMode.HALF_UP))
                        .haber(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP))
                        .build());
            }
        }

        for (Cobro c : cobros) {
            BigDecimal monto = c.getMonto() != null ? c.getMonto() : BigDecimal.ZERO;
            totalCobrado = totalCobrado.add(monto);
            FacturaVenta f = c.getFacturaVenta();
            String nro = (f != null && f.getPuntoVenta() != null && f.getNumero() != null)
                    ? FormatoComprobante.formatearNumeroComprobante(f.getPuntoVenta().getNumero(), f.getNumero())
                    : (f != null ? "#" + f.getId() : "—");
            movs.add(CuentaCorrienteClienteDTO.MovimientoCuentaDTO.builder()
                    .fecha(c.getFecha())
                    .tipo("COBRO")
                    .referenciaId(c.getId())
                    .comprobante("Cobro · " + nro)
                    .detalle(c.getMedioPago().getDenominacion() + (c.getReferencia() != null ? " · " + c.getReferencia() : ""))
                    .debe(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP))
                    .haber(monto.setScale(2, RoundingMode.HALF_UP))
                    .build());
        }

        movs.sort(Comparator.comparing(CuentaCorrienteClienteDTO.MovimientoCuentaDTO::getFecha,
                Comparator.nullsLast(Comparator.naturalOrder())));

        BigDecimal acumulado = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        for (CuentaCorrienteClienteDTO.MovimientoCuentaDTO m : movs) {
            acumulado = acumulado.add(m.getDebe()).subtract(m.getHaber()).setScale(2, RoundingMode.HALF_UP);
            m.setSaldoAcumulado(acumulado);
        }

        BigDecimal saldoPendiente = facturaVentaRepository.sumarSaldoPendientePorCliente(clienteId);
        String telCli = cliente.getContacto() != null
                ? (cliente.getContacto().getCelular() != null && !cliente.getContacto().getCelular().isBlank()
                        ? cliente.getContacto().getCelular() : cliente.getContacto().getTelefono())
                : null;
        return CuentaCorrienteClienteDTO.builder()
                .clienteId(cliente.getId())
                .clienteDenominacion(cliente.getDenominacion())
                .clienteCuitCuil(cliente.getCuitCuil())
                .clienteTelefono(telCli)
                .totalFacturado(totalFacturado.setScale(2, RoundingMode.HALF_UP))
                .totalCobrado(totalCobrado.setScale(2, RoundingMode.HALF_UP))
                .saldoPendiente(saldoPendiente != null ? saldoPendiente.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP))
                .movimientos(movs)
                .build();
    }

    private CobroDTO convertirADTO(Cobro c) {
        FacturaVenta f = c.getFacturaVenta();
        String nro = (f != null && f.getPuntoVenta() != null && f.getNumero() != null)
                ? FormatoComprobante.formatearNumeroComprobante(f.getPuntoVenta().getNumero(), f.getNumero())
                : (f != null ? "Borrador #" + f.getId() : null);
        String tel = c.getCliente() != null && c.getCliente().getContacto() != null
                ? (c.getCliente().getContacto().getCelular() != null && !c.getCliente().getContacto().getCelular().isBlank()
                        ? c.getCliente().getContacto().getCelular() : c.getCliente().getContacto().getTelefono())
                : null;
        return CobroDTO.builder()
                .id(c.getId())
                .facturaVentaId(f != null ? f.getId() : null)
                .facturaNumero(nro)
                .clienteId(c.getCliente() != null ? c.getCliente().getId() : null)
                .clienteDenominacion(c.getCliente() != null ? c.getCliente().getDenominacion() : "Consumidor Final")
                .clienteTelefono(tel)
                .fecha(c.getFecha())
                .monto(c.getMonto())
                .facturaSaldoActual(f != null ? f.getImporteSaldo() : BigDecimal.ZERO)
                .medioPago(c.getMedioPago())
                .referencia(c.getReferencia())
                .observaciones(c.getObservaciones())
                .usuario(c.getUsuario() != null ? c.getUsuario().getUsuario() : null)
                .build();
    }

    private BigDecimal obtenerTotalAcreditadoPorNC(Long facturaId) {
        if (facturaId == null) return BigDecimal.ZERO;
        BigDecimal sum = facturaVentaRepository.sumarNotasCreditoPorComprobanteAsociado(
                facturaId, List.of(EstadoFactura.AUTORIZADA));
        return sum != null ? sum.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
    }

    private Usuario obtenerUsuario() {
        return auditorAware != null ? auditorAware.getCurrentAuditor().orElse(null) : null;
    }
}
