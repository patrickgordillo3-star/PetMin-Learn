package com.petmin.learn.dto;

import java.util.List;

public record PreguntaAsignadaVistaDto(int orden, String tema, String enunciado,
                                       List<String> alternativas) {
}
