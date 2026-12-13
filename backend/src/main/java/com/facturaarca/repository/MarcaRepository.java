package com.facturaarca.repository;

import com.facturaarca.entities.Marca;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MarcaRepository extends JpaRepository<Marca, Long> {

    List<Marca> findByFechaBajaIsNullOrderByCodigoAscDenominacionAsc();

    Optional<Marca> findByIdAndFechaBajaIsNull(Long id);

    boolean existsByCodigo(Integer codigo);

    boolean existsByCodigoAndIdNot(Integer codigo, Long id);
}
