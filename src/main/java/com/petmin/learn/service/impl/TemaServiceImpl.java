package com.petmin.learn.service.impl;

import com.petmin.learn.entity.Tema;
import com.petmin.learn.exception.RecursoNoEncontradoException;
import com.petmin.learn.repository.TemaRepository;
import com.petmin.learn.service.TemaService;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class TemaServiceImpl implements TemaService {

    private static final List<String> SECUENCIA_APRENDIZAJE = List.of(
            "Saludos", "Colores", "Números", "Animales", "Familia", "Objetos escolares",
            "Verbos básicos", "Oraciones sencillas");

    private final TemaRepository temaRepository;

    public TemaServiceImpl(TemaRepository temaRepository) {
        this.temaRepository = temaRepository;
    }

    @Override
    public List<Tema> listarTemas() {
        Map<String, Integer> prioridad = java.util.stream.IntStream.range(0, SECUENCIA_APRENDIZAJE.size())
                .boxed().collect(Collectors.toMap(SECUENCIA_APRENDIZAJE::get, Function.identity()));
        return temaRepository.findAllByOrderByNombreAsc().stream()
                .sorted(java.util.Comparator.comparingInt(tema -> prioridad.getOrDefault(
                        tema.getNombre(), Integer.MAX_VALUE)))
                .toList();
    }

    @Override
    public Tema obtenerTemaPorId(Long id) {
        return temaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No encontramos el tema solicitado."));
    }
}
