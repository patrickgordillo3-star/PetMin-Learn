package com.petmin.learn.config;

import com.petmin.learn.entity.Asignatura;
import com.petmin.learn.entity.EstadoPregunta;
import com.petmin.learn.entity.MarcaInicializacion;
import com.petmin.learn.entity.NivelDificultad;
import com.petmin.learn.entity.OpcionPregunta;
import com.petmin.learn.entity.OrigenPregunta;
import com.petmin.learn.entity.Pregunta;
import com.petmin.learn.entity.Tema;
import com.petmin.learn.repository.AsignaturaRepository;
import com.petmin.learn.repository.MarcaInicializacionRepository;
import com.petmin.learn.repository.PreguntaRepository;
import com.petmin.learn.repository.PreguntaAsignadaRepository;
import com.petmin.learn.repository.TemaRepository;
import java.time.Instant;
import java.util.List;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.annotation.Transactional;

@Configuration
public class CargaInicial {

    private static final String CLAVE_CARGA = "ingles-basico-v1";
    private static final String CLAVE_MIGRACION_ESPANOL = "ingles-basico-enunciados-es-v1";
    private static final String CLAVE_MIGRACION_PEDAGOGICA = "ingles-basico-revision-pedagogica-v1";
    private static final String CLAVE_MIGRACION_PEDAGOGICA_V5 = "ingles-basico-revision-pedagogica-v5";
    private static final String CLAVE_MIGRACION_REDACCION_V6 = "ingles-basico-redaccion-natural-v6";
    private static final String CLAVE_MIGRACION_VOCABULARIO_V7 = "ingles-basico-vocabulario-directo-v7";

    @Bean
    @org.springframework.context.annotation.Profile("!migrate-h2")
    @org.springframework.context.annotation.Primary
    @org.springframework.core.annotation.Order(0)
    ApplicationRunner cargarBancoInicial(ServicioCargaInicial servicio) {
        return args -> servicio.inicializarSiCorresponde();
    }

    record DefinicionPregunta(String enunciado, String a, String b, String c, String d,
                              OpcionPregunta correcta, String explicacion, NivelDificultad dificultad) {
    }

    @org.springframework.stereotype.Service
    static class ServicioCargaInicial {

        private final AsignaturaRepository asignaturas;
        private final TemaRepository temas;
        private final PreguntaRepository preguntas;
        private final PreguntaAsignadaRepository preguntasAsignadas;
        private final MarcaInicializacionRepository marcas;

        ServicioCargaInicial(AsignaturaRepository asignaturas, TemaRepository temas,
                             PreguntaRepository preguntas, PreguntaAsignadaRepository preguntasAsignadas,
                             MarcaInicializacionRepository marcas) {
            this.asignaturas = asignaturas;
            this.temas = temas;
            this.preguntas = preguntas;
            this.preguntasAsignadas = preguntasAsignadas;
            this.marcas = marcas;
        }

        @Transactional
        public void inicializarSiCorresponde() {
            if (marcas.existsById(CLAVE_CARGA)) {
                migrarTextoInicialAlEspanol();
                migrarBancoPedagogicoSiCorresponde();
                migrarRevisionOpcionesSiCorresponde();
                migrarRedaccionNaturalSiCorresponde();
                migrarVocabularioDirectoSiCorresponde();
                return;
            }
            Asignatura ingles = asignaturas.findByNombreIgnoreCase("Inglés Básico")
                    .orElseGet(() -> asignaturas.save(new Asignatura("Inglés Básico")));
            contenidoInicial().forEach((nombreTema, definiciones) -> {
                Tema tema = temas.save(new Tema(nombreTema, ingles));
                definiciones.forEach(definicion -> preguntas.save(new Pregunta(
                        tema, definicion.enunciado(), definicion.a(), definicion.b(), definicion.c(),
                        definicion.d(), definicion.correcta(), definicion.explicacion(),
                        definicion.dificultad(), OrigenPregunta.MANUAL, EstadoPregunta.APROBADA)));
            });
            marcas.save(new MarcaInicializacion(CLAVE_CARGA, Instant.now()));
            marcas.save(new MarcaInicializacion(CLAVE_MIGRACION_ESPANOL, Instant.now()));
            marcas.save(new MarcaInicializacion(CLAVE_MIGRACION_PEDAGOGICA, Instant.now()));
            marcas.save(new MarcaInicializacion(CLAVE_MIGRACION_PEDAGOGICA_V5, Instant.now()));
            marcas.save(new MarcaInicializacion(CLAVE_MIGRACION_REDACCION_V6, Instant.now()));
            marcas.save(new MarcaInicializacion(CLAVE_MIGRACION_VOCABULARIO_V7, Instant.now()));
        }

