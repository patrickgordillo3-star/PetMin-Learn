package com.petmin.learn.market;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.petmin.learn.entity.*;
import com.petmin.learn.repository.*;
import com.petmin.learn.store.StorePackageRepository;
import com.petmin.learn.store.StoreService;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class CatalogPublisher {
    private final AsignaturaRepository courses;
    private final TemaRepository topics;
    private final SubtemaRepository subtopics;
    private final PreguntaRepository bank;
    private final StoreService store;
    private final StorePackageRepository packages;
    private final ObjectMapper mapper;

    CatalogPublisher(AsignaturaRepository courses, TemaRepository topics, SubtemaRepository subtopics,
                     PreguntaRepository bank, StoreService store, StorePackageRepository packages,
                     ObjectMapper mapper) {
        this.courses = courses;
        this.topics = topics;
        this.subtopics = subtopics;
        this.bank = bank;
        this.store = store;
        this.packages = packages;
        this.mapper = mapper;
    }

    public record Entry(String course, String topic, String subtopic, String prompt, List<String> options,
                        int correctAnswer, String answer, String explanation, String skill, JsonNode evidence) {
        NivelDificultad difficulty() {
            return skill.startsWith("reading") || skill.equals("family-relations") || skill.equals("pet-scenario")
                    ? NivelDificultad.INTERMEDIO : NivelDificultad.FACIL;
        }
    }

    static void validate(Entry question) {
        if (question.course() == null || question.course().isBlank() || question.topic() == null ||
                question.topic().isBlank() || question.subtopic() == null || question.subtopic().isBlank() ||
                question.prompt() == null || question.prompt().isBlank() || question.prompt().length() > 500 ||
                question.explanation() == null || question.explanation().isBlank() || question.explanation().length() > 1000 ||
                question.skill() == null || question.skill().isBlank()) {
            throw new IllegalArgumentException("Contenido incompleto o demasiado largo.");
        }
        if (question.options() == null || question.options().size() != 4 ||
                question.options().stream().anyMatch(option -> option == null || option.isBlank() || option.length() > 250) ||
                question.options().stream().map(option -> option.strip().toLowerCase(Locale.ROOT)).distinct().count() != 4 ||
                question.correctAnswer() < 0 || question.correctAnswer() >= 4 ||
                !question.options().get(question.correctAnswer()).equals(question.answer())) {
            throw new IllegalArgumentException("Se requieren cuatro alternativas distintas y una única respuesta correcta.");
        }
    }

    List<Entry> definitions(String resource, String version, int topicCount) throws IOException {
        try (var input = new ClassPathResource(resource).getInputStream()) {
            var root = mapper.readTree(input);
            if (!version.equals(root.path("version").asText()) || !root.path("questions").isArray()) {
                throw new IllegalArgumentException("Versión o formato de catálogo incorrecto.");
            }
            var entries = new ArrayList<Entry>();
            var prompts = new HashSet<String>();
            for (var node : root.path("questions")) {
                var entry = mapper.treeToValue(node, Entry.class);
                validate(entry);
                if (!prompts.add(QuestionOrder.fingerprint(entry.prompt()))) {
                    throw new IllegalArgumentException("El catálogo contiene enunciados duplicados.");
                }
                entries.add(entry);
            }
            var groups = group(entries);
            if (groups.size() != topicCount || groups.values().stream().anyMatch(rows -> rows.size() != 150)) {
                throw new IllegalArgumentException("Cada tema del catálogo debe aportar 150 preguntas.");
            }
            return List.copyOf(entries);
        }
    }

    @Transactional
    public void publish(List<Entry> entries, BigDecimal price, String packageDescription) {
        var groups = group(entries);
        var approved = bank.findByEstadoOrderByTemaNombreAscIdAsc(EstadoPregunta.APROBADA);
        var seen = new HashSet<String>();
        bank.findAll().forEach(question -> seen.add(QuestionOrder.fingerprint(question.getEnunciado())));
        var published = packages.findAll();
        for (var group : groups.entrySet()) {
            var key = group.getKey();
            var original = approved.stream().filter(question ->
                    question.getTema().getNombre().equals(key.topic()) &&
                    question.getTema().getAsignatura().getNombre().equals(key.course())).toList();
            if (original.size() > 150 ||
                    original.stream().map(question -> QuestionOrder.fingerprint(question.getEnunciado())).distinct().count() != original.size()) {
                throw new IllegalStateException("Revisa el tema «" + key.topic() + "»: supera 150 preguntas o contiene duplicados.");
            }

            var course = courses.findByNombreIgnoreCase(key.course())
                    .orElseGet(() -> courses.save(new Asignatura(key.course())));
            var topic = topics.findAll().stream()
                    .filter(item -> item.getAsignatura().getId().equals(course.getId()) && item.getNombre().equals(key.topic()))
                    .findFirst().orElseGet(() -> topics.save(new Tema(key.topic(), course)));
            var categories = new LinkedHashMap<String, Subtema>();
            for (var item : group.getValue()) {
                categories.computeIfAbsent(item.subtopic(), name -> subtopics.findByTemaIdAndNombreIgnoreCase(topic.getId(), name)
                        .orElseGet(() -> subtopics.save(new Subtema(name, topic))));
            }
            for (var question : original) {
                if (question.getSubtema() == null || question.getSubtema().getNombre().equals("General")) {
                    question.asignarSubtema(categories.values().iterator().next());
                }
            }

            int count = original.size();
            for (var item : group.getValue()) {
                if (count == 150) {
                    break;
                }
                if (!seen.add(QuestionOrder.fingerprint(item.prompt()))) {
                    continue;
                }
                var choices = item.options();
                var question = new Pregunta(topic, item.prompt(), choices.get(0), choices.get(1), choices.get(2),
                        choices.get(3), OpcionPregunta.values()[item.correctAnswer()], item.explanation(), item.difficulty(),
                        OrigenPregunta.MANUAL, EstadoPregunta.APROBADA);
                question.asignarSubtema(categories.get(item.subtopic()));
                bank.save(question);
                count++;
            }
            if (count != 150) {
                throw new IllegalStateException("No se pudo completar el tema «" + key.topic() + "» con contenido distinto.");
            }
            boolean alreadyPublished = published.stream().anyMatch(pack ->
                    key.course().equals(pack.getCourse()) && key.topic().equals(pack.getTopic()) && pack.getQuestionCount() == 150);
            if (!alreadyPublished) {
                String description = packageDescription == null
                        ? "150 preguntas de " + key.topic() + ", organizadas en subtemas, con cuatro alternativas y explicación. Paquete de prueba."
                        : packageDescription;
                store.createTopicPackage(topic.getId(), key.topic(), description, price, "PEN");
            }
        }
    }

    private record CourseTopic(String course, String topic) {}

    private static Map<CourseTopic, List<Entry>> group(List<Entry> entries) {
        Map<CourseTopic, List<Entry>> groups = new LinkedHashMap<>();
        for (var entry : entries) {
            groups.computeIfAbsent(new CourseTopic(entry.course(), entry.topic()), key -> new ArrayList<>()).add(entry);
        }
        return groups;
    }
}
