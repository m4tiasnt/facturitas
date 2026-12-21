package com.facturaarca.controllers;

import com.facturaarca.arca.ArcaGateway;
import com.facturaarca.config.JpaAuditingConfig;
import com.facturaarca.dto.DashboardResumenDTO;
import com.facturaarca.dto.PresupuestoPublicoDTO;
import com.facturaarca.dto.PuntoVentaDTO;
import com.facturaarca.dto.UsuarioDTO;
import com.facturaarca.entities.Usuario;
import com.facturaarca.enums.EstadoPresupuesto;
import com.facturaarca.enums.RolUsuario;
import com.facturaarca.security.CustomUserDetails;
import com.facturaarca.security.CustomUserDetailsService;
import com.facturaarca.security.JwtAuthenticationFilter;
import com.facturaarca.security.JwtService;
import com.facturaarca.security.SecurityConfig;
import com.facturaarca.services.ArticuloService;
import com.facturaarca.services.CatalogoService;
import com.facturaarca.services.ClienteService;
import com.facturaarca.services.ConfiguracionService;
import com.facturaarca.services.DashboardService;
import com.facturaarca.services.EnlacePublicoService;
import com.facturaarca.services.LibroIvaVentasService;
import com.facturaarca.services.ListaPrecioMasivaService;
import com.facturaarca.services.PuntoVentaService;
import com.facturaarca.services.ReporteService;
import com.facturaarca.services.UsuarioService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        controllers = {
                ConfigRestController.class,
                DashboardRestController.class,
                ClienteRestController.class,
                ArticuloRestController.class,
                CatalogoRestController.class,
                PuntoVentaRestController.class,
                UsuarioRestController.class,
                PublicDocumentoRestController.class,
                ReporteRestController.class
        },
        excludeFilters = @ComponentScan.Filter(
                type = FilterType.ASSIGNABLE_TYPE,
                classes = JpaAuditingConfig.class
        )
)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtService.class, ManejadorErrores.class})
@TestPropertySource(properties = {
        "jwt.secret=test-secret-for-webmvc-tests-minimum-32-bytes!!",
        "jwt.expiration-ms=3600000"
})
class SecurityAndValidationWebMvcTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtService jwtService;

    @MockBean private CustomUserDetailsService userDetailsService;
    @MockBean private ArcaGateway arcaGateway;
    @MockBean private ConfiguracionService configuracionService;
    @MockBean private ListaPrecioMasivaService listaPrecioMasivaService;
    @MockBean private DashboardService dashboardService;
    @MockBean private ClienteService clienteService;
    @MockBean private ArticuloService articuloService;
    @MockBean private CatalogoService catalogoService;
    @MockBean private PuntoVentaService puntoVentaService;
    @MockBean private UsuarioService usuarioService;
    @MockBean private EnlacePublicoService enlacePublicoService;
    @MockBean private ReporteService reporteService;
    @MockBean private LibroIvaVentasService libroIvaVentasService;

    private String adminToken;
    private String encargadoToken;
    private String facturadorToken;
    private String contadorToken;

    @BeforeEach
    void setUp() {
        Usuario admin = Usuario.builder()
                .usuario("admin").clave("hash").nombre("Admin").apellido("Sis")
                .email("admin@facturitas.local").rol(RolUsuario.ADMIN).activo(true).build();
        admin.setId(1L);
        CustomUserDetails adminDetails = new CustomUserDetails(admin);

        Usuario enc = Usuario.builder()
                .usuario("encargado").clave("hash").nombre("Lucas").apellido("Fernández")
                .email("encargado@facturitas.local").rol(RolUsuario.ENCARGADO).activo(true).build();
        enc.setId(3L);
        CustomUserDetails encDetails = new CustomUserDetails(enc);

        Usuario fact = Usuario.builder()
                .usuario("facturador").clave("hash").nombre("María").apellido("García")
                .email("facturador@facturitas.local").rol(RolUsuario.FACTURADOR).activo(true).build();
        fact.setId(2L);
        CustomUserDetails factDetails = new CustomUserDetails(fact);

        Usuario cont = Usuario.builder()
                .usuario("contador").clave("hash").nombre("Valeria").apellido("Ríos")
                .email("contador@facturitas.local").rol(RolUsuario.CONTADOR).activo(true).build();
        cont.setId(4L);
        CustomUserDetails contDetails = new CustomUserDetails(cont);

        when(userDetailsService.loadUserByUsername("admin")).thenReturn(adminDetails);
        when(userDetailsService.loadUserByUsername("encargado")).thenReturn(encDetails);
        when(userDetailsService.loadUserByUsername("facturador")).thenReturn(factDetails);
        when(userDetailsService.loadUserByUsername("contador")).thenReturn(contDetails);

        adminToken = jwtService.generateToken(adminDetails);
        encargadoToken = jwtService.generateToken(encDetails);
        facturadorToken = jwtService.generateToken(factDetails);
        contadorToken = jwtService.generateToken(contDetails);
    }

    @Test
    void configSistemaEsPublicoYDashboardRequiereAutenticacion() throws Exception {
        when(configuracionService.getModoArca()).thenReturn("SIMULACION");
        when(configuracionService.isModoDemo()).thenReturn(true);

        mockMvc.perform(get("/api/config/sistema"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.modoArca").value("SIMULACION"))
                .andExpect(jsonPath("$.modoDemo").value(true))
                .andExpect(jsonPath("$.emisor.cuit").doesNotExist());

        mockMvc.perform(get("/api/dashboard/resumen"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").exists());

        when(dashboardService.obtenerResumen()).thenReturn(DashboardResumenDTO.builder()
                .totalFacturadoMesActual(new BigDecimal("1000.00"))
                .totalFacturadoTotal(new BigDecimal("5000.00"))
                .facturacionMensual(List.of())
                .topClientes(List.of())
                .ultimasFacturas(List.of())
                .build());

        mockMvc.perform(get("/api/dashboard/resumen")
                        .header("Authorization", "Bearer " + contadorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalFacturadoMesActual").value(1000.00));
    }

    @Test
    void permisosPorRolSeAplicanCorrectamente() throws Exception {
        // FACTURADOR y ENCARGADO no pueden gestionar usuarios ni puntos de venta
        mockMvc.perform(get("/api/usuarios")
                        .header("Authorization", "Bearer " + encargadoToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/puntos-venta")
                        .header("Authorization", "Bearer " + facturadorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"numero\":9,\"descripcion\":\"Test\"}"))
                .andExpect(status().isForbidden());

        // FACTURADOR no puede crear artículos, pero ENCARGADO sí (falla en validación 400 -> pasó autorización)
        mockMvc.perform(post("/api/articulos")
                        .header("Authorization", "Bearer " + facturadorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"A1\",\"denominacion\":\"Prod\",\"precios\":[{\"listaPrecioId\":1,\"precioVenta\":100}]}"))
                .andExpect(status().isForbidden());

        // CONTADOR es solo lectura: GET permitido, POST clientes rechazado con 403
        when(puntoVentaService.listar(false)).thenReturn(List.of(new PuntoVentaDTO(1L, 1, "Casa Central")));
        mockMvc.perform(get("/api/puntos-venta")
                        .header("Authorization", "Bearer " + contadorToken))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/clientes")
                        .header("Authorization", "Bearer " + contadorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cuitCuil\":\"30-71589234-9\",\"denominacion\":\"Cliente\"}"))
                .andExpect(status().isForbidden());

        // Libro IVA Ventas restringido a ADMIN y CONTADOR (FACTURADOR y ENCARGADO reciben 403)
        mockMvc.perform(get("/api/reportes/libro-iva-ventas?anio=2026&mes=12")
                        .header("Authorization", "Bearer " + facturadorToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/reportes/libro-iva-ventas?anio=2026&mes=12")
                        .header("Authorization", "Bearer " + encargadoToken))
                .andExpect(status().isForbidden());

        when(libroIvaVentasService.calcular(2026, 12)).thenReturn(
                com.facturaarca.dto.LibroIvaVentasDTO.builder()
                        .anio(2026).mes(12).periodoLabel("Diciembre 2026")
                        .cantidadComprobantes(0).cantidadNotasCredito(0)
                        .filas(List.of()).build());
        mockMvc.perform(get("/api/reportes/libro-iva-ventas?anio=2026&mes=12")
                        .header("Authorization", "Bearer " + contadorToken))
                .andExpect(status().isOk());

        // Anular cobro restringido a ADMIN y ENCARGADO (FACTURADOR recibe 403)
        mockMvc.perform(delete("/api/cobros/1")
                        .header("Authorization", "Bearer " + facturadorToken))
                .andExpect(status().isForbidden());

        // ADMIN crea usuario OK
        when(usuarioService.crear(any())).thenReturn(UsuarioDTO.builder()
                .id(10L).usuario("nuevo").nombre("N").apellido("A")
                .email("n@mail.com").rol(RolUsuario.ENCARGADO).activo(true).build());
        mockMvc.perform(post("/api/usuarios")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuario\":\"nuevo\",\"clave\":\"123456\",\"nombre\":\"N\",\"apellido\":\"A\",\"email\":\"n@mail.com\",\"rol\":\"ENCARGADO\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rol").value("ENCARGADO"));
    }

    @Test
    void validacionBeanDevuelve400ConFormatoUniforme() throws Exception {
        mockMvc.perform(post("/api/clientes")
                        .header("Authorization", "Bearer " + facturadorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cuitCuil\":\"invalido\",\"denominacion\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").isNotEmpty());

        mockMvc.perform(post("/api/articulos")
                        .header("Authorization", "Bearer " + encargadoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"A1\",\"denominacion\":\"Prod\",\"precios\":[{\"listaPrecioId\":1,\"precioVenta\":0}]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").isNotEmpty());

        mockMvc.perform(delete("/api/puntos-venta/1")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        when(usuarioService.actualizar(eq(2L), any(), eq(1L))).thenReturn(
                UsuarioDTO.builder().id(2L).usuario("facturador").nombre("María").apellido("García")
                        .rol(RolUsuario.FACTURADOR).activo(true).build());
        mockMvc.perform(put("/api/usuarios/2")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"María\",\"apellido\":\"García\",\"email\":\"facturador@facturitas.local\",\"rol\":\"FACTURADOR\",\"activo\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(2));
    }

    @Test
    void enlacesPublicosSonAccesiblesSinJwtYValidanRespuesta() throws Exception {
        String token = "AbCdEfGhIjKlMnOpQrStUvWxYz012345";
        when(enlacePublicoService.obtenerPresupuestoPublico(token)).thenReturn(
                PresupuestoPublicoDTO.builder()
                        .numeroFormateado("P-00001")
                        .estado(EstadoPresupuesto.ENVIADO)
                        .puedeResponder(true)
                        .importeTotal(new BigDecimal("45000.00"))
                        .build()
        );

        mockMvc.perform(get("/api/public/presupuestos/" + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.numeroFormateado").value("P-00001"))
                .andExpect(jsonPath("$.puedeResponder").value(true));

        when(enlacePublicoService.responderPresupuestoPublico(eq(token), any())).thenReturn(
                PresupuestoPublicoDTO.builder()
                        .numeroFormateado("P-00001")
                        .estado(EstadoPresupuesto.ACEPTADO)
                        .puedeResponder(false)
                        .build()
        );

        mockMvc.perform(post("/api/public/presupuestos/" + token + "/responder")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"accion\":\"ACEPTAR\",\"comentario\":\"Conforme\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ACEPTADO"));
    }
}
