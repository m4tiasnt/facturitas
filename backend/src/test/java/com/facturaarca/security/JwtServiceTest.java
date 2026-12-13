package com.facturaarca.security;

import com.facturaarca.entities.Usuario;
import com.facturaarca.enums.RolUsuario;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String SECRET_LARGO = "clave-secreta-de-prueba-muy-segura-con-mas-de-32-bytes";

    private static CustomUserDetails crearUserDetails(String username, RolUsuario rol, boolean activo) {
        Usuario u = Usuario.builder()
                .usuario(username)
                .clave("hash")
                .nombre("Nombre")
                .apellido("Apellido")
                .email(username + "@facturitas.local")
                .rol(rol)
                .activo(activo)
                .build();
        u.setId(42L);
        return new CustomUserDetails(u);
    }

    @Test
    void generaYValidaTokenConSecretLargoYExtractUsername() {
        JwtService jwtService = new JwtService(SECRET_LARGO, 60_000L);
        CustomUserDetails userDetails = crearUserDetails("admin", RolUsuario.ADMIN, true);

        String token = jwtService.generateToken(userDetails);

        assertThat(token).isNotBlank();
        assertThat(jwtService.extractUsername(token)).isEqualTo("admin");
        assertThat(jwtService.isTokenValid(token, userDetails)).isTrue();
    }

    @Test
    void soportaSecretCortoMedianteDerivacionSha256() {
        JwtService jwtService = new JwtService("corto", 60_000L);
        CustomUserDetails userDetails = crearUserDetails("facturador", RolUsuario.FACTURADOR, true);

        String token = jwtService.generateToken(userDetails);

        assertThat(jwtService.extractUsername(token)).isEqualTo("facturador");
        assertThat(jwtService.isTokenValid(token, userDetails)).isTrue();
    }

    @Test
    void rechazaTokenCuandoPerteneceAOtroUsuario() {
        JwtService jwtService = new JwtService(SECRET_LARGO, 60_000L);
        CustomUserDetails admin = crearUserDetails("admin", RolUsuario.ADMIN, true);
        CustomUserDetails otro = crearUserDetails("clopez", RolUsuario.FACTURADOR, true);

        String token = jwtService.generateToken(admin);

        assertThat(jwtService.isTokenValid(token, otro)).isFalse();
    }

    @Test
    void rechazaTokenExpirado() {
        JwtService jwtService = new JwtService(SECRET_LARGO, -1_000L);
        CustomUserDetails userDetails = crearUserDetails("admin", RolUsuario.ADMIN, true);

        String token = jwtService.generateToken(userDetails);

        assertThatThrownBy(() -> jwtService.isTokenValid(token, userDetails))
                .isInstanceOf(ExpiredJwtException.class);
    }

    @Test
    void rechazaTokenAlterado() {
        JwtService jwtService = new JwtService(SECRET_LARGO, 60_000L);
        CustomUserDetails userDetails = crearUserDetails("admin", RolUsuario.ADMIN, true);

        String token = jwtService.generateToken(userDetails);
        String alterado = token.substring(0, token.length() - 4) + "XXXX";

        assertThatThrownBy(() -> jwtService.extractUsername(alterado))
                .isInstanceOf(JwtException.class);
    }
}
