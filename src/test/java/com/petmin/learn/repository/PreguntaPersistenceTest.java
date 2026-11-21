package com.petmin.learn.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.petmin.learn.entity.Asignatura;
import com.petmin.learn.entity.EstadoPregunta;
import com.petmin.learn.entity.NivelDificultad;
import com.petmin.learn.entity.OpcionPregunta;
import com.petmin.learn.entity.OrigenPregunta;
import com.petmin.learn.entity.Pregunta;
import com.petmin.learn.entity.Tema;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
class PreguntaPersistenceTest {

    @Autowired private AsignaturaRepository asignaturaRepository;
    @Autowired private TemaRepository temaRepository;
    @Autowired private PreguntaRepository preguntaRepository;

    @Test
    void guardaYConsultaPreguntaConSuTemaYMetadatos() {
        Asignatura asignatura = asignaturaRepository.save(new Asignatura("Inglés Básico"));
        Tema tema = temaRepository.save(new Tema("Colores", asignatura));
        Pregunta pregunta = preguntaRepository.save(new Pregunta(tema, "What color is the sky?", "Blue", "Red",
                "Green", "Black", OpcionPregunta.A, "Blue significa azul.", NivelDificultad.FACIL,
                OrigenPregunta.MANUAL, EstadoPregunta.APROBADA));

        Pregunta recuperada = preguntaRepository.findByTemaIdAndDificultadOrderByIdDesc(tema.getId(), NivelDificultad.FACIL)
                .getFirst();

        assertEquals(pregunta.getId(), recuperada.getId());
        assertEquals("Colores", recuperada.getTema().getNombre());
        assertEquals(OpcionPregunta.A, recuperada.getRespuestaCorrecta());
        assertEquals(EstadoPregunta.APROBADA, recuperada.getEstado());
    }
}
