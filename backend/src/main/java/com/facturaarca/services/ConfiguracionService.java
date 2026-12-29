package com.facturaarca.services;

import com.facturaarca.arca.ArcaGateway;
import com.facturaarca.dto.ConfiguracionEmisorDTO;
import com.facturaarca.dto.ConfiguracionEmisorRequestDTO;
import com.facturaarca.entities.ConfiguracionEmisor;
import com.facturaarca.entities.ListaPrecio;
import com.facturaarca.entities.PuntoVenta;
import com.facturaarca.repository.ConfiguracionEmisorRepository;
import com.facturaarca.repository.ListaPrecioRepository;
import com.facturaarca.repository.PuntoVentaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ConfiguracionService {

    public static final Set<String> DEMO_PROTECTED_USERS = Set.of(
            "admin", "encargado", "facturador", "contador"
    );

    private final ConfiguracionEmisorRepository configRepository;
    private final PuntoVentaRepository puntoVentaRepository;
    private final ListaPrecioRepository listaPrecioRepository;
    private final ArcaGateway arcaGateway;

    @Autowired(required = false)
    private AuditoriaService auditoriaService;

    @Value("${arca.emisor.nombre-fantasia:Facturitas}")
    private String defaultNombreFantasia;

    @Value("${arca.emisor.razon-social:Martín Alejandro Gómez}")
    private String defaultRazonSocial;

    @Value("${arca.cuit:20304567814}")
    private Long defaultCuit;

    @Value("${arca.emisor.condicion-iva:MONOTRIBUTO}")
    private String defaultCondicionIva;

    @Value("${arca.emisor.ingresos-brutos:Exento}")
    private String defaultIngresosBrutos;

    @Value("${arca.emisor.inicio-actividades:01/01/2024}")
    private String defaultInicioActividades;

    @Value("${app.demo-mode:false}")
    private boolean demoModeEnabled;

    public ConfiguracionEmisor obtenerEntidad() {
        return configRepository.findSingleton().orElseGet(this::crearFallbackEnMemoria);
    }

    public ConfiguracionEmisorDTO obtenerConfiguracionEmisor() {
        return convertirADTO(obtenerEntidad());
    }

    public String getModoArca() {
        return arcaGateway != null ? arcaGateway.getModoOperacion() : "SIMULACION";
    }

    public boolean isModoDemo() {
        return demoModeEnabled && "SIMULACION".equalsIgnoreCase(getModoArca());
    }

    public boolean esUsuarioDemoProtegido(String username) {
        if (!isModoDemo() || username == null) {
            return false;
        }
        return DEMO_PROTECTED_USERS.contains(username.trim().toLowerCase(Locale.ROOT));
    }

    @Transactional
    public ConfiguracionEmisorDTO actualizar(ConfiguracionEmisorRequestDTO req) {
        if (isModoDemo()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "En el entorno de demostración la configuración fiscal del emisor es de solo lectura.");
        }
        ConfiguracionEmisor entity = configRepository.findSingleton().orElseGet(this::crearFallbackEnMemoria);

        PuntoVenta pvDefault = null;
        if (req.getPuntoVentaDefaultId() != null) {
            pvDefault = puntoVentaRepository.findById(req.getPuntoVentaDefaultId())
                    .filter(pv -> pv.getFechaBaja() == null)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "El punto de venta por defecto no existe"));
        }

        ListaPrecio lpDefault = null;
        if (req.getListaPrecioDefaultId() != null) {
            lpDefault = listaPrecioRepository.findByIdAndFechaBajaIsNull(req.getListaPrecioDefaultId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "La lista de precios por defecto no existe"));
        }

        String condicionNorm = req.getCondicionIva().trim().toUpperCase();
        boolean esMonotributo = "MONOTRIBUTO".equals(condicionNorm);

        String cuitNormalizado = validarYNormalizarCuit(req.getCuit());

        String categoriaNorm = null;
        BigDecimal topeNorm = null;
        if (esMonotributo) {
            if (req.getCategoriaMonotributo() == null || req.getCategoriaMonotributo().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "La categoría de Monotributo es obligatoria para monotributistas");
            }
            if (req.getTopeAnualMonotributo() == null || req.getTopeAnualMonotributo().compareTo(BigDecimal.ZERO) <= 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "El tope anual de Monotributo debe ser mayor a cero");
            }
            categoriaNorm = req.getCategoriaMonotributo().trim().toUpperCase();
            topeNorm = req.getTopeAnualMonotributo().setScale(2, RoundingMode.HALF_UP);
        }

        String ingresosBrutosNorm = req.getIngresosBrutos() != null && !req.getIngresosBrutos().isBlank()
                ? req.getIngresosBrutos().trim() : "Exento";
        String inicioActNorm = req.getInicioActividades() != null && !req.getInicioActividades().isBlank()
                ? req.getInicioActividades().trim() : "01/01/2024";
        String domicilioNorm = req.getDomicilioFiscal() != null && !req.getDomicilioFiscal().isBlank()
                ? req.getDomicilioFiscal().trim() : "Sin especificar";

        Map<String, Object> cambios = new LinkedHashMap<>();
        registrarCambio(cambios, "razonSocial", entity.getRazonSocial(), req.getRazonSocial().trim());
        registrarCambio(cambios, "cuit", entity.getCuit(), cuitNormalizado);
        registrarCambio(cambios, "condicionIva", entity.getCondicionIva(), condicionNorm);
        registrarCambio(cambios, "categoriaMonotributo", entity.getCategoriaMonotributo(), categoriaNorm);
        registrarCambio(cambios, "topeAnualMonotributo",
                entity.getTopeAnualMonotributo() != null ? entity.getTopeAnualMonotributo().toPlainString() : null,
                topeNorm != null ? topeNorm.toPlainString() : null);

        String nuevoAlias = req.getAliasCbu() != null && !req.getAliasCbu().isBlank() ? req.getAliasCbu().trim() : null;
        String nuevoTitular = req.getTitularCuenta() != null && !req.getTitularCuenta().isBlank() ? req.getTitularCuenta().trim() : null;
        registrarCambio(cambios, "aliasCbu", entity.getAliasCbu(), nuevoAlias);

        entity.setNombreFantasia(req.getNombreFantasia().trim());
        entity.setRazonSocial(req.getRazonSocial().trim());
        entity.setCuit(cuitNormalizado);
        entity.setCondicionIva(condicionNorm);
        entity.setIngresosBrutos(ingresosBrutosNorm);
        entity.setInicioActividades(inicioActNorm);
        entity.setDomicilioFiscal(domicilioNorm);
        entity.setCategoriaMonotributo(categoriaNorm);
        entity.setTopeAnualMonotributo(topeNorm);
        entity.setAliasCbu(nuevoAlias);
        entity.setTitularCuenta(nuevoTitular);
        entity.setPuntoVentaDefault(pvDefault);
        entity.setListaPrecioDefault(lpDefault);
        entity.setFechaModificacion(new Date());

        ConfiguracionEmisor saved = configRepository.save(entity);
        if (auditoriaService != null) {
            auditoriaService.registrar(
                    "CONFIGURACION", "EDITAR", "CONFIGURACION_EMISOR", saved.getId(), saved.getCuit(),
                    "Actualizó la configuración fiscal del emisor (" + saved.getRazonSocial() + ")",
                    "CRITICO",
                    cambios.isEmpty() ? null : cambios);
        }
        return convertirADTO(saved);
    }

    private static void registrarCambio(Map<String, Object> map, String campo, String antes, String despues) {
        if (!Objects.equals(antes, despues)) {
            map.put(campo, Map.of("antes", antes != null ? antes : "—", "despues", despues != null ? despues : "—"));
        }
    }

    private ConfiguracionEmisor crearFallbackEnMemoria() {
        String razon = defaultRazonSocial != null ? defaultRazonSocial : "Martín Alejandro Gómez";
        return ConfiguracionEmisor.builder()
                .nombreFantasia(defaultNombreFantasia != null ? defaultNombreFantasia : "Facturitas")
                .razonSocial(razon)
                .cuit(formatearCuit(defaultCuit))
                .condicionIva(normalizarCondicionDefault(defaultCondicionIva))
                .ingresosBrutos(defaultIngresosBrutos != null ? defaultIngresosBrutos : "Exento")
                .inicioActividades(defaultInicioActividades != null ? defaultInicioActividades : "01/01/2024")
                .domicilioFiscal("Av. San Martín 1140, Mendoza")
                .categoriaMonotributo("E")
                .topeAnualMonotributo(new BigDecimal("26977793.00"))
                .aliasCbu("facturitas.demo.mp")
                .titularCuenta(razon)
                .fechaModificacion(new Date())
                .build();
    }

    private static String normalizarCondicionDefault(String raw) {
        if (raw == null || raw.isBlank()) return "MONOTRIBUTO";
        String up = raw.trim().toUpperCase();
        if (up.contains("INSCRIPTO")) return "RESPONSABLE_INSCRIPTO";
        if (up.contains("EXENTO")) return "EXENTO";
        return "MONOTRIBUTO";
    }

    private static String validarYNormalizarCuit(String raw) {
        String digits = raw == null ? "" : raw.replaceAll("\\D", "");
        if (digits.length() != 11) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El CUIT debe tener exactamente 11 dígitos");
        }
        int[] pesos = {5, 4, 3, 2, 7, 6, 5, 4, 3, 2};
        int suma = 0;
        for (int i = 0; i < 10; i++) {
            suma += (digits.charAt(i) - '0') * pesos[i];
        }
        int resto = 11 - (suma % 11);
        int esperado = resto == 11 ? 0 : resto;
        int verificador = digits.charAt(10) - '0';
        if (esperado == 10 || verificador != esperado) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El dígito verificador del CUIT es inválido (Módulo 11 ARCA)");
        }
        return digits.substring(0, 2) + "-" + digits.substring(2, 10) + "-" + digits.substring(10);
    }

    private ConfiguracionEmisorDTO convertirADTO(ConfiguracionEmisor c) {
        return ConfiguracionEmisorDTO.builder()
                .modoArca(getModoArca())
                .nombreFantasia(c.getNombreFantasia())
                .razonSocial(c.getRazonSocial())
                .cuit(c.getCuit())
                .condicionIva(c.getCondicionIva())
                .ingresosBrutos(c.getIngresosBrutos())
                .inicioActividades(c.getInicioActividades())
                .domicilioFiscal(c.getDomicilioFiscal())
                .categoriaMonotributo(c.getCategoriaMonotributo())
                .topeAnualMonotributo(c.getTopeAnualMonotributo())
                .aliasCbu(c.getAliasCbu())
                .titularCuenta(c.getTitularCuenta())
                .puntoVentaDefaultId(c.getPuntoVentaDefault() != null ? c.getPuntoVentaDefault().getId() : null)
                .listaPrecioDefaultId(c.getListaPrecioDefault() != null ? c.getListaPrecioDefault().getId() : null)
                .fechaModificacion(c.getFechaModificacion())
                .build();
    }

    private static String formatearCuit(Long cuitValor) {
        if (cuitValor == null || cuitValor <= 0) return "20-30456781-4";
        String raw = String.format("%011d", cuitValor);
        return raw.length() == 11 ? raw.substring(0, 2) + "-" + raw.substring(2, 10) + "-" + raw.substring(10) : raw;
    }
}
