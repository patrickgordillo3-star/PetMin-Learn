package com.petmin.learn.service;

import com.petmin.learn.dto.DocenteFormDto;
import com.petmin.learn.dto.DocenteVistaDto;
import java.util.List;

public interface DocenteService {
    List<DocenteVistaDto> listarDocentes();
    DocenteFormDto obtenerDocentePorId(Long id);
    DocenteVistaDto crearDocente(DocenteFormDto formulario);
    DocenteVistaDto actualizarDocente(Long id, DocenteFormDto formulario);
}
