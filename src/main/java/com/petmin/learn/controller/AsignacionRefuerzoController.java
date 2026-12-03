package com.petmin.learn.controller;

import com.petmin.learn.dto.AsignacionRefuerzoFormDto;
import com.petmin.learn.entity.ModoSeleccionPreguntas;
import com.petmin.learn.entity.NivelDificultad;
import com.petmin.learn.exception.ReglaNegocioException;
import com.petmin.learn.service.AsignacionRefuerzoService;
import com.petmin.learn.service.AulaService;
import com.petmin.learn.service.EstudianteService;
import com.petmin.learn.service.TemaService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping({"/admin/asignaciones", "/asignaciones"})
public class AsignacionRefuerzoController {

    private final AsignacionRefuerzoService asignacionService;
    private final AulaService aulaService;
    private final EstudianteService estudianteService;
    private final TemaService temaService;

    public AsignacionRefuerzoController(AsignacionRefuerzoService asignacionService, AulaService aulaService,
                                       EstudianteService estudianteService, TemaService temaService) {
        this.asignacionService = asignacionService;
        this.aulaService = aulaService;
        this.estudianteService = estudianteService;
        this.temaService = temaService;
    }

    @GetMapping
    public String mostrarListado(@RequestParam(required = false) Long aulaId,
                                 @RequestParam(required = false) Long estudianteId, Model modelo) {
        modelo.addAttribute("asignaciones", asignacionService.listarAsignaciones(aulaId, estudianteId));
        modelo.addAttribute("aulas", aulaService.listarAulas());
        modelo.addAttribute("estudiantes", estudianteService.listarEstudiantes(aulaId, null));
        modelo.addAttribute("aulaSeleccionada", aulaId);
        modelo.addAttribute("estudianteSeleccionado", estudianteId);
        return "asignaciones/listado";
    }

    @GetMapping("/nueva")
    public String mostrarFormularioNuevo(@RequestParam(required = false) Long temaId,
                                         @RequestParam(required = false) NivelDificultad dificultad,
                                         Model modelo) {
        AsignacionRefuerzoFormDto formulario = new AsignacionRefuerzoFormDto();
        formulario.setTemaId(temaId);
        formulario.setDificultad(dificultad);
        modelo.addAttribute("asignacion", formulario);
        prepararFormulario(modelo, asignacionService.listarPreguntasDisponibles(temaId, dificultad), null);
        return "asignaciones/formulario";
    }

    @PostMapping
    public String crear(@Valid @ModelAttribute("asignacion") AsignacionRefuerzoFormDto formulario,
                        BindingResult resultado, Model modelo, RedirectAttributes avisos) {
        if (!resultado.hasErrors()) {
            try {
                asignacionService.validarPreguntasSeleccionadas(formulario);
                var creada = asignacionService.crearAsignacion(formulario);
                avisos.addFlashAttribute("mensajeExito", "Asignación creada. Quedó pendiente y contiene "
                        + creada.preguntas().size() + " preguntas.");
                return "redirect:/admin/asignaciones/" + creada.asignacion().id();
            } catch (ReglaNegocioException excepcion) {
                resultado.reject("regla", excepcion.getMessage());
            }
        }
        prepararFormulario(modelo, formulario.getTemaId() == null || formulario.getDificultad() == null
                ? List.of() : asignacionService.listarPreguntasDisponibles(formulario.getTemaId(), formulario.getDificultad()),
                formulario.getAulaId());
        return "asignaciones/formulario";
    }

    @GetMapping("/{id}")
    public String mostrarDetalle(@PathVariable Long id, Model modelo) {
        modelo.addAttribute("detalle", asignacionService.obtenerDetalleAsignacion(id));
        return "asignaciones/detalle";
    }

    private void prepararFormulario(Model modelo, java.util.List<com.petmin.learn.dto.PreguntaSeleccionDto> preguntas,
                                    Long aulaId) {
        modelo.addAttribute("aulas", aulaService.listarAulas());
        modelo.addAttribute("estudiantes", estudianteService.listarEstudiantes(null, null));
        modelo.addAttribute("temas", temaService.listarTemas());
        modelo.addAttribute("dificultades", NivelDificultad.values());
        modelo.addAttribute("modos", ModoSeleccionPreguntas.values());
        modelo.addAttribute("preguntas", preguntas);
        modelo.addAttribute("aulaInicial", aulaId);
    }
}
