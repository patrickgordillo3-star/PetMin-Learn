package com.petmin.learn.controller;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import com.petmin.learn.entity.NivelDificultad;
import com.petmin.learn.repository.TemaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@WithMockUser(roles = "ADMIN")
class ModulosEducativosMvcTest {

    @Autowired private MockMvc mvc;
    @Autowired private TemaRepository temaRepository;

    @Test
    void muestraLasPantallasDeLosModulosEnEspanol() throws Exception {
        mvc.perform(get("/docentes")).andExpect(status().isOk()).andExpect(view().name("docentes/listado"));
        mvc.perform(get("/docentes/nuevo")).andExpect(status().isOk()).andExpect(content().string(containsString("Registrar docente")));
        mvc.perform(get("/aulas")).andExpect(status().isOk()).andExpect(view().name("aulas/listado"));
        mvc.perform(get("/aulas/nueva")).andExpect(status().isOk()).andExpect(content().string(containsString("Docente responsable")));
        mvc.perform(get("/estudiantes")).andExpect(status().isOk()).andExpect(view().name("estudiantes/listado"));
        mvc.perform(get("/estudiantes/nuevo")).andExpect(status().isOk()).andExpect(content().string(containsString("Código interno")));
        mvc.perform(get("/asignaciones")).andExpect(status().isOk()).andExpect(view().name("asignaciones/listado"));
        mvc.perform(get("/asignaciones/nueva")).andExpect(status().isOk()).andExpect(content().string(containsString("Nueva asignación")));
    }

    @Test
    void creaAsignacionPendienteConPreguntaAprobadaDelBanco() throws Exception {
        var tema = temaRepository.findAll().stream().filter(t -> t.getNombre().equals("Saludos")).findFirst().orElseThrow();
        mvc.perform(withCsrfPost("/docentes/nuevo")
                        .param("nombres", "Docente")
                        .param("apellidos", "Demostración")
                        .param("correo", "docente.demo@ejemplo.test"))
                .andExpect(status().is3xxRedirection());
        mvc.perform(withCsrfPost("/aulas/nueva")
                        .param("nombre", "Aula de prueba")
                        .param("seccion", "A")
                        .param("docenteId", "1"))
                .andExpect(status().is3xxRedirection());
        mvc.perform(withCsrfPost("/estudiantes/nuevo")
                        .param("codigoInterno", "EST-DEMO-1")
                        .param("nombres", "Alex")
                        .param("apellidos", "Prueba")
                        .param("aulaId", "1")
                        .param("activo", "true"))
                .andExpect(status().is3xxRedirection());

        var resultadoAsignacion = mvc.perform(withCsrfPost("/asignaciones")
                        .param("aulaId", "1")
                        .param("estudianteId", "1")
                        .param("temaId", tema.getId().toString())
                        .param("dificultad", NivelDificultad.FACIL.name())
                        .param("cantidadPreguntas", "1")
                        .param("modoSeleccion", "AUTOMATICA"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("/admin/asignaciones/*"))
                .andReturn();
        String urlDetalle = resultadoAsignacion.getResponse().getRedirectedUrl();

        mvc.perform(get("/aulas"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Docente Demostración")));
        mvc.perform(get("/aulas/1"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Aula de prueba")));
        mvc.perform(get("/estudiantes/1"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Alex Prueba")));
        mvc.perform(get(urlDetalle))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Elige la respuesta correcta")))
                .andExpect(content().string(containsString("PENDIENTE")));

        mvc.perform(get("/asignaciones"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("PENDIENTE")));
        mvc.perform(get("/asignaciones/nueva").param("temaId", tema.getId().toString())
                        .param("dificultad", NivelDificultad.FACIL.name()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("¿Cómo se dice «hola» en inglés?")))
                .andExpect(content().string(containsString("Elige la respuesta correcta")));
    }

 private static org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder withCsrfPost(String path,Object... args){return post(path,args).with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf());}
}
