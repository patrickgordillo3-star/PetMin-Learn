package com.petmin.learn.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyIterable;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.petmin.learn.dto.AsignacionRefuerzoFormDto;
import com.petmin.learn.entity.AsignacionRefuerzo;
import com.petmin.learn.entity.Asignatura;
import com.petmin.learn.entity.Aula;
import com.petmin.learn.entity.Docente;
import com.petmin.learn.entity.EstadoAsignacion;
import com.petmin.learn.entity.EstadoPregunta;
import com.petmin.learn.entity.Estudiante;
import com.petmin.learn.entity.ModoSeleccionPreguntas;
import com.petmin.learn.entity.NivelDificultad;
import com.petmin.learn.entity.OpcionPregunta;
import com.petmin.learn.entity.OrigenPregunta;
import com.petmin.learn.entity.Pregunta;
import com.petmin.learn.entity.PreguntaAsignada;
import com.petmin.learn.entity.Tema;
import com.petmin.learn.exception.ReglaNegocioException;
import com.petmin.learn.repository.AsignacionRefuerzoRepository;
import com.petmin.learn.repository.AulaRepository;
import com.petmin.learn.repository.EstudianteRepository;
import com.petmin.learn.repository.PreguntaAsignadaRepository;
import com.petmin.learn.repository.PreguntaRepository;
import com.petmin.learn.repository.TemaRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class AsignacionRefuerzoServiceImplTest {

    @Mock private AsignacionRefuerzoRepository asignacionRepository;
    @Mock private PreguntaAsignadaRepository preguntaAsignadaRepository;
    @Mock private PreguntaRepository preguntaRepository;
    @Mock private EstudianteRepository estudianteRepository;
    @Mock private AulaRepository aulaRepository;
    @Mock private TemaRepository temaRepository;
    @InjectMocks private AsignacionRefuerzoServiceImpl service;

    private Docente docente;
    private Aula aula;
    private Estudiante estudiante;
    private Tema tema;
    private Pregunta pregunta;

    @BeforeEach
    void prepararRelaciones() {
        docente = new Docente("Docente", "Prueba", "docente@ejemplo.test");
        ReflectionTestUtils.setField(docente, "id", 1L);
        aula = new Aula("Aula prueba", "A", docente);
        ReflectionTestUtils.setField(aula, "id", 2L);
        estudiante = new Estudiante("EST-1", "Estudiante", "Prueba", aula, true);
        ReflectionTestUtils.setField(estudiante, "id", 3L);
        tema = new Tema("Saludos", new Asignatura("Inglés Básico"));
        ReflectionTestUtils.setField(tema, "id", 4L);
        pregunta = new Pregunta(tema, "¿Cómo se dice «hola» en inglés?", "Hello", "Goodbye", "Please", "Thanks",
                OpcionPregunta.A, "Hello significa hola.", NivelDificultad.FACIL, OrigenPregunta.MANUAL, EstadoPregunta.APROBADA);
        ReflectionTestUtils.setField(pregunta, "id", 5L);
    }

    @Test
    void asignacionAutomaticaConservaPreguntaOrdenYEstadoPendiente() {
        AsignacionRefuerzoFormDto formulario = formulario();
        when(preguntaRepository.findByEstadoAndTemaIdAndDificultadOrderByIdAsc(
                EstadoPregunta.APROBADA, 4L, NivelDificultad.FACIL)).thenReturn(List.of(pregunta));
        when(aulaRepository.findById(2L)).thenReturn(Optional.of(aula));
        when(estudianteRepository.findById(3L)).thenReturn(Optional.of(estudiante));
        when(temaRepository.findById(4L)).thenReturn(Optional.of(tema));
        when(asignacionRepository.save(any(AsignacionRefuerzo.class))).thenAnswer(invocacion -> {
            AsignacionRefuerzo asignacion = invocacion.getArgument(0);
            ReflectionTestUtils.setField(asignacion, "id", 10L);
            savedAssignment = asignacion;
            return asignacion;
        });
        when(asignacionRepository.findById(10L)).thenAnswer(invocacion -> Optional.of(savedAssignment));
        when(preguntaAsignadaRepository.saveAll(anyIterable())).thenAnswer(invocacion -> invocacion.getArgument(0));
        when(preguntaAsignadaRepository.findByAsignacionIdOrderByOrdenPresentacionAsc(10L))
                .thenAnswer(invocacion -> List.of(new PreguntaAsignada(savedAssignment, pregunta, 1)));

        var detalle = service.crearAsignacion(formulario);

        assertEquals(EstadoAsignacion.PENDIENTE, detalle.asignacion().estado());
        assertEquals(1, detalle.preguntas().size());
        assertEquals("¿Cómo se dice «hola» en inglés?", detalle.preguntas().getFirst().enunciado());
        assertEquals(1, detalle.preguntas().getFirst().orden());
        ArgumentCaptor<Iterable<PreguntaAsignada>> relaciones = ArgumentCaptor.forClass(Iterable.class);
        verify(preguntaAsignadaRepository).saveAll(relaciones.capture());
        assertEquals(1, ((List<?>) relaciones.getValue()).size());
    }

    @Test
    void rechazaPreguntasNoAprobadasSinGuardar() {
        AsignacionRefuerzoFormDto formulario = formulario();
        when(preguntaRepository.findByEstadoAndTemaIdAndDificultadOrderByIdAsc(
                EstadoPregunta.APROBADA, 4L, NivelDificultad.FACIL)).thenReturn(List.of());

        assertThrows(ReglaNegocioException.class, () -> service.crearAsignacion(formulario));
        verify(asignacionRepository, never()).save(any());
        verify(preguntaAsignadaRepository, never()).saveAll(anyIterable());
    }

    @Test
    void rechazaSeleccionManualConPreguntasDuplicadas() {
        AsignacionRefuerzoFormDto formulario = formulario();
        formulario.setModoSeleccion(ModoSeleccionPreguntas.MANUAL);
        formulario.setPreguntasSeleccionadas(List.of(5L, 5L));
        formulario.setCantidadPreguntas(2);
        Pregunta segunda = new Pregunta(tema, "¿Qué saludo se usa por la mañana?", "Good night", "Good morning", "Bye", "Sorry",
                OpcionPregunta.B, "Good morning se usa por la mañana.", NivelDificultad.FACIL, OrigenPregunta.MANUAL, EstadoPregunta.APROBADA);
        when(preguntaRepository.findByEstadoAndTemaIdAndDificultadOrderByIdAsc(
                EstadoPregunta.APROBADA, 4L, NivelDificultad.FACIL)).thenReturn(List.of(pregunta, segunda));

        assertThrows(ReglaNegocioException.class, () -> service.crearAsignacion(formulario));
        verify(asignacionRepository, never()).save(any());
    }

    @Test
    void rechazaPreguntaSeleccionadaQueNoEstaAprobadaNiDisponible() {
        AsignacionRefuerzoFormDto formulario = formulario();
        formulario.setModoSeleccion(ModoSeleccionPreguntas.MANUAL);
        formulario.setPreguntasSeleccionadas(List.of(99L));
        when(preguntaRepository.findByEstadoAndTemaIdAndDificultadOrderByIdAsc(
                EstadoPregunta.APROBADA, 4L, NivelDificultad.FACIL)).thenReturn(List.of(pregunta));

        assertThrows(ReglaNegocioException.class, () -> service.crearAsignacion(formulario));
        verify(asignacionRepository, never()).save(any());
        verify(preguntaAsignadaRepository, never()).saveAll(anyIterable());
    }

    private AsignacionRefuerzoFormDto formulario() {
        AsignacionRefuerzoFormDto formulario = new AsignacionRefuerzoFormDto();
        formulario.setAulaId(2L);
        formulario.setEstudianteId(3L);
        formulario.setTemaId(4L);
        formulario.setDificultad(NivelDificultad.FACIL);
        formulario.setCantidadPreguntas(1);
        formulario.setModoSeleccion(ModoSeleccionPreguntas.AUTOMATICA);
        return formulario;
    }

    private AsignacionRefuerzo savedAssignment;
}
