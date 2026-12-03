package com.petmin.learn.controller;

import com.petmin.learn.dto.AulaFormDto;
import com.petmin.learn.exception.ReglaNegocioException;
import com.petmin.learn.service.AulaService;
import com.petmin.learn.service.DocenteService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping({"/admin/aulas", "/aulas"})
public class AulaController {

    private final AulaService aulaService;
    private final DocenteService docenteService;

    public AulaController(AulaService aulaService, DocenteService docenteService) {
        this.aulaService = aulaService;
        this.docenteService = docenteService;
    }

    @GetMapping
    public String mostrarListado(Model modelo) {
        modelo.addAttribute("aulas", aulaService.listarAulas());
        return "aulas/listado";
    }

    @GetMapping("/nueva")
    public String mostrarFormularioNuevo(Model modelo) {
        modelo.addAttribute("aula", new AulaFormDto());
        prepararFormulario(modelo, "Crear aula", "/admin/aulas/nueva");
        return "aulas/formulario";
    }

    @PostMapping("/nueva")
    public String guardar(@Valid @ModelAttribute("aula") AulaFormDto formulario, BindingResult resultado,
                          Model modelo, RedirectAttributes avisos) {
        if (!resultado.hasErrors()) {
            try {
                aulaService.crearAula(formulario);
                avisos.addFlashAttribute("mensajeExito", "Aula creada correctamente.");
                return "redirect:/admin/aulas";
            } catch (ReglaNegocioException excepcion) {
                resultado.reject("regla", excepcion.getMessage());
            }
        }
        prepararFormulario(modelo, "Crear aula", "/admin/aulas/nueva");
        return "aulas/formulario";
    }

    @GetMapping("/{id}/editar")
    public String mostrarFormularioEditar(@PathVariable Long id, Model modelo) {
        modelo.addAttribute("aula", aulaService.obtenerAulaPorId(id));
        prepararFormulario(modelo, "Editar aula", "/admin/aulas/" + id + "/editar");
        return "aulas/formulario";
    }

    @PostMapping("/{id}/editar")
    public String actualizar(@PathVariable Long id, @Valid @ModelAttribute("aula") AulaFormDto formulario,
                             BindingResult resultado, Model modelo, RedirectAttributes avisos) {
        if (!resultado.hasErrors()) {
            try {
                aulaService.actualizarAula(id, formulario);
                avisos.addFlashAttribute("mensajeExito", "Aula actualizada correctamente.");
                return "redirect:/admin/aulas";
            } catch (ReglaNegocioException excepcion) {
                resultado.reject("regla", excepcion.getMessage());
            }
        }
        prepararFormulario(modelo, "Editar aula", "/admin/aulas/" + id + "/editar");
        return "aulas/formulario";
    }

    @GetMapping("/{id}")
    public String mostrarDetalle(@PathVariable Long id, Model modelo) {
        modelo.addAttribute("aula", aulaService.listarAulas().stream()
                .filter(aula -> aula.id().equals(id)).findFirst()
                .orElseThrow(() -> new com.petmin.learn.exception.RecursoNoEncontradoException("No encontramos el aula solicitada.")));
        modelo.addAttribute("estudiantes", aulaService.listarEstudiantesPorAula(id));
        return "aulas/detalle";
    }

    private void prepararFormulario(Model modelo, String titulo, String accion) {
        modelo.addAttribute("tituloFormulario", titulo);
        modelo.addAttribute("accionFormulario", accion);
        modelo.addAttribute("docentes", docenteService.listarDocentes());
    }
}