        private void migrarBancoPedagogicoSiCorresponde() {
            if (marcas.existsById(CLAVE_MIGRACION_PEDAGOGICA)) return;

            revisionesPedagogicas().forEach((enunciadoAnterior, revision) -> {
                java.util.Optional<Pregunta> preguntaActual = preguntas.findAllByEnunciado(enunciadoAnterior).stream()
                        .filter(pregunta -> pregunta.getId() <= 40
                                && pregunta.getTema().getNombre().equals(revision.tema()))
                        .findFirst();
                if (preguntaActual.isEmpty()) {
                    preguntaActual = migracionEnunciados().entrySet().stream()
                            .filter(entrada -> entrada.getValue().equals(enunciadoAnterior))
                            .map(java.util.Map.Entry::getKey)
                            .flatMap(enunciadoIngles -> preguntas.findAllByEnunciado(enunciadoIngles).stream())
                            .filter(pregunta -> pregunta.getId() <= 40
                                    && pregunta.getTema().getNombre().equals(revision.tema()))
                            .findFirst();
                }
                preguntaActual.ifPresent(pregunta -> {
                    // La carga original creó las preguntas con IDs 1–40. No se migran preguntas docentes añadidas después.
                    DefinicionPregunta nueva = revision.pregunta();
                    aplicarRevisionSegura(pregunta, nueva);
                });
            });
            marcas.save(new MarcaInicializacion(CLAVE_MIGRACION_PEDAGOGICA, Instant.now()));
        }

        private void migrarRevisionOpcionesSiCorresponde() {
            if (marcas.existsById(CLAVE_MIGRACION_PEDAGOGICA_V5)) return;
            java.util.Map<String, RevisionPedagogica> revisiones = revisionesPedagogicas();
            java.util.Map.of(
                    "Elige el verbo que completa la frase: «I ___ a book.»",
                    "Completa: «I ___ a book every night.»",
                    "Completa: «I read a ___.»",
                    "¿Qué palabra en inglés significa «libro»?")
                    .forEach((enunciadoAnterior, enunciadoNuevo) -> revisiones.values().stream()
                            .filter(revision -> revision.pregunta().enunciado().equals(enunciadoNuevo))
                            .findFirst()
                            .ifPresent(revision -> preguntas.findAllByEnunciado(enunciadoAnterior).stream()
                                    .filter(pregunta -> pregunta.getId() <= 40
                                            && pregunta.getEstado() == EstadoPregunta.APROBADA
                                            && pregunta.getTema().getNombre().equals(revision.tema()))
                                    .forEach(pregunta -> aplicarRevisionSegura(pregunta, revision.pregunta()))));
            revisiones.values().forEach(revision -> {
                DefinicionPregunta nueva = revision.pregunta();
                preguntas.findAllByEnunciado(nueva.enunciado()).stream()
                        .filter(pregunta -> pregunta.getId() <= 40
                                && pregunta.getEstado() == EstadoPregunta.APROBADA
                                && pregunta.getTema().getNombre().equals(revision.tema()))
                        .forEach(pregunta -> {
                            boolean yaActualizada = pregunta.getAlternativaA().equals(nueva.a())
                                    && pregunta.getAlternativaB().equals(nueva.b())
                                    && pregunta.getAlternativaC().equals(nueva.c())
                                    && pregunta.getAlternativaD().equals(nueva.d())
                                    && pregunta.getRespuestaCorrecta() == nueva.correcta()
                                    && pregunta.getExplicacion().equals(nueva.explicacion())
                                    && pregunta.getDificultad() == nueva.dificultad();
                            if (yaActualizada) return;
                            aplicarRevisionSegura(pregunta, nueva);
                        });
            });
            marcas.save(new MarcaInicializacion(CLAVE_MIGRACION_PEDAGOGICA_V5, Instant.now()));
        }

        private void aplicarRevisionSegura(Pregunta pregunta, DefinicionPregunta nueva) {
            if (preguntasAsignadas.existsByPreguntaId(pregunta.getId())) {
                // Conserva el contenido histórico asignado y publica la revisión como una fila nueva.
                pregunta.rechazar();
                preguntas.save(pregunta);
                preguntas.save(new Pregunta(pregunta.getTema(), nueva.enunciado(), nueva.a(), nueva.b(),
                        nueva.c(), nueva.d(), nueva.correcta(), nueva.explicacion(), nueva.dificultad(),
                        OrigenPregunta.MANUAL, EstadoPregunta.APROBADA));
            } else {
                pregunta.actualizar(pregunta.getTema(), nueva.enunciado(), nueva.a(), nueva.b(), nueva.c(),
                        nueva.d(), nueva.correcta(), nueva.explicacion(), nueva.dificultad());
                preguntas.save(pregunta);
            }
        }

