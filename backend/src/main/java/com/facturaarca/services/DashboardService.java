package com.facturaarca.services;

import com.facturaarca.dto.DashboardResumenDTO;
import com.facturaarca.dto.FacturacionMensualDTO;
import com.facturaarca.dto.FacturaVentaListadoDTO;
import com.facturaarca.dto.RespuestaPaginadaDTO;
import com.facturaarca.dto.TopClienteDTO;
import com.facturaarca.enums.EstadoFactura;
import com.facturaarca.repository.ArticuloRepository;
import com.facturaarca.repository.ClienteRepository;
import com.facturaarca.repository.FacturaRepository;
import com.facturaarca.repository.FacturaVentaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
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

/**
 * Servicio de KPIs y resúmenes para el panel de control.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardService {

    private static final int MESES_HISTORIAL = 6;
    private static final int LIMITE_TOP_CLIENTES = 5;
    private static final int LIMITE_ULTIMAS_FACTURAS = 5;

    private final FacturaVentaRepository facturaVentaRepository;
    private final FacturaRepository facturaRepository;
    private final ClienteRepository clienteRepository;
    private final ArticuloRepository articuloRepository;

    public DashboardResumenDTO obtenerResumen() {
        return obtenerResumen(YearMonth.now());
    }

    DashboardResumenDTO obtenerResumen(YearMonth mesReferencia) {
        ZoneId zona = ZoneId.systemDefault();
        Date inicioMesActual = Date.from(mesReferencia.atDay(1).atStartOfDay(zona).toInstant());
        Date inicioMesSiguiente = Date.from(mesReferencia.plusMonths(1).atDay(1).atStartOfDay(zona).toInstant());

        YearMonth inicioVentana = mesReferencia.minusMonths(MESES_HISTORIAL - 1L);
        Date inicioVentanaFecha = Date.from(inicioVentana.atDay(1).atStartOfDay(zona).toInstant());

        BigDecimal totalMesActual = normalizarMonto(
                facturaVentaRepository.sumarImporteTotalPorEstadoEntre(
                        EstadoFactura.AUTORIZADA, inicioMesActual, inicioMesSiguiente));
        BigDecimal totalTotal = normalizarMonto(
                facturaVentaRepository.sumarImporteTotalPorEstado(EstadoFactura.AUTORIZADA));

        long cantidadAutorizadas = facturaVentaRepository.countByFechaBajaIsNullAndEstado(EstadoFactura.AUTORIZADA);
        long cantidadBorradores = facturaVentaRepository.countByFechaBajaIsNullAndEstado(EstadoFactura.BORRADOR);
        long cantidadRechazadas = facturaVentaRepository.countByFechaBajaIsNullAndEstado(EstadoFactura.RECHAZADA);
        long cantidadAnuladas = facturaVentaRepository.countByFechaBajaIsNullAndEstado(EstadoFactura.ANULADA);
        long cantidadClientesActivos = clienteRepository.countByFechaBajaIsNull();
        long cantidadArticulosActivos = articuloRepository.countByFechaBajaIsNull();

        List<FacturacionMensualDTO> facturacionMensual = construirSerieMensual(
                inicioVentana, inicioVentanaFecha, inicioMesSiguiente);

        List<TopClienteDTO> topClientes = facturaVentaRepository
                .obtenerTopClientes(EstadoFactura.AUTORIZADA, PageRequest.of(0, LIMITE_TOP_CLIENTES))
                .stream()
                .map(tc -> TopClienteDTO.builder()
                        .clienteId(tc.getClienteId())
                        .denominacion(tc.getDenominacion())
                        .cuitCuil(tc.getCuitCuil())
                        .totalFacturado(normalizarMonto(tc.getTotalFacturado()))
                        .cantidadFacturas(tc.getCantidadFacturas())
                        .build())
                .toList();

        RespuestaPaginadaDTO<FacturaVentaListadoDTO> ultimasPage = facturaRepository.buscarFacturasPaginadas(
                null, null, null, null, null, null, null, null, false, null, 0, LIMITE_ULTIMAS_FACTURAS);
        List<FacturaVentaListadoDTO> ultimasFacturas = ultimasPage != null && ultimasPage.getContenido() != null
                ? ultimasPage.getContenido()
                : List.of();

        return DashboardResumenDTO.builder()
                .totalFacturadoMesActual(totalMesActual)
                .totalFacturadoTotal(totalTotal)
                .cantidadAutorizadas(cantidadAutorizadas)
                .cantidadBorradores(cantidadBorradores)
                .cantidadRechazadas(cantidadRechazadas)
                .cantidadAnuladas(cantidadAnuladas)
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
                if (fila == null || fila.length < 4 || fila[0] == null || fila[1] == null) {
                    continue;
                }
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

    private static BigDecimal normalizarMonto(BigDecimal monto) {
        return monto != null
                ? monto.setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }
}
