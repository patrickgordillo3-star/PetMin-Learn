package com.petmin.learn.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.petmin.learn.dto.PreguntaFormDto;
import com.petmin.learn.entity.Asignatura;
import com.petmin.learn.entity.EstadoPregunta;
import com.petmin.learn.entity.NivelDificultad;
import com.petmin.learn.entity.OpcionPregunta;
import com.petmin.learn.entity.Pregunta;
import com.petmin.learn.entity.Tema;
import com.petmin.learn.exception.PreguntaInvalidaException;
import com.petmin.learn.mapper.PreguntaMapper;
import com.petmin.learn.repository.PreguntaRepository;
import com.petmin.learn.repository.PreguntaAsignadaRepository;
import com.petmin.learn.service.TemaService;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PreguntaServiceImplTest {

    @Mock private PreguntaRepository preguntaRepository;
    @Mock private PreguntaAsignadaRepository preguntaAsignadaRepository;
    @Mock private TemaService temaService;
    private PreguntaServiceImpl preguntaService;

    private Tema tema;

    @BeforeEach
    void prepararTema() {
        tema = new Tema("Saludos", new Asignatura("Inglés Básico"));
        preguntaService = new PreguntaServiceImpl(preguntaRepository, preguntaAsignadaRepository, temaService, new PreguntaMapper());
    }

    @Test
    void crearPreguntaGuardaPreguntaManualAprobada() {
        PreguntaFormDto formulario = formularioValido();
        when(temaService.obtenerTemaPorId(1L)).thenReturn(tema);
        when(preguntaRepository.save(any(Pregunta.class))).thenAnswer(invocacion -> invocacion.getArgument(0));

        var creada = preguntaService.crearPregunta(formulario);

        assertEquals("How do you say hola in English?", creada.getEnunciado());
        assertEquals(EstadoPregunta.APROBADA, creada.getEstado());
        assertEquals(NivelDificultad.FACIL, creada.getDificultad());
    }

    @Test
    void validarAlternativasRechazaOpcionVacia() {
        PreguntaFormDto formulario = formularioValido();
        formulario.setAlternativaD("  ");

        assertThrows(PreguntaInvalidaException.class, () -> preguntaService.validarAlternativas(formulario));
        verify(preguntaRepository, never()).save(any());
    }

    @Test
    void validarAlternativasRechazaOpcionesDuplicadas() {
        PreguntaFormDto formulario = formularioValido();
        formulario.setAlternativaD("hello");

        assertThrows(PreguntaInvalidaException.class, () -> preguntaService.validarAlternativas(formulario));
    }

    @Test
    void validarAlternativasRechazaRespuestaCorrectaAusente() {
        PreguntaFormDto formulario = formularioValido();
        formulario.setRespuestaCorrecta(null);

        assertThrows(PreguntaInvalidaException.class, () -> preguntaService.validarAlternativas(formulario));
    }

    @Test
    void listarPorTemaDelegaAlRepositorio() {
        when(preguntaRepository.findByTemaIdOrderByIdDesc(4L)).thenReturn(List.of());

        assertEquals(List.of(), preguntaService.listarPreguntas(4L, null));
        verify(preguntaRepository).findByTemaIdOrderByIdDesc(4L);
    }

    @Test
    void actualizarPreguntaConservaOrigenYEstadoYActualizaContenido() {
        Pregunta pregunta = new Pregunta(tema, "Old", "One", "Two", "Three", "Four", OpcionPregunta.A,
                "Old explanation", NivelDificultad.FACIL, com.petmin.learn.entity.OrigenPregunta.IA,
                EstadoPregunta.PENDIENTE);
        PreguntaFormDto formulario = formularioValido();
        when(preguntaRepository.findById(7L)).thenReturn(Optional.of(pregunta));
        when(temaService.obtenerTemaPorId(1L)).thenReturn(tema);
        when(preguntaRepository.save(pregunta)).thenReturn(pregunta);

        var actualizada = preguntaService.actualizarPregunta(7L, formulario);

        assertEquals("How do you say hola in English?", actualizada.getEnunciado());
        assertEquals(com.petmin.learn.entity.OrigenPregunta.IA, actualizada.getOrigen());
        assertEquals(EstadoPregunta.PENDIENTE, actualizada.getEstado());
    }

    @Test
    void editarPreguntaAsignadaConservaLaOriginalYGuardaUnaVersionNueva() {
        Pregunta original = new Pregunta(tema, "Pregunta histórica", "A", "B", "C", "D", OpcionPregunta.B,
                "Explicación histórica", NivelDificultad.FACIL,
                com.petmin.learn.entity.OrigenPregunta.IA, EstadoPregunta.APROBADA);
        when(preguntaRepository.findById(9L)).thenReturn(Optional.of(original));
        when(preguntaAsignadaRepository.existsByPreguntaId(9L)).thenReturn(true);
        when(temaService.obtenerTemaPorId(1L)).thenReturn(tema);
        when(preguntaRepository.save(any(Pregunta.class))).thenAnswer(invocacion -> invocacion.getArgument(0));

        preguntaService.actualizarPregunta(9L, formularioValido());

        ArgumentCaptor<Pregunta> guardadas = ArgumentCaptor.forClass(Pregunta.class);
        verify(preguntaRepository, org.mockito.Mockito.times(2)).save(guardadas.capture());
        Pregunta historica = guardadas.getAllValues().get(0);
        Pregunta nueva = guardadas.getAllValues().get(1);
        assertEquals("Pregunta histórica", historica.getEnunciado());
        assertEquals(OpcionPregunta.B, historica.getRespuestaCorrecta());
        assertEquals(EstadoPregunta.RECHAZADA, historica.getEstado());
        assertEquals("How do you say hola in English?", nueva.getEnunciado());
        assertEquals(EstadoPregunta.APROBADA, nueva.getEstado());
        assertEquals(com.petmin.learn.entity.OrigenPregunta.IA, nueva.getOrigen());
    }

    @Test
    void eliminarPreguntaBuscaYEliminaEntidad() {
        Pregunta pregunta = new Pregunta(tema, "Q", "A", "B", "C", "D", OpcionPregunta.A,
                "Why", NivelDificultad.FACIL, com.petmin.learn.entity.OrigenPregunta.MANUAL, EstadoPregunta.APROBADA);
        when(preguntaRepository.findById(3L)).thenReturn(Optional.of(pregunta));

        preguntaService.eliminarPregunta(3L);

        verify(preguntaRepository).delete(pregunta);
    }

    private PreguntaFormDto formularioValido() {
        PreguntaFormDto formulario = new PreguntaFormDto();
        formulario.setTemaId(1L);
        formulario.setEnunciado("How do you say hola in English?");
        formulario.setAlternativaA("Hello");
        formulario.setAlternativaB("Goodbye");
        formulario.setAlternativaC("Please");
        formulario.setAlternativaD("Thanks");
        formulario.setRespuestaCorrecta(OpcionPregunta.A);
        formulario.setExplicacion("Hello significa hola.");
        formulario.setDificultad(NivelDificultad.FACIL);
        return formulario;
    }
}
