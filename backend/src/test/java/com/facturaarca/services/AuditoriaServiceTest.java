package com.facturaarca.services;

import com.facturaarca.entities.AuditoriaEvento;
import com.facturaarca.entities.Usuario;
import com.facturaarca.repository.AuditoriaEventoRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuditoriaServiceTest {

    @Mock private AuditoriaEventoRepository repository;
    @Mock private AuditorAware<Usuario> auditorAware;

    private AuditoriaService service;

    @BeforeEach
    void setUp() {
        service = new AuditoriaService(repository, auditorAware, new ObjectMapper());
    }

    @Test
    @SuppressWarnings("unchecked")
    void exportarCsvNeutralizaFormulasDePlanilla() {
        AuditoriaEvento ev = AuditoriaEvento.builder()
                .fecha(new Date())
                .usuarioNombre("admin")
                .usuarioRol("ADMIN")
                .modulo("COMPROBANTES")
                .accion("CREAR")
                .severidad("INFO")
                .referencia("=HYPERLINK(\"http://evil\")")
                .resumen("+SUM(A1:A2)")
                .build();
        ev.setId(1L);

        when(repository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(ev)));

        byte[] bytes = service.exportarCsv(null, null, null, null, null, null, null, null, null);
        String csv = new String(bytes, StandardCharsets.UTF_8);

        assertThat(csv).contains("\"'=HYPERLINK(\"\"http://evil\"\")\"");
        assertThat(csv).contains("\"'+SUM(A1:A2)\"");
    }
}
