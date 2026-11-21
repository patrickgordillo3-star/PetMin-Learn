package com.petmin.learn.service.impl;

import com.petmin.learn.dto.AulaFormDto;
import com.petmin.learn.dto.AulaVistaDto;
import com.petmin.learn.dto.EstudianteVistaDto;
import com.petmin.learn.entity.Aula;
import com.petmin.learn.entity.Docente;
import com.petmin.learn.entity.Estudiante;
import com.petmin.learn.exception.ReglaNegocioException;
import com.petmin.learn.exception.RecursoNoEncontradoException;
import com.petmin.learn.repository.AulaRepository;
import com.petmin.learn.repository.DocenteRepository;
import com.petmin.learn.repository.EstudianteRepository;
import com.petmin.learn.service.AulaService;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AulaServiceImpl implements AulaService {

    private final AulaRepository aulaRepository;
    private final DocenteRepository docenteRepository;
    private final EstudianteRepository estudianteRepository;

    public AulaServiceImpl(AulaRepository aulaRepository, DocenteRepository docenteRepository,
                          EstudianteRepository estudianteRepository) {
        this.aulaRepository = aulaRepository;
        this.docenteRepository = docenteRepository;
        this.estudianteRepository = estudianteRepository;
    }

    @Override
    public List<AulaVistaDto> listarAulas() {
        return aulaRepository.findAllByOrderByNombreAscSeccionAsc().stream().map(this::aVista).toList();
    }

    @Override
    public AulaFormDto obtenerAulaPorId(Long id) {
        Aula aula = buscar(id);
        AulaFormDto formulario = new AulaFormDto();
        formulario.setNombre(aula.getNombre());
        formulario.setSeccion(aula.getSeccion());
        formulario.setDocenteId(aula.getDocenteResponsable().getId());
        return formulario;
    }

    @Override
    @Transactional
    public AulaVistaDto crearAula(AulaFormDto formulario) {
        Docente docente = buscarDocente(formulario.getDocenteId());
        String nombre = limpiar(formulario.getNombre());
        String seccion = limpiar(formulario.getSeccion());
        validarUnicidad(null, docente.getId(), nombre, seccion);
        return aVista(aulaRepository.save(new Aula(nombre, seccion, docente)));
    }

    @Override
    @Transactional
    public AulaVistaDto actualizarAula(Long id, AulaFormDto formulario) {
        Aula aula = buscar(id);
        Docente docente = buscarDocente(formulario.getDocenteId());
        String nombre = limpiar(formulario.getNombre());
        String seccion = limpiar(formulario.getSeccion());
        validarUnicidad(id, docente.getId(), nombre, seccion);
        aula.actualizar(nombre, seccion, docente);
        return aVista(aulaRepository.save(aula));
    }

    @Override
    public List<EstudianteVistaDto> listarEstudiantesPorAula(Long aulaId) {
        buscar(aulaId);
        return estudianteRepository.findByAulaIdOrderByApellidosAscNombresAsc(aulaId)
                .stream().map(this::estudianteVista).toList();
    }

    private void validarUnicidad(Long id, Long docenteId, String nombre, String seccion) {
        boolean existe = id == null
                ? aulaRepository.existsByDocenteResponsableIdAndNombreIgnoreCaseAndSeccionIgnoreCase(docenteId, nombre, seccion)
                : aulaRepository.existsByDocenteResponsableIdAndNombreIgnoreCaseAndSeccionIgnoreCaseAndIdNot(docenteId, nombre, seccion, id);
        if (existe) throw new ReglaNegocioException("Ese nombre y sección ya están registrados para el docente seleccionado.");
    }

    private Aula buscar(Long id) {
        return aulaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No encontramos el aula solicitada."));
    }

    private Docente buscarDocente(Long id) {
        return docenteRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No encontramos al docente seleccionado."));
    }

    private AulaVistaDto aVista(Aula aula) {
        Docente docente = aula.getDocenteResponsable();
        return new AulaVistaDto(aula.getId(), aula.getNombre(), aula.getSeccion(), docente.getId(),
                docente.getNombres() + " " + docente.getApellidos(), estudianteRepository.countByAulaId(aula.getId()));
    }

    private EstudianteVistaDto estudianteVista(Estudiante estudiante) {
        Aula aula = estudiante.getAula();
        return new EstudianteVistaDto(estudiante.getId(), estudiante.getCodigoInterno(), estudiante.getNombres(),
                estudiante.getApellidos(), aula.getId(), aula.getNombre() + " · " + aula.getSeccion(),
                aula.getDocenteResponsable().getNombres() + " " + aula.getDocenteResponsable().getApellidos(), estudiante.isActivo());
    }

    private String limpiar(String valor) { return valor.trim(); }
}
