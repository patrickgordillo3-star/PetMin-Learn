package com.petmin.learn.controller;

import com.petmin.learn.entity.NivelDificultad;
import com.petmin.learn.repository.PreguntaRepository;
import com.petmin.learn.service.PreguntaService;
import com.petmin.learn.service.TemaService;
import com.petmin.learn.store.StoreAdminMetrics;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class InicioController {

    private final PreguntaService preguntaService;
    private final TemaService temaService;
    private final PreguntaRepository preguntaRepository;
    private final StoreAdminMetrics storeMetrics;

    public InicioController(PreguntaService preguntaService, TemaService temaService,
                            PreguntaRepository preguntaRepository, StoreAdminMetrics storeMetrics) {
        this.preguntaService = preguntaService;
        this.temaService = temaService;
        this.preguntaRepository = preguntaRepository;
        this.storeMetrics = storeMetrics;
    }

    @GetMapping({"/admin", "/admin/"})
    public String mostrarInicio(Model modelo) {
        modelo.addAttribute("totalPreguntas", preguntaService.contarPreguntas());
        modelo.addAttribute("preguntasFaciles", preguntaRepository.countByDificultad(NivelDificultad.FACIL));
        modelo.addAttribute("preguntasPendientes", preguntaService.contarPreguntasPendientes());
        modelo.addAttribute("temas", temaService.listarTemas());
        modelo.addAttribute("tiendaMetricas", storeMetrics.snapshot());
        return "inicio";
    }

    @GetMapping("/admin/login")
    public String login() {
        return "admin/login";
    }
}
