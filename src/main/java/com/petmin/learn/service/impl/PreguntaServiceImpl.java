package com.petmin.learn.service.impl;

import com.petmin.learn.dto.PreguntaFormDto;
import com.petmin.learn.dto.PreguntaVistaDto;
import com.petmin.learn.entity.EstadoPregunta;
import com.petmin.learn.entity.NivelDificultad;
import com.petmin.learn.entity.OpcionPregunta;
import com.petmin.learn.entity.OrigenPregunta;
import com.petmin.learn.entity.Pregunta;
import com.petmin.learn.entity.Tema;
import com.petmin.learn.exception.PreguntaInvalidaException;
import com.petmin.learn.exception.ReglaNegocioException;
import com.petmin.learn.exception.RecursoNoEncontradoException;
import com.petmin.learn.mapper.PreguntaMapper;
import com.petmin.learn.repository.PreguntaRepository;
import com.petmin.learn.repository.PreguntaAsignadaRepository;
import com.petmin.learn.service.PreguntaService;
import com.petmin.learn.service.TemaService;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class PreguntaServiceImpl implements PreguntaService {

    private final PreguntaRepository preguntaRepository;
    private final PreguntaAsignadaRepository preguntaAsignadaRepository;
    private final TemaService temaService;
    private final PreguntaMapper preguntaMapper;
    @org.springframework.beans.factory.annotation.Autowired
    private com.petmin.learn.market.SubtemaRepository subtemas;
    private void asignarSubtema(Pregunta pregunta, PreguntaFormDto formulario) {
        if (subtemas == null) return; // Constructor-only unit fixtures have no database.
        var subtema = formulario.getSubtemaId() == null
            ? subtemas.findByTemaIdAndNombreIgnoreCase(pregunta.getTema().getId(), "General")
                .orElseGet(() -> subtemas.save(new com.petmin.learn.market.Subtema("General", pregunta.getTema())))
            : subtemas.findById(formulario.getSubtemaId()).orElseThrow(() -> new PreguntaInvalidaException("Selecciona un subtema existente."));
        pregunta.asignarSubtema(subtema);
    }

    public PreguntaServiceImpl(PreguntaRepository preguntaRepository, PreguntaAsignadaRepository preguntaAsignadaRepository,
                               TemaService temaService,
                               PreguntaMapper preguntaMapper) {
        this.preguntaRepository = preguntaRepository;
        this.preguntaAsignadaRepository = preguntaAsignadaRepository;
        this.temaService = temaService;
        this.preguntaMapper = preguntaMapper;
    }

    @Override
    public List<PreguntaVistaDto> listarPreguntas(Long temaId, NivelDificultad dificultad) {
        List<Pregunta> preguntas;
        if (temaId != null && dificultad != null) {
            preguntas = preguntaRepository.findByTemaIdAndDificultadOrderByIdDesc(temaId, dificultad);
        } else if (temaId != null) {
            preguntas = preguntaRepository.findByTemaIdOrderByIdDesc(temaId);
        } else if (dificultad != null) {
            preguntas = preguntaRepository.findByDificultadOrderByIdDesc(dificultad);
        } else {
            preguntas = preguntaRepository.findAllByOrderByIdDesc();
        }
        return preguntas.stream().map(preguntaMapper::toVistaDto).toList();
    }

    @Override
    public PreguntaVistaDto obtenerPreguntaPorId(Long id) {
        return preguntaMapper.toVistaDto(buscarEntidad(id));
    }

    @Override
    public PreguntaFormDto obtenerFormularioPorId(Long id) {
        return preguntaMapper.toFormDto(buscarEntidad(id));
    }

    @Override
    @Transactional
    public PreguntaVistaDto crearPregunta(PreguntaFormDto formulario) {
        validarAlternativas(formulario);
        Tema tema = temaService.obtenerTemaPorId(formulario.getTemaId());
        Pregunta pregunta = construirPregunta(formulario, tema);
        asignarSubtema(pregunta, formulario);
        return preguntaMapper.toVistaDto(preguntaRepository.save(pregunta));
    }

    @Override
    @Transactional
    public PreguntaVistaDto actualizarPregunta(Long id, PreguntaFormDto formulario) {
        validarAlternativas(formulario);
        Pregunta pregunta = buscarEntidad(id);
        Tema tema = temaService.obtenerTemaPorId(formulario.getTemaId());
        if (preguntaAsignadaRepository.existsByPreguntaId(id)) {
            // Las actividades ya creadas conservan su versión; la corrección genera una nueva fila aprobada.
            pregunta.rechazar();
            preguntaRepository.save(pregunta);
            Pregunta versionNueva = new Pregunta(tema, limpiar(formulario.getEnunciado()),
                    limpiar(formulario.getAlternativaA()), limpiar(formulario.getAlternativaB()),
                    limpiar(formulario.getAlternativaC()), limpiar(formulario.getAlternativaD()),
                    formulario.getRespuestaCorrecta(), limpiar(formulario.getExplicacion()),
                    formulario.getDificultad(), pregunta.getOrigen(), EstadoPregunta.APROBADA);
            asignarSubtema(versionNueva, formulario);
            return preguntaMapper.toVistaDto(preguntaRepository.save(versionNueva));
        }
        pregunta.actualizar(tema, limpiar(formulario.getEnunciado()), limpiar(formulario.getAlternativaA()),
                limpiar(formulario.getAlternativaB()), limpiar(formulario.getAlternativaC()),
                limpiar(formulario.getAlternativaD()), formulario.getRespuestaCorrecta(),
                limpiar(formulario.getExplicacion()), formulario.getDificultad());
        asignarSubtema(pregunta, formulario);
        return preguntaMapper.toVistaDto(preguntaRepository.save(pregunta));
    }

    @Override
    @Transactional
    public void eliminarPregunta(Long id) {
        Pregunta pregunta = buscarEntidad(id);
        if (preguntaAsignadaRepository.existsByPreguntaId(id)) {
            throw new ReglaNegocioException("Esta pregunta forma parte de una asignación y no se puede eliminar.");
        }
        preguntaRepository.delete(pregunta);
    }

    @Override
    public void validarAlternativas(PreguntaFormDto formulario) {
        if (formulario.getSubtemaId() != null && subtemas != null) {
            var selected = subtemas.findById(formulario.getSubtemaId()).orElseThrow(() -> new PreguntaInvalidaException("Selecciona un subtema existente."));
            if (!selected.getTema().getId().equals(formulario.getTemaId())) throw new PreguntaInvalidaException("El subtema debe pertenecer al tema elegido.");
        }
        List<String> alternativas = Arrays.asList(formulario.getAlternativaA(), formulario.getAlternativaB(),
                formulario.getAlternativaC(), formulario.getAlternativaD());
        if (alternativas.stream().anyMatch(valor -> valor == null || valor.isBlank())) {
            throw new PreguntaInvalidaException("Completa las cuatro alternativas.");
        }
        long diferentes = alternativas.stream()
                .map(valor -> limpiar(valor).toLowerCase(Locale.ROOT))
                .distinct()
                .count();
        if (diferentes != OpcionPregunta.values().length) {
            throw new PreguntaInvalidaException("Las cuatro alternativas deben tener textos distintos.");
        }
        if (formulario.getRespuestaCorrecta() == null
                || Arrays.stream(OpcionPregunta.values()).noneMatch(opcion -> opcion == formulario.getRespuestaCorrecta())) {
            throw new PreguntaInvalidaException("Selecciona una alternativa correcta entre A y D.");
        }
    }

    @Override
    public long contarPreguntas() {
        return preguntaRepository.count();
    }

    @Override
    public long contarPreguntasPendientes() {
        return preguntaRepository.countByEstado(EstadoPregunta.PENDIENTE);
    }

    private Pregunta buscarEntidad(Long id) {
        return preguntaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No encontramos la pregunta solicitada."));
    }

    private Pregunta construirPregunta(PreguntaFormDto formulario, Tema tema) {
        return new Pregunta(tema, limpiar(formulario.getEnunciado()), limpiar(formulario.getAlternativaA()),
                limpiar(formulario.getAlternativaB()), limpiar(formulario.getAlternativaC()),
                limpiar(formulario.getAlternativaD()), formulario.getRespuestaCorrecta(),
                limpiar(formulario.getExplicacion()), formulario.getDificultad(),
                OrigenPregunta.MANUAL, EstadoPregunta.APROBADA);
    }

    private String limpiar(String valor) {
        return valor.trim();
    }
}
