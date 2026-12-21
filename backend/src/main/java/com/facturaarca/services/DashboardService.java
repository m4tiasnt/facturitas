package com.facturaarca.services;

import com.facturaarca.dto.DashboardResumenDTO;
import com.facturaarca.dto.FacturaVentaListadoDTO;
import com.facturaarca.dto.FacturacionMensualDTO;
import com.facturaarca.dto.RespuestaPaginadaDTO;
import com.facturaarca.dto.TopClienteDTO;
import com.facturaarca.entities.ConfiguracionEmisor;
import com.facturaarca.enums.EstadoCobro;
import com.facturaarca.enums.EstadoFactura;
import com.facturaarca.enums.EstadoPresupuesto;
import com.facturaarca.repository.ArticuloRepository;
import com.facturaarca.repository.ClienteRepository;
import com.facturaarca.repository.CobroRepository;
import com.facturaarca.repository.FacturaRepository;
import com.facturaarca.repository.FacturaVentaRepository;
import com.facturaarca.repository.PresupuestoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class DashboardService {

    private static final int MESES_HISTORIAL = 6;
    private static final int LIMITE_TOP_CLIENTES = 5;
    private static final int LIMITE_ULTIMAS_FACTURAS = 5;
    private static final List<EstadoCobro> ESTADOS_PENDIENTES = List.of(EstadoCobro.PENDIENTE, EstadoCobro.PARCIAL);
    private static final List<EstadoPresupuesto> PRESUPUESTOS_ACTIVOS = List.of(
            EstadoPresupuesto.BORRADOR, EstadoPresupuesto.ENVIADO, EstadoPresupuesto.ACEPTADO);

    private final FacturaVentaRepository facturaVentaRepository;
    private final FacturaRepository facturaRepository;
    private final ClienteRepository clienteRepository;
    private final ArticuloRepository articuloRepository;
    private final CobroRepository cobroRepository;
    private final PresupuestoRepository presupuestoRepository;
    private final ConfiguracionService configuracionService;

    @Autowired
    public DashboardService(
            FacturaVentaRepository facturaVentaRepository,
            FacturaRepository facturaRepository,
            ClienteRepository clienteRepository,
            ArticuloRepository articuloRepository,
            CobroRepository cobroRepository,
            PresupuestoRepository presupuestoRepository,
            ConfiguracionService configuracionService) {
        this.facturaVentaRepository = facturaVentaRepository;
        this.facturaRepository = facturaRepository;
        this.clienteRepository = clienteRepository;
        this.articuloRepository = articuloRepository;
        this.cobroRepository = cobroRepository;
        this.presupuestoRepository = presupuestoRepository;
        this.configuracionService = configuracionService;
    }

    /**
     * Constructor de compatibilidad para tests unitarios existentes.
     */
    public DashboardService(
            FacturaVentaRepository facturaVentaRepository,
            FacturaRepository facturaRepository,
            ClienteRepository clienteRepository,
            ArticuloRepository articuloRepository) {
        this(facturaVentaRepository, facturaRepository, clienteRepository, articuloRepository, null, null, null);
    }

    public DashboardResumenDTO obtenerResumen() {
        return obtenerResumen(YearMonth.now());
    }

    DashboardResumenDTO obtenerResumen(YearMonth mesReferencia) {
        ZoneId zona = ZoneId.systemDefault();
        Date inicioMesActual = Date.from(mesReferencia.atDay(1).atStartOfDay(zona).toInstant());
        Date inicioMesSiguiente = Date.from(mesReferencia.plusMonths(1).atDay(1).atStartOfDay(zona).toInstant());
        Date inicio12Meses = Date.from(mesReferencia.minusMonths(11).atDay(1).atStartOfDay(zona).toInstant());

        YearMonth inicioVentana = mesReferencia.minusMonths(MESES_HISTORIAL - 1L);
        Date inicioVentanaFecha = Date.from(inicioVentana.atDay(1).atStartOfDay(zona).toInstant());

        boolean puedeVerFinanzas = puedeVerFinanzasActual();
        BigDecimal zero = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        BigDecimal totalMesActual = puedeVerFinanzas
                ? normalizarMonto(facturaVentaRepository.sumarImporteTotalPorEstadoEntre(
                        EstadoFactura.AUTORIZADA, inicioMesActual, inicioMesSiguiente))
                : zero;
        BigDecimal total12Meses = puedeVerFinanzas
                ? normalizarMonto(facturaVentaRepository.sumarImporteTotalPorEstadoEntre(
                        EstadoFactura.AUTORIZADA, inicio12Meses, inicioMesSiguiente))
                : zero;
        BigDecimal totalTotal = puedeVerFinanzas
                ? normalizarMonto(facturaVentaRepository.sumarImporteTotalPorEstado(EstadoFactura.AUTORIZADA))
                : zero;

        BigDecimal totalCobradoMes = puedeVerFinanzas
                ? (cobroRepository != null
                        ? normalizarMonto(cobroRepository.sumarActivosEntre(inicioMesActual, inicioMesSiguiente))
                        : totalMesActual)
                : zero;
        BigDecimal totalPendienteCobro = puedeVerFinanzas
                ? normalizarMonto(facturaVentaRepository.sumarSaldoPendiente(EstadoFactura.AUTORIZADA, ESTADOS_PENDIENTES))
                : zero;

        long cantidadAutorizadas = facturaVentaRepository.countByFechaBajaIsNullAndEstado(EstadoFactura.AUTORIZADA);
        long cantidadBorradores = facturaVentaRepository.countByFechaBajaIsNullAndEstado(EstadoFactura.BORRADOR);
        long cantidadRechazadas = facturaVentaRepository.countByFechaBajaIsNullAndEstado(EstadoFactura.RECHAZADA);
        long cantidadAnuladas = facturaVentaRepository.countByFechaBajaIsNullAndEstado(EstadoFactura.ANULADA);
        long cantidadPendientesCobro = facturaVentaRepository.countByFechaBajaIsNullAndEstadoAndEstadoCobroIn(
                EstadoFactura.AUTORIZADA, ESTADOS_PENDIENTES);
        long cantidadPresupuestosActivos = presupuestoRepository != null
                ? presupuestoRepository.countByFechaBajaIsNullAndEstadoIn(PRESUPUESTOS_ACTIVOS) : 0L;
        long cantidadStockBajo = articuloRepository.countStockBajo();
        long cantidadClientesActivos = clienteRepository.countByFechaBajaIsNull();
        long cantidadArticulosActivos = articuloRepository.countByFechaBajaIsNull();

        String categoriaMono = "E";
        BigDecimal topeMono = new BigDecimal("26977793.00");
        String condEmisor = "MONOTRIBUTO";
        if (configuracionService != null) {
            ConfiguracionEmisor cfg = configuracionService.obtenerEntidad();
            if (cfg != null) {
                categoriaMono = cfg.getCategoriaMonotributo();
                topeMono = normalizarMonto(cfg.getTopeAnualMonotributo());
                condEmisor = cfg.getCondicionIva();
            }
        }

        List<FacturacionMensualDTO> facturacionMensual = puedeVerFinanzas
                ? construirSerieMensual(inicioVentana, inicioVentanaFecha, inicioMesSiguiente)
                : List.of();

        List<TopClienteDTO> topClientes = puedeVerFinanzas
                ? facturaVentaRepository
                        .obtenerTopClientes(EstadoFactura.AUTORIZADA, PageRequest.of(0, LIMITE_TOP_CLIENTES))
                        .stream()
                        .map(tc -> TopClienteDTO.builder()
                                .clienteId(tc.getClienteId())
                                .denominacion(tc.getDenominacion())
                                .cuitCuil(tc.getCuitCuil())
                                .totalFacturado(normalizarMonto(tc.getTotalFacturado()))
                                .cantidadFacturas(tc.getCantidadFacturas())
                                .build())
                        .toList()
                : List.of();

        RespuestaPaginadaDTO<FacturaVentaListadoDTO> ultimasPage = facturaRepository.buscarFacturasPaginadas(
                null, null, null, null, null, null, null, null, false, null, 0, LIMITE_ULTIMAS_FACTURAS);
        List<FacturaVentaListadoDTO> ultimasFacturas = ultimasPage != null && ultimasPage.getContenido() != null
                ? ultimasPage.getContenido()
                : List.of();

        return DashboardResumenDTO.builder()
                .totalFacturadoMesActual(totalMesActual)
                .totalCobradoMesActual(totalCobradoMes)
                .totalPendienteCobro(totalPendienteCobro)
                .totalFacturadoTotal(totalTotal)
                .facturadoUltimos12Meses(total12Meses)
                .categoriaMonotributo(categoriaMono)
                .topeAnualMonotributo(topeMono)
                .condicionIvaEmisor(condEmisor)
                .cantidadAutorizadas(cantidadAutorizadas)
                .cantidadBorradores(cantidadBorradores)
                .cantidadRechazadas(cantidadRechazadas)
                .cantidadAnuladas(cantidadAnuladas)
                .cantidadPendientesCobro(cantidadPendientesCobro)
                .cantidadPresupuestosActivos(cantidadPresupuestosActivos)
                .cantidadArticulosStockBajo(cantidadStockBajo)
                .cantidadClientesActivos(cantidadClientesActivos)
                .cantidadArticulosActivos(cantidadArticulosActivos)
                .facturacionMensual(facturacionMensual)
                .topClientes(topClientes)
                .ultimasFacturas(ultimasFacturas)
                .build();
    }

    private List<FacturacionMensualDTO> construirSerieMensual(
            YearMonth inicioVentana, Date desde, Date hasta) {
        List<Object[]> filas = facturaVentaRepository.obtenerFacturacionMensual(
                EstadoFactura.AUTORIZADA, desde, hasta);

        Map<YearMonth, FacturacionMensualDTO> porMes = new HashMap<>();
        if (filas != null) {
            for (Object[] fila : filas) {
                if (fila == null || fila.length < 4 || fila[0] == null || fila[1] == null) continue;
                int anio = ((Number) fila[0]).intValue();
                int mes = ((Number) fila[1]).intValue();
                BigDecimal total = normalizarMonto((BigDecimal) fila[2]);
                long cantidad = fila[3] != null ? ((Number) fila[3]).longValue() : 0L;
                YearMonth ym = YearMonth.of(anio, mes);
                porMes.put(ym, FacturacionMensualDTO.builder()
                        .mes(ym.toString())
                        .totalFacturado(total)
                        .cantidadFacturas(cantidad)
                        .build());
            }
        }

        List<FacturacionMensualDTO> serie = new ArrayList<>(MESES_HISTORIAL);
        for (int i = 0; i < MESES_HISTORIAL; i++) {
            YearMonth ym = inicioVentana.plusMonths(i);
            serie.add(porMes.getOrDefault(ym, FacturacionMensualDTO.builder()
                    .mes(ym.toString())
                    .totalFacturado(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP))
                    .cantidadFacturas(0L)
                    .build()));
        }
        return serie;
    }

    private static boolean puedeVerFinanzasActual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth.getAuthorities() == null || auth.getAuthorities().isEmpty()) {
            return true;
        }
        return auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()) || "ROLE_CONTADOR".equals(a.getAuthority()));
    }

    private static BigDecimal normalizarMonto(BigDecimal monto) {
        return monto != null
                ? monto.setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }
}
