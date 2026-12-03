package com.petmin.learn.repository;

import com.petmin.learn.entity.Tema;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TemaRepository extends JpaRepository<Tema, Long> {
    @org.springframework.data.jpa.repository.EntityGraph(attributePaths="asignatura")
    List<Tema> findAllByOrderByNombreAsc();
}
