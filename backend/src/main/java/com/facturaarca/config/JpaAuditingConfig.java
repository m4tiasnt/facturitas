package com.facturaarca.config;

import com.facturaarca.entities.Usuario;
import com.facturaarca.repository.UsuarioRepository;
import com.facturaarca.security.CustomUserDetails;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

/**
 * Habilita Spring Data JPA Auditing para poblar automáticamente fechaAlta,
 * fechaModificacion, usuarioCarga y usuarioModificacion en todas las entidades AuditoriaApp.
 */
@Configuration
@EnableJpaAuditing(auditorAwareRef = "auditorProvider")
public class JpaAuditingConfig {

    private static final Long FALLBACK_ADMIN_USER_ID = 1L;

    @Bean
    public AuditorAware<Usuario> auditorProvider(UsuarioRepository usuarioRepository) {
        return () -> {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.isAuthenticated() && auth.getPrincipal() instanceof CustomUserDetails details) {
                return Optional.of(usuarioRepository.getReferenceById(details.getId()));
            }
            // Fallback seguro para contextos sin HTTP (startup, jobs, tests)
            return Optional.of(usuarioRepository.getReferenceById(FALLBACK_ADMIN_USER_ID));
        };
    }
}