        private void migrarRedaccionNaturalSiCorresponde() {
            if (marcas.existsById(CLAVE_MIGRACION_REDACCION_V6)) return;
            java.util.Map<String, RevisionPedagogica> revisiones = revisionesPedagogicas();
            java.util.Map.ofEntries(
                    java.util.Map.entry("¿Cómo dices «Yo soy estudiante» en inglés?", "¿Cómo se dice «Soy estudiante» en inglés?"),
                    java.util.Map.entry("Completa la oración para decir «Este es mi libro»: «This ___ my book.»", "Completa: «This ___ my book.» (Este es mi libro.)"),
                    java.util.Map.entry("¿Qué significa el verbo «eat»?", "¿Qué significa «eat»?"),
                    java.util.Map.entry("¿Qué significa el verbo «run»?", "¿Qué significa «run»?"),
                    java.util.Map.entry("Completa la oración: «I ___ a book to learn its story.»", "Completa: «I ___ a book every night.»"),
                    java.util.Map.entry("Completa con la palabra que representa el número 4: «I have ___ apples.»", "Completa: «I have ___ apples.» (Tengo cuatro manzanas.)"),
                    java.util.Map.entry("¿Qué frase significa «un libro azul»?", "¿Cómo se dice «un libro azul» en inglés?"),
                    java.util.Map.entry("¿Cuál oración dice «La mochila es verde»?", "¿Cómo se dice «La mochila es verde» en inglés?"),
                    java.util.Map.entry("¿Qué palabra agregas para pedir algo «por favor»?", "¿Cómo se dice «por favor» en inglés?"),
                    java.util.Map.entry("En un diálogo, alguien pregunta «How are you?». ¿Cuál respuesta encaja?", "Completa el diálogo: «How are you?» — «___»"),
                    java.util.Map.entry("¿Qué palabra significa «goma de borrar»?", "¿Cómo se dice «goma de borrar» en inglés?"),
                    java.util.Map.entry("Completa: «I read a ___ with a story inside.»", "¿Qué palabra en inglés significa «libro»?"),
                    java.util.Map.entry("¿Qué debes hacer si lees «Open your notebook»?", "¿Qué significa «Open your notebook»?"),
                    java.util.Map.entry("¿Qué oración dice «El pájaro puede volar»?", "¿Cómo se dice «El pájaro puede volar» en inglés?"))
                    .forEach((enunciadoAnterior, enunciadoNuevo) -> revisiones.values().stream()
                            .filter(revision -> revision.pregunta().enunciado().equals(enunciadoNuevo))
                            .findFirst()
                            .ifPresent(revision -> preguntas.findAllByEnunciado(enunciadoAnterior).stream()
                                    .filter(pregunta -> pregunta.getId() <= 40
                                            && pregunta.getEstado() == EstadoPregunta.APROBADA
                                            && pregunta.getTema().getNombre().equals(revision.tema()))
                                    .forEach(pregunta -> aplicarRevisionSegura(pregunta, revision.pregunta()))));
            revisiones.values().forEach(revision -> preguntas.findAllByEnunciado(revision.pregunta().enunciado())
                    .stream()
                    .filter(pregunta -> pregunta.getId() <= 40
                            && pregunta.getEstado() == EstadoPregunta.APROBADA
                            && pregunta.getTema().getNombre().equals(revision.tema()))
                    .forEach(pregunta -> {
                        DefinicionPregunta nueva = revision.pregunta();
                        boolean sinCambios = pregunta.getAlternativaA().equals(nueva.a())
                                && pregunta.getAlternativaB().equals(nueva.b())
                                && pregunta.getAlternativaC().equals(nueva.c())
                                && pregunta.getAlternativaD().equals(nueva.d())
                                && pregunta.getRespuestaCorrecta() == nueva.correcta()
                                && pregunta.getExplicacion().equals(nueva.explicacion())
                                && pregunta.getDificultad() == nueva.dificultad();
                        if (!sinCambios) aplicarRevisionSegura(pregunta, nueva);
                    }));
            marcas.save(new MarcaInicializacion(CLAVE_MIGRACION_REDACCION_V6, Instant.now()));
        }

