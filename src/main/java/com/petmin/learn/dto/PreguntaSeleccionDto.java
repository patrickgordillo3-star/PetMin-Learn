package com.petmin.learn.dto;

import com.petmin.learn.entity.NivelDificultad;
import java.util.List;

public record PreguntaSeleccionDto(Long id, Long temaId, String enunciado,
                                   NivelDificultad dificultad, List<String> alternativas) {
}
