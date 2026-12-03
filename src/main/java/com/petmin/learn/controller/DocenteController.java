package com.petmin.learn.controller;

import com.petmin.learn.dto.DocenteFormDto;
import com.petmin.learn.exception.ReglaNegocioException;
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
@RequestMapping({"/admin/docentes", "/docentes"})
public class DocenteController {

    private final DocenteService docenteService;

    public DocenteController(DocenteService docenteService) {
        this.docenteService = docenteService;
    }

    @GetMapping
    public String mostrarListado(Model modelo) {
        modelo.addAttribute("docentes", docenteService.listarDocentes());
        return "docentes/listado";
    }

    @GetMapping("/nuevo")
    public String mostrarFormularioNuevo(Model modelo) {
        modelo.addAttribute("docente", new DocenteFormDto());
        prepararFormulario(modelo, "Registrar docente", "/admin/docentes/nuevo");
        return "docentes/formulario";
    }

    @PostMapping("/nuevo")
    public String guardar(@Valid @ModelAttribute("docente") DocenteFormDto formulario,
                          BindingResult resultado, Model modelo, RedirectAttributes avisos) {
        if (!resultado.hasErrors()) {
            try {
                docenteService.crearDocente(formulario);
                avisos.addFlashAttribute("mensajeExito", "Docente registrado correctamente.");
                return "redirect:/admin/docentes";
            } catch (ReglaNegocioException excepcion) {
                resultado.reject("regla", excepcion.getMessage());
            }
        }
        prepararFormulario(modelo, "Registrar docente", "/admin/docentes/nuevo");
        return "docentes/formulario";
    }

    @GetMapping("/{id}/editar")
    public String mostrarFormularioEditar(@PathVariable Long id, Model modelo) {
        modelo.addAttribute("docente", docenteService.obtenerDocentePorId(id));
        prepararFormulario(modelo, "Editar docente", "/admin/docentes/" + id + "/editar");
        return "docentes/formulario";
    }

    @PostMapping("/{id}/editar")
    public String actualizar(@PathVariable Long id, @Valid @ModelAttribute("docente") DocenteFormDto formulario,
                             BindingResult resultado, Model modelo, RedirectAttributes avisos) {
        if (!resultado.hasErrors()) {
            try {
                docenteService.actualizarDocente(id, formulario);
                avisos.addFlashAttribute("mensajeExito", "Datos del docente actualizados.");
                return "redirect:/admin/docentes";
            } catch (ReglaNegocioException excepcion) {
                resultado.reject("regla", excepcion.getMessage());
            }
        }
        prepararFormulario(modelo, "Editar docente", "/admin/docentes/" + id + "/editar");
        return "docentes/formulario";
    }

    private void prepararFormulario(Model modelo, String titulo, String accion) {
        modelo.addAttribute("tituloFormulario", titulo);
        modelo.addAttribute("accionFormulario", accion);
    }
}
