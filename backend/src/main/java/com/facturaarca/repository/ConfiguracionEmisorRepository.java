package com.facturaarca.repository;

import com.facturaarca.entities.ConfiguracionEmisor;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ConfiguracionEmisorRepository extends JpaRepository<ConfiguracionEmisor, Long> {

    @EntityGraph(attributePaths = {"puntoVentaDefault", "listaPrecioDefault"})
    @Query("SELECT c FROM ConfiguracionEmisor c ORDER BY c.id ASC")
    java.util.List<ConfiguracionEmisor> findAllOrdered();

    default Optional<ConfiguracionEmisor> findSingleton() {
        return findAllOrdered().stream().findFirst();
    }
}
