package com.petmin.learn.repository;

import com.petmin.learn.entity.Asignatura;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AsignaturaRepository extends JpaRepository<Asignatura, Long> {
    Optional<Asignatura> findByNombreIgnoreCase(String nombre);
}
