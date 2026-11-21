package com.petmin.learn.service.impl;

import com.petmin.learn.dto.AsignacionRefuerzoVistaDto;
import com.petmin.learn.dto.EstudianteFormDto;
import com.petmin.learn.dto.EstudianteVistaDto;
import com.petmin.learn.entity.AsignacionRefuerzo;
import com.petmin.learn.entity.Aula;
import com.petmin.learn.entity.Estudiante;
import com.petmin.learn.exception.ReglaNegocioException;
import com.petmin.learn.exception.RecursoNoEncontradoException;
import com.petmin.learn.repository.AsignacionRefuerzoRepository;
import com.petmin.learn.repository.AulaRepository;
import com.petmin.learn.repository.EstudianteRepository;
import com.petmin.learn.service.EstudianteService;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class EstudianteServiceImpl implements EstudianteService {

    private final EstudianteRepository estudianteRepository;
    private final AulaRepository aulaRepository;
    private final AsignacionRefuerzoRepository asignacionRepository;

    public EstudianteServiceImpl(EstudianteRepository estudianteRepository, AulaRepository aulaRepository,
                                 AsignacionRefuerzoRepository asignacionRepository) {
        this.estudianteRepository = estudianteRepository;
        this.aulaRepository = aulaRepository;
        this.asignacionRepository = asignacionRepository;
    }

    @Override
    public List<EstudianteVistaDto> listarEstudiantes(Long aulaId, String busqueda) {
        String termino = busqueda == null || busqueda.isBlank() ? null : busqueda.trim();
        return estudianteRepository.buscar(aulaId, termino).stream().map(this::aVista).toList();
    }

    @Override
    public EstudianteFormDto obtenerEstudiantePorId(Long id) {
        Estudiante estudiante = buscar(id);
        EstudianteFormDto formulario = new EstudianteFormDto();
        formulario.setCodigoInterno(estudiante.getCodigoInterno());
        formulario.setNombres(estudiante.getNombres());
        formulario.setApellidos(estudiante.getApellidos());
        formulario.setAulaId(estudiante.getAula().getId());
        formulario.setActivo(estudiante.isActivo());
        return formulario;
    }

    @Override
    @Transactional
    public EstudianteVistaDto crearEstudiante(EstudianteFormDto formulario) {
        String codigo = limpiar(formulario.getCodigoInterno()).toUpperCase(Locale.ROOT);
        validarCodigo(codigo, null);
        Aula aula = buscarAula(formulario.getAulaId());
        Estudiante estudiante = new Estudiante(codigo, limpiar(formulario.getNombres()),
                limpiar(formulario.getApellidos()), aula, formulario.isActivo());
        return aVista(estudianteRepository.save(estudiante));
    }

    @Override
    @Transactional
    public EstudianteVistaDto actualizarEstudiante(Long id, EstudianteFormDto formulario) {
        Estudiante estudiante = buscar(id);
        String codigo = limpiar(formulario.getCodigoInterno()).toUpperCase(Locale.ROOT);
        validarCodigo(codigo, id);
        Aula aula = buscarAula(formulario.getAulaId());
        estudiante.actualizar(codigo, limpiar(formulario.getNombres()), limpiar(formulario.getApellidos()),
                aula, formulario.isActivo());
        return aVista(estudianteRepository.save(estudiante));
    }

    @Override
    public List<AsignacionRefuerzoVistaDto> obtenerAsignacionesDelEstudiante(Long id) {
        buscar(id);
        return asignacionRepository.findByEstudianteIdOrderByFechaCreacionDesc(id).stream()
                .map(this::asignacionVista).toList();
    }

    private void validarCodigo(String codigo, Long id) {
        boolean duplicado = id == null ? estudianteRepository.existsByCodigoInternoIgnoreCase(codigo)
                : estudianteRepository.existsByCodigoInternoIgnoreCaseAndIdNot(codigo, id);
        if (duplicado) throw new ReglaNegocioException("Ese código interno ya está registrado.");
    }

    private Estudiante buscar(Long id) {
        return estudianteRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No encontramos al estudiante solicitado."));
    }

    private Aula buscarAula(Long id) {
        return aulaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No encontramos el aula seleccionada."));
    }

    private EstudianteVistaDto aVista(Estudiante estudiante) {
        Aula aula = estudiante.getAula();
        return new EstudianteVistaDto(estudiante.getId(), estudiante.getCodigoInterno(), estudiante.getNombres(),
                estudiante.getApellidos(), aula.getId(), aula.getNombre() + " · " + aula.getSeccion(),
                aula.getDocenteResponsable().getNombres() + " " + aula.getDocenteResponsable().getApellidos(),
                estudiante.isActivo());
    }

    private AsignacionRefuerzoVistaDto asignacionVista(AsignacionRefuerzo asignacion) {
        Estudiante estudiante = asignacion.getEstudiante();
        Aula aula = estudiante.getAula();
        return new AsignacionRefuerzoVistaDto(asignacion.getId(), estudiante.getId(),
                estudiante.getNombres() + " " + estudiante.getApellidos(),
                aula.getNombre() + " · " + aula.getSeccion(), asignacion.getTema().getId(),
                asignacion.getTema().getNombre(), asignacion.getDificultad(), asignacion.getCantidadPreguntas(),
                asignacion.getFechaCreacion(), asignacion.getEstado(),
                asignacion.getDocenteResponsable().getNombres() + " " + asignacion.getDocenteResponsable().getApellidos());
    }

    private String limpiar(String valor) { return valor.trim(); }
}
