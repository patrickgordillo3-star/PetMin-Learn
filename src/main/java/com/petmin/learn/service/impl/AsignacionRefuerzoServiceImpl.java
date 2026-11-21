package com.petmin.learn.service.impl;

import com.petmin.learn.dto.AsignacionDetalleDto;
import com.petmin.learn.dto.AsignacionRefuerzoFormDto;
import com.petmin.learn.dto.AsignacionRefuerzoVistaDto;
import com.petmin.learn.dto.PreguntaAsignadaVistaDto;
import com.petmin.learn.dto.PreguntaSeleccionDto;
import com.petmin.learn.entity.AsignacionRefuerzo;
import com.petmin.learn.entity.Aula;
import com.petmin.learn.entity.Estudiante;
import com.petmin.learn.entity.EstadoAsignacion;
import com.petmin.learn.entity.EstadoPregunta;
import com.petmin.learn.entity.ModoSeleccionPreguntas;
import com.petmin.learn.entity.NivelDificultad;
import com.petmin.learn.entity.Pregunta;
import com.petmin.learn.entity.PreguntaAsignada;
import com.petmin.learn.entity.Tema;
import com.petmin.learn.exception.ReglaNegocioException;
import com.petmin.learn.exception.RecursoNoEncontradoException;
import com.petmin.learn.repository.AsignacionRefuerzoRepository;
import com.petmin.learn.repository.AulaRepository;
import com.petmin.learn.repository.EstudianteRepository;
import com.petmin.learn.repository.PreguntaAsignadaRepository;
import com.petmin.learn.repository.PreguntaRepository;
import com.petmin.learn.repository.TemaRepository;
import com.petmin.learn.service.AsignacionRefuerzoService;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AsignacionRefuerzoServiceImpl implements AsignacionRefuerzoService {

    private final AsignacionRefuerzoRepository asignacionRepository;
    private final PreguntaAsignadaRepository preguntaAsignadaRepository;
    private final PreguntaRepository preguntaRepository;
    private final EstudianteRepository estudianteRepository;
    private final AulaRepository aulaRepository;
    private final TemaRepository temaRepository;

    public AsignacionRefuerzoServiceImpl(AsignacionRefuerzoRepository asignacionRepository,
                                         PreguntaAsignadaRepository preguntaAsignadaRepository,
                                         PreguntaRepository preguntaRepository,
                                         EstudianteRepository estudianteRepository,
                                         AulaRepository aulaRepository,
                                         TemaRepository temaRepository) {
        this.asignacionRepository = asignacionRepository;
        this.preguntaAsignadaRepository = preguntaAsignadaRepository;
        this.preguntaRepository = preguntaRepository;
        this.estudianteRepository = estudianteRepository;
        this.aulaRepository = aulaRepository;
        this.temaRepository = temaRepository;
    }

    @Override
    @Transactional
    public AsignacionDetalleDto crearAsignacion(AsignacionRefuerzoFormDto formulario) {
        validarPreguntasSeleccionadas(formulario);
        Aula aula = aulaRepository.findById(formulario.getAulaId())
                .orElseThrow(() -> new RecursoNoEncontradoException("No encontramos el aula seleccionada."));
        Estudiante estudiante = estudianteRepository.findById(formulario.getEstudianteId())
                .orElseThrow(() -> new RecursoNoEncontradoException("No encontramos al estudiante seleccionado."));
        if (!estudiante.isActivo()) throw new ReglaNegocioException("No se pueden asignar actividades a un estudiante inactivo.");
        if (!estudiante.getAula().getId().equals(aula.getId())) {
            throw new ReglaNegocioException("El estudiante seleccionado no pertenece al aula indicada.");
        }
        Tema tema = temaRepository.findById(formulario.getTemaId())
                .orElseThrow(() -> new RecursoNoEncontradoException("No encontramos el tema seleccionado."));

        List<Pregunta> seleccionadas = seleccionarPreguntas(formulario);
        AsignacionRefuerzo asignacion = asignacionRepository.save(new AsignacionRefuerzo(
                estudiante, tema, formulario.getDificultad(), formulario.getCantidadPreguntas(),
                Instant.now(), aula.getDocenteResponsable()));

        List<PreguntaAsignada> relaciones = new ArrayList<>();
        for (int indice = 0; indice < seleccionadas.size(); indice++) {
            relaciones.add(new PreguntaAsignada(asignacion, seleccionadas.get(indice), indice + 1));
        }
        preguntaAsignadaRepository.saveAll(relaciones);
        return obtenerDetalleAsignacion(asignacion.getId());
    }

    @Override
    public List<AsignacionRefuerzoVistaDto> listarAsignaciones(Long aulaId, Long estudianteId) {
        return asignacionRepository.buscar(aulaId, estudianteId).stream().map(this::aVista).toList();
    }

    @Override
    public List<AsignacionRefuerzoVistaDto> listarAsignacionesPorEstudiante(Long estudianteId) {
        return asignacionRepository.findByEstudianteIdOrderByFechaCreacionDesc(estudianteId)
                .stream().map(this::aVista).toList();
    }

    @Override
    public AsignacionDetalleDto obtenerDetalleAsignacion(Long id) {
        AsignacionRefuerzo asignacion = asignacionRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No encontramos la asignación solicitada."));
        List<PreguntaAsignadaVistaDto> preguntas = preguntaAsignadaRepository
                .findByAsignacionIdOrderByOrdenPresentacionAsc(id).stream()
                .map(relacion -> new PreguntaAsignadaVistaDto(relacion.getOrdenPresentacion(),
                        relacion.getPregunta().getTema().getNombre(), relacion.getPregunta().getEnunciado(),
                        alternativas(relacion.getPregunta())))
                .toList();
        return new AsignacionDetalleDto(aVista(asignacion), preguntas);
    }

    @Override
    public List<PreguntaSeleccionDto> listarPreguntasDisponibles(Long temaId, NivelDificultad dificultad) {
        if (temaId == null || dificultad == null) return List.of();
        return preguntasDisponibles(temaId, dificultad).stream().map(this::preguntaVista).toList();
    }

    @Override
    public void validarPreguntasSeleccionadas(AsignacionRefuerzoFormDto formulario) {
        if (formulario.getTemaId() == null || formulario.getDificultad() == null
                || formulario.getCantidadPreguntas() == null) return;
        if (formulario.getCantidadPreguntas() < 1 || formulario.getCantidadPreguntas() > 40) {
            throw new ReglaNegocioException("La cantidad debe estar entre 1 y 40 preguntas.");
        }
        List<Pregunta> disponibles = preguntasDisponibles(formulario.getTemaId(), formulario.getDificultad());
        if (disponibles.size() < formulario.getCantidadPreguntas()) {
            throw new ReglaNegocioException("No hay suficientes preguntas aprobadas para el tema y dificultad seleccionados.");
        }
        if (formulario.getModoSeleccion() == ModoSeleccionPreguntas.MANUAL) {
            List<Long> ids = formulario.getPreguntasSeleccionadas() == null ? List.of() : formulario.getPreguntasSeleccionadas();
            if (new HashSet<>(ids).size() != ids.size()) {
                throw new ReglaNegocioException("La selección contiene preguntas repetidas.");
            }
            if (ids.size() != formulario.getCantidadPreguntas()) {
                throw new ReglaNegocioException("Selecciona exactamente " + formulario.getCantidadPreguntas() + " preguntas.");
            }
            Set<Long> idsDisponibles = disponibles.stream().map(Pregunta::getId).collect(Collectors.toSet());
            if (!idsDisponibles.containsAll(ids)) {
                throw new ReglaNegocioException("Todas las preguntas elegidas deben estar aprobadas y coincidir con el tema y la dificultad.");
            }
        }
    }

    private List<Pregunta> seleccionarPreguntas(AsignacionRefuerzoFormDto formulario) {
        List<Pregunta> disponibles = preguntasDisponibles(formulario.getTemaId(), formulario.getDificultad());
        if (formulario.getModoSeleccion() == ModoSeleccionPreguntas.AUTOMATICA) {
            List<Pregunta> aleatorias = new ArrayList<>(disponibles);
            java.util.Collections.shuffle(aleatorias);
            return aleatorias.stream().limit(formulario.getCantidadPreguntas()).toList();
        }
        Map<Long, Pregunta> porId = disponibles.stream().collect(Collectors.toMap(Pregunta::getId, Function.identity()));
        return formulario.getPreguntasSeleccionadas().stream().map(porId::get).toList();
    }

    private List<Pregunta> preguntasDisponibles(Long temaId, NivelDificultad dificultad) {
        return preguntaRepository.findByEstadoAndTemaIdAndDificultadOrderByIdAsc(
                EstadoPregunta.APROBADA, temaId, dificultad);
    }

    private AsignacionRefuerzoVistaDto aVista(AsignacionRefuerzo asignacion) {
        Estudiante estudiante = asignacion.getEstudiante();
        Aula aula = estudiante.getAula();
        return new AsignacionRefuerzoVistaDto(asignacion.getId(), estudiante.getId(),
                estudiante.getNombres() + " " + estudiante.getApellidos(),
                aula.getNombre() + " · " + aula.getSeccion(), asignacion.getTema().getId(),
                asignacion.getTema().getNombre(), asignacion.getDificultad(), asignacion.getCantidadPreguntas(),
                asignacion.getFechaCreacion(), asignacion.getEstado(),
                asignacion.getDocenteResponsable().getNombres() + " " + asignacion.getDocenteResponsable().getApellidos());
    }

    private PreguntaSeleccionDto preguntaVista(Pregunta pregunta) {
        return new PreguntaSeleccionDto(pregunta.getId(), pregunta.getTema().getId(), pregunta.getEnunciado(),
                pregunta.getDificultad(), alternativas(pregunta));
    }

    private List<String> alternativas(Pregunta pregunta) {
        return List.of(pregunta.getAlternativaA(), pregunta.getAlternativaB(),
                pregunta.getAlternativaC(), pregunta.getAlternativaD());
    }
}
