package com.petmin.learn.dto;

import com.petmin.learn.entity.EstadoAsignacion;
import com.petmin.learn.entity.NivelDificultad;
import java.time.Instant;

public record AsignacionRefuerzoVistaDto(Long id, Long estudianteId, String estudiante,
                                         String aula, Long temaId, String tema,
                                         NivelDificultad dificultad, int cantidadPreguntas,
                                         Instant fechaCreacion, EstadoAsignacion estado,
                                         String docenteResponsable) {
}