        private void migrarVocabularioDirectoSiCorresponde() {
            if (marcas.existsById(CLAVE_MIGRACION_VOCABULARIO_V7)) return;
            java.util.Map<String, RevisionPedagogica> revisiones = revisionesPedagogicas();
            java.util.Map.ofEntries(
                    java.util.Map.entry("¿Qué verbo significa «saltar»?", "¿Cómo se dice «saltar» en inglés?"),
                    java.util.Map.entry("¿Qué palabra en inglés significa «tres»?", "¿Cómo se dice «tres» en inglés?"),
                    java.util.Map.entry("¿Qué palabra en inglés significa «rojo»?", "¿Cómo se dice «rojo» en inglés?"),
                    java.util.Map.entry("¿Qué palabra en inglés significa «cuaderno»?", "¿Cómo se dice «cuaderno» en inglés?"),
                    java.util.Map.entry("Completa: «I read a ___ with a story inside.»", "¿Cómo se dice «libro» en inglés?"),
                    java.util.Map.entry("¿Qué palabra en inglés significa «libro»?", "¿Cómo se dice «libro» en inglés?"),
                    java.util.Map.entry("¿Qué palabra en inglés significa «gato»?", "¿Cómo se dice «gato» en inglés?"),
                    java.util.Map.entry("¿Qué palabra en inglés significa «perro»?", "¿Cómo se dice «perro» en inglés?"))
                    .forEach((enunciadoAnterior, enunciadoNuevo) -> revisiones.values().stream()
                            .filter(revision -> revision.pregunta().enunciado().equals(enunciadoNuevo))
                            .findFirst()
                            .ifPresent(revision -> preguntas.findAllByEnunciado(enunciadoAnterior).stream()
                                    .filter(pregunta -> pregunta.getId() <= 40
                                            && pregunta.getEstado() == EstadoPregunta.APROBADA
                                            && pregunta.getTema().getNombre().equals(revision.tema()))
                                    .forEach(pregunta -> aplicarRevisionSegura(pregunta, revision.pregunta()))));
            revisiones.values().forEach(revision -> preguntas.findAllByEnunciado(revision.pregunta().enunciado())
                    .stream()
                    .filter(pregunta -> pregunta.getId() <= 40
                            && pregunta.getEstado() == EstadoPregunta.APROBADA
                            && pregunta.getTema().getNombre().equals(revision.tema()))
                    .forEach(pregunta -> {
                        DefinicionPregunta nueva = revision.pregunta();
                        boolean sinCambios = pregunta.getAlternativaA().equals(nueva.a())
                                && pregunta.getAlternativaB().equals(nueva.b())
                                && pregunta.getAlternativaC().equals(nueva.c())
                                && pregunta.getAlternativaD().equals(nueva.d())
                                && pregunta.getRespuestaCorrecta() == nueva.correcta()
                                && pregunta.getExplicacion().equals(nueva.explicacion())
                                && pregunta.getDificultad() == nueva.dificultad();
                        if (!sinCambios) aplicarRevisionSegura(pregunta, nueva);
                    }));
            marcas.save(new MarcaInicializacion(CLAVE_MIGRACION_VOCABULARIO_V7, Instant.now()));
        }

        private void migrarTextoInicialAlEspanol() {
            if (marcas.existsById(CLAVE_MIGRACION_ESPANOL)) {
                return;
            }
            java.util.Map<String, DefinicionPregunta> definicionesPorEnunciado = contenidoInicial().values().stream()
                    .flatMap(List::stream)
                    .collect(java.util.stream.Collectors.toMap(DefinicionPregunta::enunciado, definicion -> definicion));
            migracionEnunciados().forEach((anterior, nuevo) -> {
                DefinicionPregunta definicion = definicionesPorEnunciado.get(nuevo);
                if (definicion != null) {
                    preguntas.findAllByEnunciado(anterior).stream()
                            .filter(pregunta -> pregunta.getId() <= 40)
                            .filter(pregunta -> !preguntasAsignadas.existsByPreguntaId(pregunta.getId()))
                            .forEach(pregunta -> preguntas.actualizarTextoInicialPorId(
                                    pregunta.getId(), nuevo, definicion.explicacion()));
                }
            });
            marcas.save(new MarcaInicializacion(CLAVE_MIGRACION_ESPANOL, Instant.now()));
        }

