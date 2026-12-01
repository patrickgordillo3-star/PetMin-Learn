package com.petmin.learn.mapper;

import com.petmin.learn.dto.PreguntaFormDto;
import com.petmin.learn.dto.PreguntaVistaDto;
import com.petmin.learn.entity.Pregunta;
import org.springframework.stereotype.Component;

@Component
public class PreguntaMapper {

    public PreguntaVistaDto toVistaDto(Pregunta pregunta) {
        return new PreguntaVistaDto(
                pregunta.getId(),
                pregunta.getTema().getId(),
                pregunta.getTema().getNombre(),
                pregunta.getTema().getAsignatura().getNombre(),
                pregunta.getEnunciado(),
                pregunta.getDificultad(),
                pregunta.getOrigen(),
                pregunta.getEstado());
    }

    public PreguntaFormDto toFormDto(Pregunta pregunta) {
        PreguntaFormDto formulario = new PreguntaFormDto();
        formulario.setTemaId(pregunta.getTema().getId());
        formulario.setSubtemaId(pregunta.getSubtema() == null ? null : pregunta.getSubtema().getId());
        formulario.setEnunciado(pregunta.getEnunciado());
        formulario.setAlternativaA(pregunta.getAlternativaA());
        formulario.setAlternativaB(pregunta.getAlternativaB());
        formulario.setAlternativaC(pregunta.getAlternativaC());
        formulario.setAlternativaD(pregunta.getAlternativaD());
        formulario.setRespuestaCorrecta(pregunta.getRespuestaCorrecta());
        formulario.setExplicacion(pregunta.getExplicacion());
        formulario.setDificultad(pregunta.getDificultad());
        return formulario;
    }
}
