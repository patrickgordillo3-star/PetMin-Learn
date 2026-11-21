package com.petmin.learn.service.impl;

import com.petmin.learn.dto.DocenteFormDto;
import com.petmin.learn.dto.DocenteVistaDto;
import com.petmin.learn.entity.Docente;
import com.petmin.learn.exception.ReglaNegocioException;
import com.petmin.learn.exception.RecursoNoEncontradoException;
import com.petmin.learn.repository.AulaRepository;
import com.petmin.learn.repository.DocenteRepository;
import com.petmin.learn.service.DocenteService;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class DocenteServiceImpl implements DocenteService {

    private final DocenteRepository docenteRepository;
    private final AulaRepository aulaRepository;

    public DocenteServiceImpl(DocenteRepository docenteRepository, AulaRepository aulaRepository) {
        this.docenteRepository = docenteRepository;
        this.aulaRepository = aulaRepository;
    }

    @Override
    public List<DocenteVistaDto> listarDocentes() {
        return docenteRepository.findAllByOrderByApellidosAscNombresAsc().stream().map(this::aVista).toList();
    }

    @Override
    public DocenteFormDto obtenerDocentePorId(Long id) {
        Docente docente = buscar(id);
        DocenteFormDto formulario = new DocenteFormDto();
        formulario.setNombres(docente.getNombres());
        formulario.setApellidos(docente.getApellidos());
        formulario.setCorreo(docente.getCorreo());
        return formulario;
    }

    @Override
    @Transactional
    public DocenteVistaDto crearDocente(DocenteFormDto formulario) {
        String correo = limpiar(formulario.getCorreo()).toLowerCase(Locale.ROOT);
        if (docenteRepository.existsByCorreoIgnoreCase(correo)) {
            throw new ReglaNegocioException("Ya existe un docente registrado con ese correo.");
        }
        return aVista(docenteRepository.save(new Docente(limpiar(formulario.getNombres()),
                limpiar(formulario.getApellidos()), correo)));
    }

    @Override
    @Transactional
    public DocenteVistaDto actualizarDocente(Long id, DocenteFormDto formulario) {
        Docente docente = buscar(id);
        String correo = limpiar(formulario.getCorreo()).toLowerCase(Locale.ROOT);
        if (docenteRepository.existsByCorreoIgnoreCaseAndIdNot(correo, id)) {
            throw new ReglaNegocioException("Ese correo ya está registrado por otro docente.");
        }
        docente.actualizar(limpiar(formulario.getNombres()), limpiar(formulario.getApellidos()), correo);
        return aVista(docenteRepository.save(docente));
    }

    private Docente buscar(Long id) {
        return docenteRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No encontramos al docente solicitado."));
    }

    private DocenteVistaDto aVista(Docente docente) {
        return new DocenteVistaDto(docente.getId(), docente.getNombres(), docente.getApellidos(),
                docente.getCorreo(), aulaRepository.countByDocenteResponsableId(docente.getId()));
    }

    private String limpiar(String valor) { return valor.trim(); }
}
