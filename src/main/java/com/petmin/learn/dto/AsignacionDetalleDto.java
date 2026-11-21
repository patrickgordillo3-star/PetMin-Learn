package com.petmin.learn.dto;

import java.util.List;

public record AsignacionDetalleDto(AsignacionRefuerzoVistaDto asignacion,
                                   List<PreguntaAsignadaVistaDto> preguntas) {
}
