package com.petmin.learn;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.petmin.learn.entity.MarcaInicializacion;
import com.petmin.learn.entity.Pregunta;
import com.petmin.learn.entity.OpcionPregunta;
import com.petmin.learn.entity.Tema;
import com.petmin.learn.entity.EstadoPregunta;
import com.petmin.learn.repository.MarcaInicializacionRepository;
import com.petmin.learn.repository.PreguntaRepository;
import com.petmin.learn.repository.TemaRepository;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class CargaInicialTest {

    @Autowired private PreguntaRepository preguntaRepository;
    @Autowired private TemaRepository temaRepository;
    @Autowired private MarcaInicializacionRepository marcaInicializacionRepository;
    @Autowired private ApplicationRunner applicationRunner;
    @PersistenceContext private EntityManager entityManager;

    @Test
    void cargaCuarentaYCincoPreguntasYNoLasDuplicaAlEjecutarseOtraVez() throws Exception {
        assertEquals(45, preguntaRepository.count());
        assertEquals(9, temaRepository.count());

        ApplicationArguments argumentos = new DefaultApplicationArguments();
        applicationRunner.run(argumentos);
        entityManager.clear();

        assertEquals(45, preguntaRepository.count());
        assertEquals(9, temaRepository.count());
        List<Tema> temas = temaRepository.findAll();
        assertEquals(9, temas.size());

        Pregunta antigua = preguntaRepository.findById(1L).orElseThrow();
        antigua.actualizar(antigua.getTema(), "How do you say hola in English?", antigua.getAlternativaA(),
                antigua.getAlternativaB(), antigua.getAlternativaC(), antigua.getAlternativaD(),
                antigua.getRespuestaCorrecta(), antigua.getExplicacion(), antigua.getDificultad());
        preguntaRepository.save(antigua);
        marcaInicializacionRepository.deleteById("ingles-basico-enunciados-es-v1");
        applicationRunner.run(argumentos);
        entityManager.clear();

        assertTrue(preguntaRepository.findAll().stream().anyMatch(pregunta ->
                pregunta.getEnunciado().equals("¿Cómo se dice «hola» en inglés?")));
        assertEquals(45, preguntaRepository.count());
        assertTrue(preguntaRepository.findAll().stream().allMatch(pregunta ->
                pregunta.getEnunciado().startsWith("¿")
                        || pregunta.getEnunciado().startsWith("Elige")
                        || pregunta.getEnunciado().startsWith("Completa")
                        || pregunta.getEnunciado().startsWith("Lee")
                        || pregunta.getEnunciado().startsWith("En un diálogo")),
                () -> "Consignas que no empiezan con una instrucción en español: " + preguntaRepository.findAll().stream()
                        .map(Pregunta::getEnunciado).filter(enunciado -> !(enunciado.startsWith("¿")
                                || enunciado.startsWith("Elige") || enunciado.startsWith("Completa")
                                || enunciado.startsWith("Lee") || enunciado.startsWith("En un diálogo"))).toList());
        assertEquals(45, preguntaRepository.findAll().stream()
                .filter(pregunta -> pregunta.getEstado() == EstadoPregunta.APROBADA).count());
        assertTrue(preguntaRepository.findAll().stream().allMatch(pregunta -> {
            List<String> opciones = List.of(pregunta.getAlternativaA(), pregunta.getAlternativaB(),
                    pregunta.getAlternativaC(), pregunta.getAlternativaD());
            return opciones.stream().allMatch(opcion -> opcion != null && !opcion.isBlank())
                    && opciones.stream().distinct().count() == 4
                    && pregunta.getExplicacion() != null && !pregunta.getExplicacion().isBlank();
        }));
        var porLetraCorrecta = preguntaRepository.findAll().stream().collect(
                java.util.stream.Collectors.groupingBy(Pregunta::getRespuestaCorrecta,
                        java.util.stream.Collectors.counting()));
        for (OpcionPregunta opcion : OpcionPregunta.values()) {
            assertEquals(opcion == OpcionPregunta.A ? 12L : 11L, porLetraCorrecta.getOrDefault(opcion, 0L),
                    "El banco debe repartir las respuestas correctas entre las cuatro posiciones.");
        }
    }
}
