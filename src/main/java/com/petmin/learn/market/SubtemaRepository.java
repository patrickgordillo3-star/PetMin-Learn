package com.petmin.learn.market;
import java.util.*;
import org.springframework.data.jpa.repository.*;
public interface SubtemaRepository extends JpaRepository<Subtema,Long>{
 @EntityGraph(attributePaths={"tema","tema.asignatura"}) List<Subtema> findAllByOrderByNombreAsc();
 Optional<Subtema> findByTemaIdAndNombreIgnoreCase(Long temaId,String nombre);
}
