package com.petmin.learn.controller;

import com.petmin.learn.dto.PreguntaFormDto;
import com.petmin.learn.entity.NivelDificultad;
import com.petmin.learn.entity.OpcionPregunta;
import com.petmin.learn.exception.PreguntaInvalidaException;
import com.petmin.learn.exception.ReglaNegocioException;
import com.petmin.learn.service.PreguntaService;
import com.petmin.learn.service.TemaService;
import jakarta.validation.Valid;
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
@RequestMapping({"/admin/preguntas", "/preguntas"})
public class PreguntaController {

    private final PreguntaService preguntaService;
    private final TemaService temaService;
    @org.springframework.beans.factory.annotation.Autowired
    private com.petmin.learn.market.SubtemaRepository subtemas;
    @ModelAttribute("subtemas")
    public java.util.List<com.petmin.learn.market.Subtema> subtemas() { return subtemas.findAllByOrderByNombreAsc(); }

    public PreguntaController(PreguntaService preguntaService, TemaService temaService) {
        this.preguntaService = preguntaService;
        this.temaService = temaService;
    }

    @GetMapping
    public String mostrarListado(@RequestParam(required = false) Long temaId,
                                 @RequestParam(required = false) NivelDificultad dificultad,
                                 Model modelo) {
        modelo.addAttribute("preguntas", preguntaService.listarPreguntas(temaId, dificultad));
        modelo.addAttribute("temas", temaService.listarTemas());
        modelo.addAttribute("dificultades", NivelDificultad.values());
        modelo.addAttribute("temaSeleccionado", temaId);
        modelo.addAttribute("dificultadSeleccionada", dificultad);
        return "preguntas/listado";
    }

    @GetMapping("/nueva")
    public String mostrarFormularioNuevo(Model modelo) {
        modelo.addAttribute("pregunta", new PreguntaFormDto());
        prepararFormulario(modelo, "Crear pregunta", "/admin/preguntas/nueva");
        return "preguntas/formulario";
    }

    @PostMapping("/nueva")
    public String guardarPregunta(@Valid @ModelAttribute("pregunta") PreguntaFormDto formulario,
                                  BindingResult resultado, Model modelo,
                                  RedirectAttributes avisos) {
        if (!resultado.hasErrors()) {
            try {
                preguntaService.validarAlternativas(formulario);
            } catch (PreguntaInvalidaException excepcion) {
                resultado.reject("alternativas", excepcion.getMessage());
            }
        }
        if (resultado.hasErrors()) {
            prepararFormulario(modelo, "Crear pregunta", "/admin/preguntas/nueva");
            return "preguntas/formulario";
        }
        preguntaService.crearPregunta(formulario);
        avisos.addFlashAttribute("mensajeExito", "Pregunta creada y guardada en el banco.");
        return "redirect:/admin/preguntas";
    }

    @GetMapping("/{id}/editar")
    public String mostrarFormularioEditar(@PathVariable Long id, Model modelo) {
        modelo.addAttribute("pregunta", preguntaService.obtenerFormularioPorId(id));
        modelo.addAttribute("preguntaId", id);
        prepararFormulario(modelo, "Editar pregunta", "/admin/preguntas/" + id + "/editar");
        return "preguntas/formulario";
    }

    @PostMapping("/{id}/editar")
    public String actualizarPregunta(@PathVariable Long id,
                                     @Valid @ModelAttribute("pregunta") PreguntaFormDto formulario,
                                     BindingResult resultado, Model modelo,
                                     RedirectAttributes avisos) {
        if (!resultado.hasErrors()) {
            try {
                preguntaService.validarAlternativas(formulario);
            } catch (PreguntaInvalidaException excepcion) {
                resultado.reject("alternativas", excepcion.getMessage());
            }
        }
        if (resultado.hasErrors()) {
            modelo.addAttribute("preguntaId", id);
            prepararFormulario(modelo, "Editar pregunta", "/admin/preguntas/" + id + "/editar");
            return "preguntas/formulario";
        }
        preguntaService.actualizarPregunta(id, formulario);
        avisos.addFlashAttribute("mensajeExito", "Cambios guardados correctamente.");
        return "redirect:/admin/preguntas";
    }

    @PostMapping("/{id}/eliminar")
    public String eliminarPregunta(@PathVariable Long id, RedirectAttributes avisos) {
        try {
            preguntaService.eliminarPregunta(id);
            avisos.addFlashAttribute("mensajeExito", "Pregunta eliminada del banco.");
        } catch (ReglaNegocioException excepcion) {
            avisos.addFlashAttribute("mensajeError", excepcion.getMessage());
        }
        return "redirect:/admin/preguntas";
    }

    private void prepararFormulario(Model modelo, String titulo, String accion) {
        modelo.addAttribute("tituloFormulario", titulo);
        modelo.addAttribute("accionFormulario", accion);
        modelo.addAttribute("temas", temaService.listarTemas());
        modelo.addAttribute("dificultades", NivelDificultad.values());
        modelo.addAttribute("opciones", OpcionPregunta.values());
    }
}