        private static java.util.Map<String, String> migracionEnunciados() {
            return java.util.Map.ofEntries(
                    java.util.Map.entry("How do you say hola in English?", "¿Cómo se dice «hola» en inglés?"),
                    java.util.Map.entry("What do you say in the morning?", "¿Qué saludo se usa por la mañana?"),
                    java.util.Map.entry("How do you say adiós?", "¿Cómo se dice «adiós» en inglés?"),
                    java.util.Map.entry("What do you say to be polite when asking for something?", "¿Qué expresión se usa para pedir algo con cortesía?"),
                    java.util.Map.entry("How can you answer ‘How are you?’", "¿Cómo puedes responder a «How are you?»"),
                    java.util.Map.entry("What color is the sun in a drawing?", "¿De qué color suele ser el sol en un dibujo?"),
                    java.util.Map.entry("Which color is the sky on a clear day?", "¿Qué color tiene el cielo en un día despejado?"),
                    java.util.Map.entry("What color do you get when you mix red and white?", "¿Qué color obtienes al mezclar rojo y blanco?"),
                    java.util.Map.entry("Which word means verde?", "¿Qué palabra significa «verde» en inglés?"),
                    java.util.Map.entry("What color is a ripe banana?", "¿De qué color es un plátano maduro?"),
                    java.util.Map.entry("What number comes after one?", "¿Qué número viene después de «one»?"),
                    java.util.Map.entry("How do you write the number 5 in English?", "¿Cómo se escribe el número 5 en inglés?"),
                    java.util.Map.entry("What is two plus two?", "¿Cuánto es «two» más «two»?"),
                    java.util.Map.entry("Which number is between six and eight?", "¿Qué número está entre «six» y «eight»?"),
                    java.util.Map.entry("How many days are in one week?", "¿Cuántos días hay en una semana?"),
                    java.util.Map.entry("Which animal says ‘meow’?", "¿Qué animal dice «meow»?"),
                    java.util.Map.entry("Which animal can fly and has feathers?", "¿Qué animal puede volar y tiene plumas?"),
                    java.util.Map.entry("What is the English word for perro?", "¿Cuál es la palabra en inglés para «perro»?"),
                    java.util.Map.entry("Which animal is the biggest: a mouse, a dog, or an elephant?", "¿Cuál de estos animales es el más grande: a mouse, a dog o an elephant?"),
                    java.util.Map.entry("Which animal lives in water and has fins?", "¿Qué animal vive en el agua y tiene aletas?"),
                    java.util.Map.entry("What is the English word for madre?", "¿Cuál es la palabra en inglés para «madre»?"),
                    java.util.Map.entry("Who is your father's father?", "¿Cómo se llama en inglés el padre de tu padre?"),
                    java.util.Map.entry("What is the English word for hermana?", "¿Cuál es la palabra en inglés para «hermana»?"),
                    java.util.Map.entry("Who is your mother's brother?", "¿Cómo se llama en inglés el hermano de tu madre?"),
                    java.util.Map.entry("What is the English word for hijo?", "¿Cuál es la palabra en inglés para «hijo»?"),
                    java.util.Map.entry("What do you use to write with ink?", "¿Qué objeto se usa para escribir con tinta?"),
                    java.util.Map.entry("Which object can erase a pencil mark?", "¿Qué objeto sirve para borrar una marca de lápiz?"),
                    java.util.Map.entry("Where do you carry your school books?", "¿Dónde llevas tus libros escolares?"),
                    java.util.Map.entry("What can you use to draw a straight line?", "¿Qué objeto puedes usar para trazar una línea recta?"),
                    java.util.Map.entry("Which item has pages for writing notes?", "¿Qué objeto tiene páginas para escribir apuntes?"),
                    java.util.Map.entry("What does the verb ‘eat’ mean?", "¿Qué significa el verbo «eat»?"),
                    java.util.Map.entry("Choose the verb: ‘I ___ a book.’", "Elige el verbo que completa la oración: «I ___ a book.»"),
                    java.util.Map.entry("What does ‘run’ mean?", "¿Qué significa «run»?"),
                    java.util.Map.entry("Choose the verb: ‘Birds ___.’", "Elige el verbo que completa la oración: «Birds ___.»"),
                    java.util.Map.entry("Which word is a verb?", "¿Cuál de estas palabras es un verbo en inglés?"),
                    java.util.Map.entry("Choose the correct sentence.", "Elige la oración correcta en inglés."),
                    java.util.Map.entry("Complete: ‘They ___ friends.’", "Completa la oración en inglés: «They ___ friends.»"),
                    java.util.Map.entry("Which sentence means ‘Tengo un gato’ ?", "¿Qué oración significa «Tengo un gato» en español?"),
                    java.util.Map.entry("Choose the correct greeting sentence.", "Elige el saludo correcto en inglés."),
                    java.util.Map.entry("Complete: ‘This ___ my book.’", "Completa la oración en inglés: «This ___ my book.»")
            );
        }

        private record RevisionPedagogica(String tema, DefinicionPregunta pregunta) {}

