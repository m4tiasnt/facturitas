package com.facturaarca.controllers;

import com.facturaarca.arca.ArcaGateway;
import com.facturaarca.config.JpaAuditingConfig;
import com.facturaarca.dto.DashboardResumenDTO;
import com.facturaarca.dto.PuntoVentaDTO;
import com.facturaarca.dto.UsuarioDTO;
import com.facturaarca.entities.Usuario;
import com.facturaarca.enums.RolUsuario;
import com.facturaarca.security.CustomUserDetails;
import com.facturaarca.security.CustomUserDetailsService;
import com.facturaarca.security.JwtAuthenticationFilter;
import com.facturaarca.security.JwtService;
import com.facturaarca.security.SecurityConfig;
import com.facturaarca.services.ArticuloService;
import com.facturaarca.services.CatalogoService;
import com.facturaarca.services.ClienteService;
import com.facturaarca.services.DashboardService;
import com.facturaarca.services.PuntoVentaService;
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
                UsuarioRestController.class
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
    @MockBean private DashboardService dashboardService;
    @MockBean private ClienteService clienteService;
    @MockBean private ArticuloService articuloService;
    @MockBean private CatalogoService catalogoService;
    @MockBean private PuntoVentaService puntoVentaService;
    @MockBean private UsuarioService usuarioService;

    private String adminToken;
    private String facturadorToken;

    @BeforeEach
    void setUp() {
        Usuario admin = Usuario.builder()
                .usuario("admin").clave("hash").nombre("Admin").apellido("Sis")
                .email("admin@facturitas.local").rol(RolUsuario.ADMIN).activo(true).build();
        admin.setId(1L);
        CustomUserDetails adminDetails = new CustomUserDetails(admin);

        Usuario fact = Usuario.builder()
                .usuario("facturador").clave("hash").nombre("María").apellido("García")
                .email("facturador@facturitas.local").rol(RolUsuario.FACTURADOR).activo(true).build();
        fact.setId(2L);
        CustomUserDetails factDetails = new CustomUserDetails(fact);

        when(userDetailsService.loadUserByUsername("admin")).thenReturn(adminDetails);
        when(userDetailsService.loadUserByUsername("facturador")).thenReturn(factDetails);

        adminToken = jwtService.generateToken(adminDetails);
        facturadorToken = jwtService.generateToken(factDetails);
    }

    @Test
    void configSistemaEsPublicoYDashboardRequiereAutenticacion() throws Exception {
        when(arcaGateway.getModoOperacion()).thenReturn("SIMULACION");

        mockMvc.perform(get("/api/config/sistema"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.modoArca").value("SIMULACION"));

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
                        .header("Authorization", "Bearer " + facturadorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalFacturadoMesActual").value(1000.00));
    }

    @Test
    void endpointsAdminRechazanFacturadorCon403YPermitenAdmin() throws Exception {
        mockMvc.perform(get("/api/usuarios")
                        .header("Authorization", "Bearer " + facturadorToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensaje").exists());

        mockMvc.perform(post("/api/puntos-venta")
                        .header("Authorization", "Bearer " + facturadorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"numero\":9,\"descripcion\":\"Test\"}"))
                .andExpect(status().isForbidden());

        when(puntoVentaService.listar(false)).thenReturn(List.of(new PuntoVentaDTO(1L, 1, "Casa Central")));
        mockMvc.perform(get("/api/puntos-venta")
                        .header("Authorization", "Bearer " + facturadorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].numero").value(1));

        when(usuarioService.crear(any())).thenReturn(UsuarioDTO.builder()
                .id(10L).usuario("nuevo").nombre("N").apellido("A")
                .email("n@mail.com").rol(RolUsuario.FACTURADOR).activo(true).build());
        mockMvc.perform(post("/api/usuarios")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuario\":\"nuevo\",\"clave\":\"123456\",\"nombre\":\"N\",\"apellido\":\"A\",\"email\":\"n@mail.com\",\"rol\":\"FACTURADOR\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.usuario").value("nuevo"));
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
                        .header("Authorization", "Bearer " + facturadorToken)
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
}
