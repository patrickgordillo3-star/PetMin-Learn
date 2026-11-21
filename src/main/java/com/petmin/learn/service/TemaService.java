package com.petmin.learn.service;

import com.petmin.learn.entity.Tema;
import java.util.List;

public interface TemaService {
    List<Tema> listarTemas();
    Tema obtenerTemaPorId(Long id);
}
