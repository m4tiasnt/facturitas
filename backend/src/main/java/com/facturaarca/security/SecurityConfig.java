package com.facturaarca.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final CustomUserDetailsService userDetailsService;
    private final ObjectMapper objectMapper;

    @Value("${cors.allowed-origins:http://localhost:5173}")
    private String allowedOriginsConfig;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .cors(Customizer.withDefaults())
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((request, response, authException) -> {
                            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
                            objectMapper.writeValue(
                                    response.getWriter(),
                                    Map.of("mensaje", "No autenticado. Iniciá sesión para continuar.")
                            );
                        })
                        .accessDeniedHandler((request, response, accessDeniedException) -> {
                            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
                            objectMapper.writeValue(
                                    response.getWriter(),
                                    Map.of("mensaje", "No tenés permisos suficientes para realizar esta acción.")
                            );
                        })
                )
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/config/sistema").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/public/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/public/presupuestos/*/responder").permitAll()
                        .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
                        .requestMatchers("/actuator/health").permitAll()

                        // Frontend SPA y recursos estáticos (contenedor único)
                        .requestMatchers(HttpMethod.GET,
                                "/", "/index.html", "/assets/**",
                                "/favicon.ico", "/favicon.svg", "/apple-touch-icon.png",
                                "/icon-192.png", "/icon-512.png", "/maskable-512.png", "/site.webmanifest",
                                "/login", "/p/**", "/c/**",
                                "/comprobantes", "/comprobantes/**", "/facturas",
                                "/presupuestos", "/cobros", "/clientes", "/articulos",
                                "/catalogos", "/auditoria", "/puntos-venta", "/usuarios", "/configuracion"
                        ).permitAll()

                        // Solo ADMIN: usuarios, configuración fiscal y ABM de puntos de venta
                        .requestMatchers("/api/usuarios/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/config/emisor").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/puntos-venta/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/puntos-venta/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/puntos-venta/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/puntos-venta/**").hasRole("ADMIN")

                        // Auditoría global y exportación: ADMIN y CONTADOR (historial de entidad puntual validado en controlador)
                        .requestMatchers(HttpMethod.GET, "/api/auditoria/entidad/**").authenticated()
                        .requestMatchers("/api/auditoria/**").hasAnyRole("ADMIN", "CONTADOR")

                        // Reportes contables fiscales (Libro IVA Ventas): solo ADMIN y CONTADOR
                        .requestMatchers(HttpMethod.GET, "/api/reportes/libro-iva-ventas/**").hasAnyRole("ADMIN", "CONTADOR")
                        .requestMatchers(HttpMethod.GET, "/api/reportes/libro-iva-ventas").hasAnyRole("ADMIN", "CONTADOR")

                        // ADMIN y ENCARGADO: catálogo, precios, stock, notas de crédito y anulaciones
                        .requestMatchers(HttpMethod.POST, "/api/articulos/**").hasAnyRole("ADMIN", "ENCARGADO")
                        .requestMatchers(HttpMethod.PUT, "/api/articulos/**").hasAnyRole("ADMIN", "ENCARGADO")
                        .requestMatchers(HttpMethod.DELETE, "/api/articulos/**").hasAnyRole("ADMIN", "ENCARGADO")
                        .requestMatchers(HttpMethod.POST, "/api/listas-precio/**").hasAnyRole("ADMIN", "ENCARGADO")
                        .requestMatchers(HttpMethod.PUT, "/api/listas-precio/**").hasAnyRole("ADMIN", "ENCARGADO")
                        .requestMatchers(HttpMethod.POST, "/api/rubros/**").hasAnyRole("ADMIN", "ENCARGADO")
                        .requestMatchers(HttpMethod.PUT, "/api/rubros/**").hasAnyRole("ADMIN", "ENCARGADO")
                        .requestMatchers(HttpMethod.POST, "/api/marcas/**").hasAnyRole("ADMIN", "ENCARGADO")
                        .requestMatchers(HttpMethod.PUT, "/api/marcas/**").hasAnyRole("ADMIN", "ENCARGADO")
                        .requestMatchers(HttpMethod.POST, "/api/stock/**").hasAnyRole("ADMIN", "ENCARGADO")
                        .requestMatchers(HttpMethod.POST, "/api/facturas/*/nota-credito").hasAnyRole("ADMIN", "ENCARGADO")
                        .requestMatchers(HttpMethod.POST, "/api/facturas/*/anular").hasAnyRole("ADMIN", "ENCARGADO")
                        .requestMatchers(HttpMethod.DELETE, "/api/cobros/**").hasAnyRole("ADMIN", "ENCARGADO")

                        // ADMIN, ENCARGADO y FACTURADOR: operación comercial (CONTADOR queda solo lectura)
                        .requestMatchers(HttpMethod.POST, "/api/facturas/**").hasAnyRole("ADMIN", "ENCARGADO", "FACTURADOR")
                        .requestMatchers(HttpMethod.PUT, "/api/facturas/**").hasAnyRole("ADMIN", "ENCARGADO", "FACTURADOR")
                        .requestMatchers(HttpMethod.DELETE, "/api/facturas/**").hasAnyRole("ADMIN", "ENCARGADO", "FACTURADOR")
                        .requestMatchers(HttpMethod.POST, "/api/presupuestos/**").hasAnyRole("ADMIN", "ENCARGADO", "FACTURADOR")
                        .requestMatchers(HttpMethod.PUT, "/api/presupuestos/**").hasAnyRole("ADMIN", "ENCARGADO", "FACTURADOR")
                        .requestMatchers(HttpMethod.PATCH, "/api/presupuestos/**").hasAnyRole("ADMIN", "ENCARGADO", "FACTURADOR")
                        .requestMatchers(HttpMethod.DELETE, "/api/presupuestos/**").hasAnyRole("ADMIN", "ENCARGADO", "FACTURADOR")
                        .requestMatchers(HttpMethod.POST, "/api/cobros/**").hasAnyRole("ADMIN", "ENCARGADO", "FACTURADOR")
                        .requestMatchers(HttpMethod.POST, "/api/abonos/**").hasAnyRole("ADMIN", "ENCARGADO", "FACTURADOR")
                        .requestMatchers(HttpMethod.PUT, "/api/abonos/**").hasAnyRole("ADMIN", "ENCARGADO", "FACTURADOR")
                        .requestMatchers(HttpMethod.PATCH, "/api/abonos/**").hasAnyRole("ADMIN", "ENCARGADO", "FACTURADOR")
                        .requestMatchers(HttpMethod.DELETE, "/api/abonos/**").hasAnyRole("ADMIN", "ENCARGADO", "FACTURADOR")
                        .requestMatchers(HttpMethod.POST, "/api/clientes/**").hasAnyRole("ADMIN", "ENCARGADO", "FACTURADOR")
                        .requestMatchers(HttpMethod.PUT, "/api/clientes/**").hasAnyRole("ADMIN", "ENCARGADO", "FACTURADOR")
                        .requestMatchers(HttpMethod.DELETE, "/api/clientes/**").hasAnyRole("ADMIN", "ENCARGADO", "FACTURADOR")

                        // Cambio de contraseña propio (cualquier usuario autenticado)
                        .requestMatchers(HttpMethod.PUT, "/api/auth/cambiar-clave").authenticated()

                        // Lectura (GET) disponible para todos los roles autenticados; otros métodos no listados se bloquean
                        .requestMatchers(HttpMethod.GET, "/api/**").authenticated()
                        .requestMatchers("/api/**").denyAll()
                        .anyRequest().authenticated()
                )
                .authenticationProvider(authenticationProvider())
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        List<String> origins = Arrays.stream(allowedOriginsConfig.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();

        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(origins);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setExposedHeaders(List.of("Content-Disposition"));
        config.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);
        return source;
    }

    @Bean
    public AuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
