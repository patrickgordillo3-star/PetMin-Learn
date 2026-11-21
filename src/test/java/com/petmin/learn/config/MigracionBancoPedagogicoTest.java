package com.petmin.learn.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.petmin.learn.entity.AsignacionRefuerzo;
import com.petmin.learn.entity.Aula;
import com.petmin.learn.entity.Docente;
import com.petmin.learn.entity.EstadoAsignacion;
import com.petmin.learn.entity.EstadoPregunta;
import com.petmin.learn.entity.Estudiante;
import com.petmin.learn.entity.NivelDificultad;
import com.petmin.learn.entity.OpcionPregunta;
import com.petmin.learn.entity.OrigenPregunta;
import com.petmin.learn.entity.Pregunta;
import com.petmin.learn.entity.PreguntaAsignada;
import com.petmin.learn.entity.Tema;
import com.petmin.learn.repository.AsignacionRefuerzoRepository;
import com.petmin.learn.repository.AulaRepository;
import com.petmin.learn.repository.DocenteRepository;
import com.petmin.learn.repository.EstudianteRepository;
import com.petmin.learn.repository.MarcaInicializacionRepository;
import com.petmin.learn.repository.PreguntaAsignadaRepository;
import com.petmin.learn.repository.PreguntaRepository;
import com.petmin.learn.repository.TemaRepository;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class MigracionBancoPedagogicoTest {

    private static final String MARCA_MIGRACION = "ingles-basico-revision-pedagogica-v1";
    private static final String MARCA_OPCIONES = "ingles-basico-revision-pedagogica-v5";
    private static final String MARCA_REDACCION = "ingles-basico-redaccion-natural-v6";
    private static final String MARCA_VOCABULARIO = "ingles-basico-vocabulario-directo-v7";

    @Autowired private CargaInicial.ServicioCargaInicial cargaInicial;
    @Autowired private PreguntaRepository preguntas;
    @Autowired private TemaRepository temas;
    @Autowired private DocenteRepository docentes;
    @Autowired private AulaRepository aulas;
    @Autowired private EstudianteRepository estudiantes;
    @Autowired private AsignacionRefuerzoRepository asignaciones;
    @Autowired private PreguntaAsignadaRepository asignadas;
    @Autowired private MarcaInicializacionRepository marcas;

    @Test
    void preguntaReferenciadaSeConservaYSeRetiraAlCrearVersionActualizada() {
        Pregunta preguntaOriginal = preguntas.findByEnunciado("¿Cómo se dice «gato» en inglés?").orElseThrow();
        preguntaOriginal.actualizar(preguntaOriginal.getTema(), "Which animal says ‘meow’?", "Dog", "Cat", "Cow", "Duck",
                OpcionPregunta.B, "En inglés, el gato hace el sonido «meow».", NivelDificultad.FACIL);
        preguntas.save(preguntaOriginal);
        Long idOriginal = preguntaOriginal.getId();
        Tema tema = preguntaOriginal.getTema();

        Docente docente = docentes.save(new Docente("Docente", "Prueba", "docente-version@ejemplo.test"));
        Aula aula = aulas.save(new Aula("Aula prueba", "A", docente));
        Estudiante estudiante = estudiantes.save(new Estudiante("EST-VERSION", "Estudiante", "Prueba", aula, true));
        AsignacionRefuerzo asignacion = asignaciones.save(new AsignacionRefuerzo(estudiante, tema,
                NivelDificultad.FACIL, 1, Instant.now(), docente));
        asignadas.save(new PreguntaAsignada(asignacion, preguntaOriginal, 1));
        marcas.deleteById("ingles-basico-enunciados-es-v1");
        marcas.deleteById(MARCA_MIGRACION);

        cargaInicial.inicializarSiCorresponde();

        Pregunta versionHistorica = preguntas.findById(idOriginal).orElseThrow();
        assertEquals("Which animal says ‘meow’?", versionHistorica.getEnunciado());
        assertEquals("Dog", versionHistorica.getAlternativaA());
        assertEquals(OpcionPregunta.B, versionHistorica.getRespuestaCorrecta());
        assertEquals(EstadoPregunta.RECHAZADA, versionHistorica.getEstado());
        assertSame(versionHistorica, asignadas.findByAsignacionIdOrderByOrdenPresentacionAsc(asignacion.getId())
                .getFirst().getPregunta());

        Pregunta vigente = preguntas.findByEnunciado("¿Cómo se dice «gato» en inglés?").orElseThrow();
        assertNotEquals(idOriginal, vigente.getId());
        assertEquals(EstadoPregunta.APROBADA, vigente.getEstado());
        assertEquals("cat", switch (vigente.getRespuestaCorrecta()) {
            case A -> vigente.getAlternativaA();
            case B -> vigente.getAlternativaB();
            case C -> vigente.getAlternativaC();
            case D -> vigente.getAlternativaD();
        });
        assertEquals(EstadoAsignacion.PENDIENTE, asignaciones.findById(asignacion.getId()).orElseThrow().getEstado());
        assertEquals(40, preguntas.findAll().stream()
                .filter(pregunta -> pregunta.getEstado() == EstadoPregunta.APROBADA).count());
    }

    @Test
    void preguntaNoAsignadaSeActualizaEnLaMismaFila() {
        Pregunta pregunta = preguntas.findByEnunciado("¿Cómo se dice «El pájaro puede volar» en inglés?").orElseThrow();
        Long idOriginal = pregunta.getId();
        pregunta.actualizar(pregunta.getTema(), "¿Cuál es la palabra en inglés para «perro»?", "Horse", "Dog", "Mouse", "Frog",
                OpcionPregunta.B, "Dog significa perro.", NivelDificultad.FACIL);
        preguntas.save(pregunta);
        marcas.deleteById(MARCA_MIGRACION);

        cargaInicial.inicializarSiCorresponde();

        Pregunta actualizada = preguntas.findAllByEnunciado("¿Cómo se dice «El pájaro puede volar» en inglés?").stream()
                .filter(preguntaActual -> preguntaActual.getId().equals(idOriginal)).findFirst()
                .orElseThrow(() -> new AssertionError("No se migró el enunciado de la pregunta. Banco: "
                        + preguntas.findAll().stream().map(Pregunta::getEnunciado).toList()));
        assertEquals(idOriginal, actualizada.getId());
        assertEquals("The bird can fly.", actualizada.getAlternativaB());
        assertEquals(EstadoPregunta.APROBADA, actualizada.getEstado());
        assertNotNull(actualizada.getExplicacion());
        assertTrue(asignadas.count() == 0);
    }

    @Test
    void migracionDeOpcionesConservaElIdYActualizaLaClaveCorrecta() {
        Pregunta pregunta = preguntas.findByEnunciado("¿Qué significa blue en español?").orElseThrow();
        Long idOriginal = pregunta.getId();
        pregunta.actualizar(pregunta.getTema(), pregunta.getEnunciado(), "Blue", "Red", "Yellow", "Green",
                OpcionPregunta.B, "Versión anterior.", NivelDificultad.FACIL);
        preguntas.save(pregunta);
        marcas.deleteById(MARCA_OPCIONES);

        cargaInicial.inicializarSiCorresponde();

        Pregunta actualizada = preguntas.findById(idOriginal).orElseThrow();
        assertEquals(idOriginal, actualizada.getId());
        assertEquals(OpcionPregunta.A, actualizada.getRespuestaCorrecta());
        assertEquals("Azul", actualizada.getAlternativaA());
        assertEquals(EstadoPregunta.APROBADA, actualizada.getEstado());
    }

    @Test
    void migracionActualizaEnunciadosYDificultadSinCambiarFilasNoAsignadas() {
        Pregunta lectura = preguntas.findByEnunciado("Completa: «I ___ a book every night.»")
                .orElseThrow();
        Long idLectura = lectura.getId();
        lectura.actualizar(lectura.getTema(), "Elige el verbo que completa la frase: «I ___ a book.»",
                lectura.getAlternativaA(), lectura.getAlternativaB(), lectura.getAlternativaC(),
                lectura.getAlternativaD(), lectura.getRespuestaCorrecta(), lectura.getExplicacion(),
                lectura.getDificultad());
        preguntas.save(lectura);
        Pregunta presente = preguntas.findByEnunciado("Completa: «She ___ to school every day.»").orElseThrow();
        Long idPresente = presente.getId();
        presente.actualizar(presente.getTema(), presente.getEnunciado(), presente.getAlternativaA(),
                presente.getAlternativaB(), presente.getAlternativaC(), presente.getAlternativaD(),
                presente.getRespuestaCorrecta(), presente.getExplicacion(), NivelDificultad.AVANZADO);
        preguntas.save(presente);
        marcas.deleteById(MARCA_OPCIONES);

        cargaInicial.inicializarSiCorresponde();

        Pregunta lecturaActualizada = preguntas.findById(idLectura).orElseThrow();
        assertEquals("Completa: «I ___ a book every night.»", lecturaActualizada.getEnunciado());
        assertEquals("read", lecturaActualizada.getAlternativaC());
        Pregunta presenteActualizado = preguntas.findById(idPresente).orElseThrow();
        assertEquals(NivelDificultad.INTERMEDIO, presenteActualizado.getDificultad());
    }

    @Test
    void migracionDeEnunciadoAnteriorConservaLaVersionQueYaEstaAsignada() {
        Pregunta lectura = preguntas.findByEnunciado("Completa: «I ___ a book every night.»")
                .orElseThrow();
        String enunciadoAnterior = "Elige el verbo que completa la frase: «I ___ a book.»";
        lectura.actualizar(lectura.getTema(), enunciadoAnterior, lectura.getAlternativaA(),
                lectura.getAlternativaB(), lectura.getAlternativaC(), lectura.getAlternativaD(),
                lectura.getRespuestaCorrecta(), lectura.getExplicacion(), lectura.getDificultad());
        preguntas.save(lectura);
        Long idHistorico = lectura.getId();
        Docente docente = docentes.save(new Docente("Docente", "Migración", "docente-v5@ejemplo.test"));
        Aula aula = aulas.save(new Aula("Aula migración", "A", docente));
        Estudiante estudiante = estudiantes.save(new Estudiante("EST-V5", "Estudiante", "Migración", aula, true));
        AsignacionRefuerzo asignacion = asignaciones.save(new AsignacionRefuerzo(estudiante, lectura.getTema(),
                NivelDificultad.INTERMEDIO, 1, Instant.now(), docente));
        asignadas.save(new PreguntaAsignada(asignacion, lectura, 1));
        marcas.deleteById(MARCA_OPCIONES);

        cargaInicial.inicializarSiCorresponde();

        Pregunta historica = preguntas.findById(idHistorico).orElseThrow();
        assertEquals(enunciadoAnterior, historica.getEnunciado());
        assertEquals(EstadoPregunta.RECHAZADA, historica.getEstado());
        assertSame(historica, asignadas.findByAsignacionIdOrderByOrdenPresentacionAsc(asignacion.getId())
                .getFirst().getPregunta());
        Pregunta vigente = preguntas.findByEnunciado("Completa: «I ___ a book every night.»")
                .orElseThrow();
        assertNotEquals(idHistorico, vigente.getId());
        assertEquals("read", vigente.getAlternativaC());
        assertEquals(EstadoPregunta.APROBADA, vigente.getEstado());
    }

    @Test
    void migracionDeRedaccionConservaElContenidoHistoricoAsignado() {
        Pregunta pregunta = preguntas.findByEnunciado("¿Cómo se dice «Soy estudiante» en inglés?").orElseThrow();
        String enunciadoAnterior = "¿Cómo dices «Yo soy estudiante» en inglés?";
        pregunta.actualizar(pregunta.getTema(), enunciadoAnterior, pregunta.getAlternativaA(),
                pregunta.getAlternativaB(), pregunta.getAlternativaC(), pregunta.getAlternativaD(),
                pregunta.getRespuestaCorrecta(), pregunta.getExplicacion(), pregunta.getDificultad());
        preguntas.save(pregunta);
        Long idHistorico = pregunta.getId();
        Docente docente = docentes.save(new Docente("Docente", "Redacción", "docente-v6@ejemplo.test"));
        Aula aula = aulas.save(new Aula("Aula redacción", "A", docente));
        Estudiante estudiante = estudiantes.save(new Estudiante("EST-V6", "Estudiante", "Redacción", aula, true));
        AsignacionRefuerzo asignacion = asignaciones.save(new AsignacionRefuerzo(estudiante, pregunta.getTema(),
                NivelDificultad.INTERMEDIO, 1, Instant.now(), docente));
        asignadas.save(new PreguntaAsignada(asignacion, pregunta, 1));
        marcas.deleteById(MARCA_REDACCION);

        cargaInicial.inicializarSiCorresponde();

        Pregunta historica = preguntas.findById(idHistorico).orElseThrow();
        assertEquals(enunciadoAnterior, historica.getEnunciado());
        assertEquals(EstadoPregunta.RECHAZADA, historica.getEstado());
        assertSame(historica, asignadas.findByAsignacionIdOrderByOrdenPresentacionAsc(asignacion.getId())
                .getFirst().getPregunta());
        Pregunta vigente = preguntas.findByEnunciado("¿Cómo se dice «Soy estudiante» en inglés?").orElseThrow();
        assertNotEquals(idHistorico, vigente.getId());
        assertEquals(EstadoPregunta.APROBADA, vigente.getEstado());
    }

    @Test
    void migracionDeVocabularioConservaLaPreguntaAnteriorSiYaFueAsignada() {
        Pregunta pregunta = preguntas.findByEnunciado("¿Cómo se dice «perro» en inglés?").orElseThrow();
        String enunciadoAnterior = "¿Qué palabra en inglés significa «perro»?";
        pregunta.actualizar(pregunta.getTema(), enunciadoAnterior, pregunta.getAlternativaA(),
                pregunta.getAlternativaB(), pregunta.getAlternativaC(), pregunta.getAlternativaD(),
                pregunta.getRespuestaCorrecta(), pregunta.getExplicacion(), pregunta.getDificultad());
        preguntas.save(pregunta);
        Long idHistorico = pregunta.getId();
        Docente docente = docentes.save(new Docente("Docente", "Vocabulario", "docente-v7@ejemplo.test"));
        Aula aula = aulas.save(new Aula("Aula vocabulario", "A", docente));
        Estudiante estudiante = estudiantes.save(new Estudiante("EST-V7", "Estudiante", "Vocabulario", aula, true));
        AsignacionRefuerzo asignacion = asignaciones.save(new AsignacionRefuerzo(estudiante, pregunta.getTema(),
                NivelDificultad.FACIL, 1, Instant.now(), docente));
        asignadas.save(new PreguntaAsignada(asignacion, pregunta, 1));
        marcas.deleteById(MARCA_VOCABULARIO);

        cargaInicial.inicializarSiCorresponde();

        Pregunta historica = preguntas.findById(idHistorico).orElseThrow();
        assertEquals(enunciadoAnterior, historica.getEnunciado());
        assertEquals(EstadoPregunta.RECHAZADA, historica.getEstado());
        assertSame(historica, asignadas.findByAsignacionIdOrderByOrdenPresentacionAsc(asignacion.getId())
                .getFirst().getPregunta());
        Pregunta vigente = preguntas.findByEnunciado("¿Cómo se dice «perro» en inglés?").orElseThrow();
        assertNotEquals(idHistorico, vigente.getId());
        assertEquals("dog", vigente.getAlternativaA());
    }
}
