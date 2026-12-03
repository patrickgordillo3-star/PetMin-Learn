package com.petmin.learn.controller;

import com.petmin.learn.dto.EstudianteFormDto;
import com.petmin.learn.exception.ReglaNegocioException;
import com.petmin.learn.service.AulaService;
import com.petmin.learn.service.EstudianteService;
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
@RequestMapping({"/admin/estudiantes", "/estudiantes"})
public class EstudianteController {

    private final EstudianteService estudianteService;
    private final AulaService aulaService;

    public EstudianteController(EstudianteService estudianteService, AulaService aulaService) {
        this.estudianteService = estudianteService;
        this.aulaService = aulaService;
    }

    @GetMapping
    public String mostrarListado(@RequestParam(required = false) Long aulaId,
                                 @RequestParam(required = false) String buscar, Model modelo) {
        modelo.addAttribute("estudiantes", estudianteService.listarEstudiantes(aulaId, buscar));
        modelo.addAttribute("aulas", aulaService.listarAulas());
        modelo.addAttribute("aulaSeleccionada", aulaId);
        modelo.addAttribute("busqueda", buscar);
        return "estudiantes/listado";
    }

    @GetMapping("/nuevo")
    public String mostrarFormularioNuevo(Model modelo) {
        modelo.addAttribute("estudiante", new EstudianteFormDto());
        prepararFormulario(modelo, "Registrar estudiante", "/admin/estudiantes/nuevo");
        return "estudiantes/formulario";
    }

    @PostMapping("/nuevo")
    public String guardar(@Valid @ModelAttribute("estudiante") EstudianteFormDto formulario,
                          BindingResult resultado, Model modelo, RedirectAttributes avisos) {
        if (!resultado.hasErrors()) {
            try {
                estudianteService.crearEstudiante(formulario);
                avisos.addFlashAttribute("mensajeExito", "Estudiante registrado correctamente.");
                return "redirect:/admin/estudiantes";
            } catch (ReglaNegocioException excepcion) {
                resultado.reject("regla", excepcion.getMessage());
            }
        }
        prepararFormulario(modelo, "Registrar estudiante", "/admin/estudiantes/nuevo");
        return "estudiantes/formulario";
    }

    @GetMapping("/{id}/editar")
    public String mostrarFormularioEditar(@PathVariable Long id, Model modelo) {
        modelo.addAttribute("estudiante", estudianteService.obtenerEstudiantePorId(id));
        prepararFormulario(modelo, "Editar estudiante", "/admin/estudiantes/" + id + "/editar");
        return "estudiantes/formulario";
    }

    @PostMapping("/{id}/editar")
    public String actualizar(@PathVariable Long id,
                             @Valid @ModelAttribute("estudiante") EstudianteFormDto formulario,
                             BindingResult resultado, Model modelo, RedirectAttributes avisos) {
        if (!resultado.hasErrors()) {
            try {
                estudianteService.actualizarEstudiante(id, formulario);
                avisos.addFlashAttribute("mensajeExito", "Datos del estudiante actualizados.");
                return "redirect:/admin/estudiantes";
            } catch (ReglaNegocioException excepcion) {
                resultado.reject("regla", excepcion.getMessage());
            }
        }
        prepararFormulario(modelo, "Editar estudiante", "/admin/estudiantes/" + id + "/editar");
        return "estudiantes/formulario";
    }

    @GetMapping("/{id}")
    public String mostrarPerfil(@PathVariable Long id, Model modelo) {
        modelo.addAttribute("estudiante", estudianteService.listarEstudiantes(null, null).stream()
                .filter(estudiante -> estudiante.id().equals(id)).findFirst()
                .orElseThrow(() -> new com.petmin.learn.exception.RecursoNoEncontradoException("No encontramos al estudiante solicitado.")));
        modelo.addAttribute("asignaciones", estudianteService.obtenerAsignacionesDelEstudiante(id));
        return "estudiantes/perfil";
    }

    private void prepararFormulario(Model modelo, String titulo, String accion) {
        modelo.addAttribute("tituloFormulario", titulo);
        modelo.addAttribute("accionFormulario", accion);
        modelo.addAttribute("aulas", aulaService.listarAulas());
    }
}
