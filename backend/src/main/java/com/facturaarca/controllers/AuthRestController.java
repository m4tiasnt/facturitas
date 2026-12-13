package com.facturaarca.controllers;

import com.facturaarca.dto.LoginRequestDTO;
import com.facturaarca.dto.LoginResponseDTO;
import com.facturaarca.dto.UsuarioPerfilDTO;
import com.facturaarca.security.CustomUserDetails;
import com.facturaarca.security.JwtService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Autenticación", description = "Inicio de sesión y perfil del usuario autenticado")
public class AuthRestController {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    @PostMapping("/login")
    @Operation(summary = "Iniciar sesión con usuario y contraseña, devuelve JWT y perfil")
    public ResponseEntity<LoginResponseDTO> login(@Valid @RequestBody LoginRequestDTO request) {
        try {
            Authentication auth = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getUsuario().trim(), request.getClave())
            );
            CustomUserDetails userDetails = (CustomUserDetails) auth.getPrincipal();
            String token = jwtService.generateToken(userDetails);

            return ResponseEntity.ok(LoginResponseDTO.builder()
                    .token(token)
                    .usuario(UsuarioPerfilDTO.from(userDetails))
                    .build());
        } catch (DisabledException ex) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Tu cuenta se encuentra desactivada. Contactá a un administrador.");
        } catch (AuthenticationException ex) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "Usuario o contraseña incorrectos");
        }
    }

    @GetMapping("/me")
    @Operation(summary = "Devuelve el perfil del usuario autenticado actualmente")
    public ResponseEntity<UsuarioPerfilDTO> me(@AuthenticationPrincipal CustomUserDetails userDetails) {
        if (userDetails == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "No autenticado. Iniciá sesión para continuar.");
        }
        return ResponseEntity.ok(UsuarioPerfilDTO.from(userDetails));
    }
}
