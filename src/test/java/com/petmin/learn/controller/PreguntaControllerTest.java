package com.petmin.learn.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;

import com.petmin.learn.service.PreguntaService;
import com.petmin.learn.service.TemaService;
import com.petmin.learn.store.AdminSecurityConfig;
import com.petmin.learn.store.AdminUserRepository;
import com.petmin.learn.store.StoreSecurityConfig;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(PreguntaController.class)
@Import({StoreSecurityConfig.class, AdminSecurityConfig.class})
@WithMockUser(roles = "ADMIN")
class PreguntaControllerTest {

    @Autowired private MockMvc mockMvc;
    @MockitoBean private PreguntaService preguntaService;
    @MockitoBean private TemaService temaService;
    @MockitoBean private AdminUserRepository adminUsers;
    @MockitoBean private com.petmin.learn.market.SubtemaRepository subtemas;

    @Test
    void mostrarListadoDevuelveVistaDelBanco() throws Exception {
        when(preguntaService.listarPreguntas(null, null)).thenReturn(List.of());
        when(temaService.listarTemas()).thenReturn(List.of());

        mockMvc.perform(get("/admin/preguntas"))
                .andExpect(status().isOk())
                .andExpect(view().name("preguntas/listado"))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("respuestaCorrecta"))));
    }
}
