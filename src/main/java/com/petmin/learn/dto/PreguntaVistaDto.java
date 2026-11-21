package com.petmin.learn.dto;

import com.petmin.learn.entity.EstadoPregunta;
import com.petmin.learn.entity.NivelDificultad;
import com.petmin.learn.entity.OrigenPregunta;

public class PreguntaVistaDto {

    private final Long id;
    private final Long temaId;
    private final String tema;
    private final String asignatura;
    private final String enunciado;
    private final NivelDificultad dificultad;
    private final OrigenPregunta origen;
    private final EstadoPregunta estado;

    public PreguntaVistaDto(Long id, Long temaId, String tema, String asignatura, String enunciado,
                            NivelDificultad dificultad,
                            OrigenPregunta origen, EstadoPregunta estado) {
        this.id = id;
        this.temaId = temaId;
        this.tema = tema;
        this.asignatura = asignatura;
        this.enunciado = enunciado;
        this.dificultad = dificultad;
        this.origen = origen;
        this.estado = estado;
    }

    public Long getId() { return id; }
    public Long getTemaId() { return temaId; }
    public String getTema() { return tema; }
    public String getAsignatura() { return asignatura; }
    public String getEnunciado() { return enunciado; }
    public NivelDificultad getDificultad() { return dificultad; }
    public OrigenPregunta getOrigen() { return origen; }
    public EstadoPregunta getEstado() { return estado; }
}