        private static java.util.Map<String, RevisionPedagogica> revisionesPedagogicas() {
            return java.util.Map.ofEntries(
                    java.util.Map.entry("Elige la oración correcta en inglés.", r("Oraciones sencillas", p("¿Cómo se dice «Soy estudiante» en inglés?", "I am a student.", "She is a student.", "I am a teacher.", "You are a student.", OpcionPregunta.A, "I am a student significa «Soy estudiante».", NivelDificultad.INTERMEDIO))),
                    java.util.Map.entry("Completa la oración en inglés: «This ___ my book.»", r("Oraciones sencillas", p("Completa: «This ___ my book.» (Este es mi libro.)", "are", "is", "am", "be", OpcionPregunta.B, "Con this usamos is: This is my book.", NivelDificultad.INTERMEDIO))),
                    java.util.Map.entry("¿Qué oración significa «Tengo un gato» en español?", r("Oraciones sencillas", p("¿Qué oración significa «Tengo un gato»?", "I have a dog.", "I see a cat.", "I have a cat.", "I am a cat.", OpcionPregunta.C, "I have a cat significa «Tengo un gato».", NivelDificultad.INTERMEDIO))),
                    java.util.Map.entry("Elige el saludo correcto en inglés.", r("Oraciones sencillas", p("¿Cómo dices «Ella está feliz» en inglés?", "He is happy.", "She is tired.", "She has a cat.", "She is happy.", OpcionPregunta.D, "She is happy significa «Ella está feliz». Con she usamos is.", NivelDificultad.INTERMEDIO))),
                    java.util.Map.entry("Completa la oración en inglés: «They ___ friends.»", r("Oraciones sencillas", p("Completa: «She ___ to school every day.»", "goes", "go", "going", "is go", OpcionPregunta.A, "Con she, en presente simple el verbo lleva -s: goes.", NivelDificultad.INTERMEDIO))),
                    java.util.Map.entry("¿Qué significa el verbo «eat»?", r("Verbos básicos", p("¿Qué significa «eat»?", "Dormir", "Comer", "Leer", "Correr", OpcionPregunta.B, "Eat significa comer.", NivelDificultad.FACIL))),
                    java.util.Map.entry("Elige el verbo que completa la oración: «I ___ a book.»", r("Verbos básicos", p("Completa: «I ___ a book every night.»", "run", "eat", "read", "sleep", OpcionPregunta.C, "Read significa leer. «I read a book» significa «Leo un libro».", NivelDificultad.INTERMEDIO))),
                    java.util.Map.entry("¿Qué significa «run»?", r("Verbos básicos", p("¿Qué significa «run»?", "Saltar", "Caminar", "Comer", "Correr", OpcionPregunta.D, "Run significa correr.", NivelDificultad.FACIL))),
                    java.util.Map.entry("Elige el verbo que completa la oración: «Birds ___.»", r("Verbos básicos", p("Completa la frase: «The children ___ soccer after school.»", "play", "plays", "playing", "player", OpcionPregunta.A, "Con the children usamos play: The children play soccer.", NivelDificultad.INTERMEDIO))),
                    java.util.Map.entry("¿Cuál de estas palabras es un verbo en inglés?", r("Verbos básicos", p("¿Cómo se dice «saltar» en inglés?", "run", "jump", "walk", "swim", OpcionPregunta.B, "Jump significa saltar. Run, walk y swim también son verbos.", NivelDificultad.INTERMEDIO))),
                    java.util.Map.entry("¿Qué número viene después de «one»?", r("Números", p("¿Cómo se dice «tres» en inglés?", "two", "four", "three", "ten", OpcionPregunta.C, "Three significa tres.", NivelDificultad.FACIL))),
                    java.util.Map.entry("¿Cómo se escribe el número 5 en inglés?", r("Números", p("¿Cómo se escribe «cinco» en inglés?", "four", "six", "nine", "five", OpcionPregunta.D, "Cinco se escribe five en inglés.", NivelDificultad.FACIL))),
                    java.util.Map.entry("¿Cuánto es «two» más «two»?", r("Números", p("Completa: «I have ___ apples.» (Tengo cuatro manzanas.)", "four", "three", "five", "ten", OpcionPregunta.A, "Four significa cuatro: I have four apples.", NivelDificultad.INTERMEDIO))),
                    java.util.Map.entry("¿Qué número está entre «six» y «eight»?", r("Números", p("¿Qué número significa «twelve»?", "10", "12", "11", "20", OpcionPregunta.B, "Twelve significa doce.", NivelDificultad.INTERMEDIO))),
                    java.util.Map.entry("¿Cuántos días hay en una semana?", r("Números", p("Lee la frase: «There are ten pencils.» ¿Cuántos lápices hay?", "2", "7", "10", "12", OpcionPregunta.C, "Ten significa diez: There are ten pencils.", NivelDificultad.INTERMEDIO))),
                    java.util.Map.entry("¿De qué color suele ser el sol en un dibujo?", r("Colores", p("¿Cómo se dice «rojo» en inglés?", "blue", "green", "black", "red", OpcionPregunta.D, "Red significa rojo.", NivelDificultad.FACIL))),
                    java.util.Map.entry("¿Qué color tiene el cielo en un día despejado?", r("Colores", p("¿Qué significa blue en español?", "Azul", "Rosa", "Marrón", "Naranja", OpcionPregunta.A, "Blue significa azul.", NivelDificultad.FACIL))),
                    java.util.Map.entry("¿Qué color obtienes al mezclar rojo y blanco?", r("Colores", p("¿Cómo se dice «un libro azul» en inglés?", "a red book", "a blue book", "a blue pencil", "a green book", OpcionPregunta.B, "Blue significa azul y en inglés va antes del objeto: a blue book.", NivelDificultad.INTERMEDIO))),
                    java.util.Map.entry("¿Qué palabra significa «verde» en inglés?", r("Colores", p("¿Cómo se dice «La mochila es verde» en inglés?", "The book is green.", "The bag is blue.", "The bag is green.", "The bag is yellow.", OpcionPregunta.C, "The bag significa la mochila y green significa verde.", NivelDificultad.INTERMEDIO))),
                    java.util.Map.entry("¿De qué color es un plátano maduro?", r("Colores", p("¿Qué oración significa «El gato es negro»?", "The cat is white.", "The dog is black.", "The cat is brown.", "The cat is black.", OpcionPregunta.D, "The cat significa el gato y black significa negro.", NivelDificultad.INTERMEDIO))),
                    java.util.Map.entry("¿Cómo se dice «hola» en inglés?", r("Saludos", p("¿Cómo se dice «hola» en inglés?", "Hello", "Goodbye", "Please", "Thanks", OpcionPregunta.A, "Hello se usa para saludar: hola.", NivelDificultad.FACIL))),
                    java.util.Map.entry("¿Qué saludo se usa por la mañana?", r("Saludos", p("¿Qué significa Good morning?", "Buenas noches", "Buenos días", "Adiós", "Por favor", OpcionPregunta.B, "Good morning significa buenos días.", NivelDificultad.FACIL))),
                    java.util.Map.entry("¿Cómo se dice «adiós» en inglés?", r("Saludos", p("¿Cómo te despides de alguien en inglés?", "Please", "Hello", "Goodbye", "Thanks", OpcionPregunta.C, "Goodbye significa adiós.", NivelDificultad.FACIL))),
                    java.util.Map.entry("¿Qué expresión se usa para pedir algo con cortesía?", r("Saludos", p("¿Cómo se dice «por favor» en inglés?", "hello", "thanks", "goodbye", "please", OpcionPregunta.D, "Please significa «por favor».", NivelDificultad.INTERMEDIO))),
                    java.util.Map.entry("¿Cómo puedes responder a «How are you?»", r("Saludos", p("Completa el diálogo: «How are you?» — «___»", "I am fine, thanks.", "My name is Ana.", "See you tomorrow.", "It is blue.", OpcionPregunta.A, "I am fine, thanks significa «Estoy bien, gracias» y responde a How are you?", NivelDificultad.INTERMEDIO))),
                    java.util.Map.entry("¿Cuál es la palabra en inglés para «madre»?", r("Familia", p("¿Cómo se dice «madre» en inglés?", "sister", "mother", "cousin", "daughter", OpcionPregunta.B, "Mother significa madre.", NivelDificultad.FACIL))),
                    java.util.Map.entry("¿Cómo se llama en inglés el padre de tu padre?", r("Familia", p("¿Qué palabra en inglés significa «hermana»?", "aunt", "mother", "sister", "cousin", OpcionPregunta.C, "Sister significa hermana.", NivelDificultad.FACIL))),
                    java.util.Map.entry("¿Cuál es la palabra en inglés para «hermana»?", r("Familia", p("¿Cómo se dice «padre» en inglés?", "brother", "uncle", "son", "father", OpcionPregunta.D, "Father significa padre.", NivelDificultad.FACIL))),
                    java.util.Map.entry("¿Cómo se llama en inglés el hermano de tu madre?", r("Familia", p("Completa: «My mother's brother is my ___.»", "uncle", "cousin", "grandson", "father", OpcionPregunta.A, "Uncle significa tío, el hermano de la madre o del padre.", NivelDificultad.INTERMEDIO))),
                    java.util.Map.entry("¿Cuál es la palabra en inglés para «hijo»?", r("Familia", p("¿Qué significa «I have two sisters»?", "Tengo dos hermanos.", "Tengo dos hermanas.", "Tengo una hermana.", "Tengo dos primas.", OpcionPregunta.B, "I have significa tengo; two sisters significa dos hermanas.", NivelDificultad.INTERMEDIO))),
                    java.util.Map.entry("¿Qué objeto se usa para escribir con tinta?", r("Objetos escolares", p("¿Cómo se dice «cuaderno» en inglés?", "pencil", "ruler", "notebook", "eraser", OpcionPregunta.C, "Notebook significa cuaderno.", NivelDificultad.FACIL))),
                    java.util.Map.entry("¿Qué objeto sirve para borrar una marca de lápiz?", r("Objetos escolares", p("¿Cómo se dice «goma de borrar» en inglés?", "book", "bag", "desk", "eraser", OpcionPregunta.D, "Eraser significa goma de borrar.", NivelDificultad.FACIL))),
                    java.util.Map.entry("¿Dónde llevas tus libros escolares?", r("Objetos escolares", p("¿Cómo se dice «libro» en inglés?", "book", "notebook", "pencil", "desk", OpcionPregunta.A, "Book significa libro; notebook significa cuaderno.", NivelDificultad.INTERMEDIO))),
                    java.util.Map.entry("¿Qué objeto puedes usar para trazar una línea recta?", r("Objetos escolares", p("¿Qué significa «Open your notebook»?", "Abre tu libro.", "Abre tu cuaderno.", "Cierra tu cuaderno.", "Guarda tu lápiz.", OpcionPregunta.B, "Open significa abre y your notebook significa tu cuaderno.", NivelDificultad.INTERMEDIO))),
                    java.util.Map.entry("¿Qué objeto tiene páginas para escribir apuntes?", r("Objetos escolares", p("¿Qué significa «This is my pencil case»?", "Este es mi cuaderno.", "Ese es mi lápiz.", "Este es mi estuche.", "Esta es mi regla.", OpcionPregunta.C, "Pencil case significa estuche; this is my significa este es mi.", NivelDificultad.INTERMEDIO))),
                    java.util.Map.entry("¿Qué animal dice «meow»?", r("Animales", p("¿Cómo se dice «gato» en inglés?", "dog", "cow", "duck", "cat", OpcionPregunta.D, "Cat significa gato.", NivelDificultad.FACIL))),
                    java.util.Map.entry("¿Qué animal puede volar y tiene plumas?", r("Animales", p("¿Cómo se dice «perro» en inglés?", "dog", "fish", "bird", "horse", OpcionPregunta.A, "Dog significa perro.", NivelDificultad.FACIL))),
                    java.util.Map.entry("¿Cuál es la palabra en inglés para «perro»?", r("Animales", p("¿Cómo se dice «El pájaro puede volar» en inglés?", "The fish can fly.", "The bird can fly.", "The cat can fly.", "The dog can fly.", OpcionPregunta.B, "The bird significa el pájaro y can fly significa puede volar.", NivelDificultad.INTERMEDIO))),
                    java.util.Map.entry("¿Cuál de estos animales es el más grande: a mouse, a dog o an elephant?", r("Animales", p("Completa: «A baby cat is a ___.»", "puppy", "chick", "kitten", "calf", OpcionPregunta.C, "Kitten significa gatito; puppy es un perrito.", NivelDificultad.INTERMEDIO))),
                    java.util.Map.entry("¿Qué animal vive en el agua y tiene aletas?", r("Animales", p("Lee: «The fish can swim.» ¿Qué animal puede nadar?", "The bird", "The cat", "The horse", "The fish", OpcionPregunta.D, "Fish significa pez y can swim significa puede nadar.", NivelDificultad.INTERMEDIO)))
            );
        }

