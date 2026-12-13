package com.facturaarca.repository;

import com.facturaarca.entities.Rubro;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RubroRepository extends JpaRepository<Rubro, Long> {

    List<Rubro> findByFechaBajaIsNullOrderByCodigoAscDenominacionAsc();

    Optional<Rubro> findByIdAndFechaBajaIsNull(Long id);

    boolean existsByCodigo(Integer codigo);

    boolean existsByCodigoAndIdNot(Integer codigo, Long id);
}
