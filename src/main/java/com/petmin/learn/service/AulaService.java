package com.petmin.learn.service;

import com.petmin.learn.dto.AulaFormDto;
import com.petmin.learn.dto.AulaVistaDto;
import com.petmin.learn.dto.EstudianteVistaDto;
import java.util.List;

public interface AulaService {
    List<AulaVistaDto> listarAulas();
    AulaFormDto obtenerAulaPorId(Long id);
    AulaVistaDto crearAula(AulaFormDto formulario);
    AulaVistaDto actualizarAula(Long id, AulaFormDto formulario);
    List<EstudianteVistaDto> listarEstudiantesPorAula(Long aulaId);
}