        private static RevisionPedagogica r(String tema, DefinicionPregunta pregunta) {
            return new RevisionPedagogica(tema, pregunta);
        }

        private static java.util.Map<String, List<DefinicionPregunta>> contenidoInicial() {
            java.util.Map<String, RevisionPedagogica> revisiones = revisionesPedagogicas();
            List<String> ordenOriginal = List.of(
                    "Elige la oración correcta en inglés.",
                    "Completa la oración en inglés: «This ___ my book.»",
                    "¿Qué oración significa «Tengo un gato» en español?",
                    "Elige el saludo correcto en inglés.",
                    "Completa la oración en inglés: «They ___ friends.»",
                    "¿Qué significa el verbo «eat»?",
                    "Elige el verbo que completa la oración: «I ___ a book.»",
                    "¿Qué significa «run»?",
                    "Elige el verbo que completa la oración: «Birds ___.»",
                    "¿Cuál de estas palabras es un verbo en inglés?",
                    "¿Qué número viene después de «one»?",
                    "¿Cómo se escribe el número 5 en inglés?",
                    "¿Cuánto es «two» más «two»?",
                    "¿Qué número está entre «six» y «eight»?",
                    "¿Cuántos días hay en una semana?",
                    "¿De qué color suele ser el sol en un dibujo?",
                    "¿Qué color tiene el cielo en un día despejado?",
                    "¿Qué color obtienes al mezclar rojo y blanco?",
                    "¿Qué palabra significa «verde» en inglés?",
                    "¿De qué color es un plátano maduro?",
                    "¿Cómo se dice «hola» en inglés?",
                    "¿Qué saludo se usa por la mañana?",
                    "¿Cómo se dice «adiós» en inglés?",
                    "¿Qué expresión se usa para pedir algo con cortesía?",
                    "¿Cómo puedes responder a «How are you?»",
                    "¿Cuál es la palabra en inglés para «madre»?",
                    "¿Cómo se llama en inglés el padre de tu padre?",
                    "¿Cuál es la palabra en inglés para «hermana»?",
                    "¿Cómo se llama en inglés el hermano de tu madre?",
                    "¿Cuál es la palabra en inglés para «hijo»?",
                    "¿Qué objeto se usa para escribir con tinta?",
                    "¿Qué objeto sirve para borrar una marca de lápiz?",
                    "¿Dónde llevas tus libros escolares?",
                    "¿Qué objeto puedes usar para trazar una línea recta?",
                    "¿Qué objeto tiene páginas para escribir apuntes?",
                    "¿Qué animal dice «meow»?",
                    "¿Qué animal puede volar y tiene plumas?",
                    "¿Cuál es la palabra en inglés para «perro»?",
                    "¿Cuál de estos animales es el más grande: a mouse, a dog o an elephant?",
                    "¿Qué animal vive en el agua y tiene aletas?"
            );
            java.util.Map<String, List<DefinicionPregunta>> porTema = new java.util.LinkedHashMap<>();
            for (String enunciadoOriginal : ordenOriginal) {
                RevisionPedagogica revision = revisiones.get(enunciadoOriginal);
                if (revision != null) porTema.computeIfAbsent(revision.tema(), ignorado -> new java.util.ArrayList<>())
                        .add(revision.pregunta());
            }
            return porTema;
        }
        private static DefinicionPregunta p(String enunciado, String a, String b, String c, String d,
                                            OpcionPregunta correcta, String explicacion,
                                            NivelDificultad dificultad) {
            return new DefinicionPregunta(enunciado, a, b, c, d, correcta, explicacion, dificultad);
        }
    }
}
