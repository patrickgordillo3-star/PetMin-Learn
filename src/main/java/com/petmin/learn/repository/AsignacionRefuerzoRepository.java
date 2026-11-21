package com.petmin.learn.repository;

import com.petmin.learn.entity.AsignacionRefuerzo;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AsignacionRefuerzoRepository extends JpaRepository<AsignacionRefuerzo, Long> {
    @EntityGraph(attributePaths = {"estudiante", "estudiante.aula", "tema", "docenteResponsable"})
    List<AsignacionRefuerzo> findAllByOrderByFechaCreacionDesc();
    @EntityGraph(attributePaths = {"estudiante", "estudiante.aula", "tema", "docenteResponsable"})
    List<AsignacionRefuerzo> findByEstudianteIdOrderByFechaCreacionDesc(Long estudianteId);
    @Query("select a from AsignacionRefuerzo a join fetch a.estudiante e join fetch e.aula au " +
            "join fetch a.tema join fetch a.docenteResponsable where " +
            "(:aulaId is null or au.id = :aulaId) and (:estudianteId is null or e.id = :estudianteId) " +
            "order by a.fechaCreacion desc")
    List<AsignacionRefuerzo> buscar(@Param("aulaId") Long aulaId, @Param("estudianteId") Long estudianteId);
    @Override
    @EntityGraph(attributePaths = {"estudiante", "estudiante.aula", "tema", "docenteResponsable"})
    Optional<AsignacionRefuerzo> findById(Long id);
    long countByEstado(com.petmin.learn.entity.EstadoAsignacion estado);
}
