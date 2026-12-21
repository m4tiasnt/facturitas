package com.facturaarca.services;

import com.facturaarca.dto.ActualizacionMasivaPreciosRequestDTO;
import com.facturaarca.dto.ActualizacionMasivaPreciosResponseDTO;
import com.facturaarca.entities.ListaPrecio;
import com.facturaarca.entities.ListaPrecioArticulo;
import com.facturaarca.entities.Usuario;
import com.facturaarca.repository.ListaPrecioArticuloRepository;
import com.facturaarca.repository.ListaPrecioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.AuditorAware;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ListaPrecioMasivaService {

    private static final BigDecimal CIEN = new BigDecimal("100");
    private static final BigDecimal MINIMO_PRECIO = new BigDecimal("0.01");

    private final ListaPrecioRepository listaPrecioRepository;
    private final ListaPrecioArticuloRepository listaPrecioArticuloRepository;
    private final AuditorAware<Usuario> auditorAware;

    @Autowired(required = false)
    private AuditoriaService auditoriaService;

    @Transactional
    public ActualizacionMasivaPreciosResponseDTO procesarActualizacionMasiva(ActualizacionMasivaPreciosRequestDTO req) {
        ListaPrecio lista = listaPrecioRepository.findByIdAndFechaBajaIsNull(req.getListaPrecioId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La lista de precios no existe"));

        int multiplo = req.getRedondeoMultiplo() != null && req.getRedondeoMultiplo() > 0
                ? req.getRedondeoMultiplo() : 1;

        BigDecimal factor = BigDecimal.ONE.add(req.getPorcentaje().divide(CIEN, 6, RoundingMode.HALF_UP));
        List<ListaPrecioArticulo> entradas = listaPrecioArticuloRepository.buscarActivosPorListaYFiltros(
                lista.getId(), req.getRubroId(), req.getMarcaId());

        Date ahora = new Date();
        Usuario usuario = auditorAware != null ? auditorAware.getCurrentAuditor().orElse(null) : null;
        List<ActualizacionMasivaPreciosResponseDTO.ItemCambioDTO> cambios = new ArrayList<>(entradas.size());

        for (ListaPrecioArticulo lpa : entradas) {
            BigDecimal anterior = lpa.getPrecioVenta().setScale(2, RoundingMode.HALF_UP);
            BigDecimal calculado = anterior.multiply(factor);
            BigDecimal nuevo = aplicarRedondeo(calculado, multiplo);
            if (nuevo.compareTo(MINIMO_PRECIO) < 0) {
                nuevo = MINIMO_PRECIO;
            }

            if (req.isAplicar()) {
                lpa.setPrecioVenta(nuevo);
                lpa.setFechaModificacion(ahora);
                if (usuario != null) {
                    lpa.setUsuarioModificacion(usuario);
                }
                listaPrecioArticuloRepository.save(lpa);
            }

            cambios.add(ActualizacionMasivaPreciosResponseDTO.ItemCambioDTO.builder()
                    .listaPrecioArticuloId(lpa.getId())
                    .articuloId(lpa.getArticulo().getId())
                    .codigo(lpa.getArticulo().getCodigo())
                    .denominacion(lpa.getArticulo().getDenominacion())
                    .precioAnterior(anterior)
                    .precioNuevo(nuevo)
                    .diferencia(nuevo.subtract(anterior).setScale(2, RoundingMode.HALF_UP))
                    .build());
        }

        if (req.isAplicar() && auditoriaService != null && !cambios.isEmpty()) {
            String sign = req.getPorcentaje().compareTo(BigDecimal.ZERO) >= 0 ? "+" : "";
            auditoriaService.registrarConActor(
                    usuario, "PRECIOS", "AJUSTE_PRECIOS_LOTE", "LISTA_PRECIO", lista.getId(), lista.getDenominacion(),
                    "Actualizó precios en lote (" + sign + req.getPorcentaje().setScale(2, RoundingMode.HALF_UP) + "%) en "
                            + cambios.size() + " artículos de " + lista.getDenominacion(),
                    "CRITICO",
                    Map.of("porcentaje", req.getPorcentaje(), "redondeo", multiplo, "articulosAfectados", cambios.size()));
        }

        return ActualizacionMasivaPreciosResponseDTO.builder()
                .listaPrecioId(lista.getId())
                .listaPrecioDenominacion(lista.getDenominacion())
                .porcentajeAplicado(req.getPorcentaje().setScale(2, RoundingMode.HALF_UP))
                .redondeoMultiplo(multiplo)
                .aplicado(req.isAplicar())
                .cantidadArticulosAfectados(cambios.size())
                .items(cambios)
                .build();
    }

    private static BigDecimal aplicarRedondeo(BigDecimal valor, int multiplo) {
        if (multiplo <= 1) {
            return valor.setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal mult = BigDecimal.valueOf(multiplo);
        return valor.divide(mult, 0, RoundingMode.HALF_UP).multiply(mult).setScale(2, RoundingMode.HALF_UP);
    }
}
