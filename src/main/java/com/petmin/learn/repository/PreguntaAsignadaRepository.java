package com.petmin.learn.repository;

import com.petmin.learn.entity.PreguntaAsignada;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PreguntaAsignadaRepository extends JpaRepository<PreguntaAsignada, Long> {
    @EntityGraph(attributePaths = {"pregunta", "pregunta.tema"})
    List<PreguntaAsignada> findByAsignacionIdOrderByOrdenPresentacionAsc(Long asignacionId);
    boolean existsByPreguntaId(Long preguntaId);
    long countByAsignacionId(Long asignacionId);
}
