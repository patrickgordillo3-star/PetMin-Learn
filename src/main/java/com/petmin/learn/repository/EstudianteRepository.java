package com.petmin.learn.repository;

import com.petmin.learn.entity.Estudiante;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EstudianteRepository extends JpaRepository<Estudiante, Long> {
    @EntityGraph(attributePaths = {"aula", "aula.docenteResponsable"})
    List<Estudiante> findAllByOrderByApellidosAscNombresAsc();
    @EntityGraph(attributePaths = {"aula", "aula.docenteResponsable"})
    List<Estudiante> findByAulaIdOrderByApellidosAscNombresAsc(Long aulaId);
    @EntityGraph(attributePaths = {"aula", "aula.docenteResponsable"})
    List<Estudiante> findByAulaIdAndActivoTrueOrderByApellidosAscNombresAsc(Long aulaId);
    @EntityGraph(attributePaths = {"aula", "aula.docenteResponsable"})
    @Query("""
            select e from Estudiante e
            where e.aula.id = coalesce(:aulaId, e.aula.id)
            and (cast(:busqueda as String) is null
                or lower(e.codigoInterno) like lower(concat('%', cast(:busqueda as String), '%'))
                or lower(e.nombres) like lower(concat('%', cast(:busqueda as String), '%'))
                or lower(e.apellidos) like lower(concat('%', cast(:busqueda as String), '%')))
            order by e.apellidos, e.nombres
            """)
    List<Estudiante> buscar(@Param("aulaId") Long aulaId, @Param("busqueda") String busqueda);
    long countByAulaId(Long aulaId);
    boolean existsByCodigoInternoIgnoreCase(String codigoInterno);
    boolean existsByCodigoInternoIgnoreCaseAndIdNot(String codigoInterno, Long id);
}
