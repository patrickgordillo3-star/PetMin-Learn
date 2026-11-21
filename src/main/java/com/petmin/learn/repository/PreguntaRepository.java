package com.petmin.learn.repository;

import com.petmin.learn.entity.EstadoPregunta;
import com.petmin.learn.entity.NivelDificultad;
import com.petmin.learn.entity.Pregunta;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PreguntaRepository extends JpaRepository<Pregunta, Long> {

    @EntityGraph(attributePaths = {"tema", "tema.asignatura"})
    List<Pregunta> findAllByOrderByIdDesc();

    @EntityGraph(attributePaths = {"tema", "tema.asignatura"})
    List<Pregunta> findByTemaIdOrderByIdDesc(Long temaId);

    @EntityGraph(attributePaths = {"tema", "tema.asignatura"})
    List<Pregunta> findByDificultadOrderByIdDesc(NivelDificultad dificultad);

    @EntityGraph(attributePaths = {"tema", "tema.asignatura"})
    List<Pregunta> findByTemaIdAndDificultadOrderByIdDesc(Long temaId, NivelDificultad dificultad);

    @EntityGraph(attributePaths = {"tema", "tema.asignatura"})
    List<Pregunta> findByEstadoAndTemaIdAndDificultadOrderByIdAsc(EstadoPregunta estado, Long temaId, NivelDificultad dificultad);

    @EntityGraph(attributePaths = {"tema", "tema.asignatura"})
    List<Pregunta> findByEstadoOrderByTemaNombreAscIdAsc(EstadoPregunta estado);

    @EntityGraph(attributePaths = {"tema", "tema.asignatura"})
    List<Pregunta> findByIdIn(List<Long> ids);

    java.util.Optional<Pregunta> findByEnunciado(String enunciado);

    List<Pregunta> findAllByEnunciado(String enunciado);

    long countByDificultad(NivelDificultad dificultad);

    long countByEstado(EstadoPregunta estado);

    @Modifying
    @Query("update Pregunta p set p.enunciado = :enunciadoNuevo, p.explicacion = :explicacionNueva where p.id = :id")
    int actualizarTextoInicialPorId(@Param("id") Long id,
                                    @Param("enunciadoNuevo") String enunciadoNuevo,
                                    @Param("explicacionNueva") String explicacionNueva);
}
