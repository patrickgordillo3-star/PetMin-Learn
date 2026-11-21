package com.petmin.learn.service;

import com.petmin.learn.dto.PreguntaFormDto;
import com.petmin.learn.dto.PreguntaVistaDto;
import com.petmin.learn.entity.NivelDificultad;
import java.util.List;

public interface PreguntaService {
    List<PreguntaVistaDto> listarPreguntas(Long temaId, NivelDificultad dificultad);
    PreguntaVistaDto obtenerPreguntaPorId(Long id);
    PreguntaFormDto obtenerFormularioPorId(Long id);
    PreguntaVistaDto crearPregunta(PreguntaFormDto formulario);
    PreguntaVistaDto actualizarPregunta(Long id, PreguntaFormDto formulario);
    void eliminarPregunta(Long id);
    void validarAlternativas(PreguntaFormDto formulario);
    long contarPreguntas();
    long contarPreguntasPendientes();
}
