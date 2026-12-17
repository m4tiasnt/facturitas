package com.facturaarca.repository;

import com.facturaarca.entities.AuditoriaEvento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AuditoriaEventoRepository
        extends JpaRepository<AuditoriaEvento, Long>, JpaSpecificationExecutor<AuditoriaEvento> {

    List<AuditoriaEvento> findTop50ByEntidadTipoAndEntidadIdOrderByFechaDescIdDesc(String entidadTipo, Long entidadId);
}
