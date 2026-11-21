package com.petmin.learn.repository;

import com.petmin.learn.entity.MarcaInicializacion;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MarcaInicializacionRepository extends JpaRepository<MarcaInicializacion, String> {
}
