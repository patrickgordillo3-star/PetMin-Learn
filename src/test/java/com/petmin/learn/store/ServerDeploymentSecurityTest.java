package com.petmin.learn.store;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.http.MediaType;
import org.springframework.mock.env.MockEnvironment;
import static org.hamcrest.Matchers.endsWith;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:server-security;DB_CLOSE_DELAY=-1",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "petmin.store.demo-enabled=true"
})
@ActiveProfiles({"test", "server"})
@AutoConfigureMockMvc
class ServerDeploymentSecurityTest {
    private static final String PASSWORD = "only-for-automated-tests";
    @DynamicPropertySource
    static void admin(DynamicPropertyRegistry properties) {
        properties.add("petmin.admin.username", () -> "test-admin");
        properties.add("petmin.admin.password-hash", () -> new BCryptPasswordEncoder().encode(PASSWORD));
    }
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired AdminUserRepository admins;

    @Test void reverseProxyLoopbackCannotBypassAdministrativeAuthentication() throws Exception {
        for (String route : new String[]{"/admin", "/admin/paquetes", "/admin/preguntas", "/admin/docentes",
                "/admin/aulas", "/admin/estudiantes", "/admin/asignaciones", "/admin/contenido", "/paquetes"}) {
            mvc.perform(get(route).with(request -> {request.setRemoteAddr("127.0.0.1"); return request;}))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", endsWith("/admin/login")));
        }
    }
    @Test void shopAndCatalogRemainPublicButQuizRequiresFirebase() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk()).andExpect(view().name("store/shop"));
        mvc.perform(get("/tienda")).andExpect(status().isOk());
        mvc.perform(get("/api/v1/public/catalog")).andExpect(status().isOk());
        mvc.perform(get("/api/v1/mobile/quiz")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/mobile/quiz").with(httpBasic("test-admin", PASSWORD)))
            .andExpect(status().isUnauthorized());
    }
    @Test void adultAdministratorCanManageBankWithCorrectPassword() throws Exception {
        mvc.perform(get("/admin/paquetes").with(httpBasic("test-admin", PASSWORD)))
            .andExpect(status().isOk());
        mvc.perform(get("/paquetes").with(httpBasic("test-admin", "incorrect")))
            .andExpect(status().isUnauthorized());
    }
    @Test void publicDeploymentPreservesCsrfProtection() throws Exception {
        mvc.perform(post("/admin/paquetes").with(httpBasic("test-admin", PASSWORD)))
            .andExpect(status().isForbidden());
    }

    @Test void browserLoginCreatesAnAdminSessionAndLogoutInvalidatesIt() throws Exception {
        mvc.perform(get("/admin/login")).andExpect(view().name("admin/login"));
        mvc.perform(post("/admin/login").with(csrf()).param("username", "test-admin").param("password", "incorrect"))
            .andExpect(redirectedUrl("/admin/login?error"));
        var login = mvc.perform(post("/admin/login").with(csrf()).param("username", "test-admin").param("password", PASSWORD))
            .andExpect(redirectedUrl("/admin")).andReturn();
        var session = (MockHttpSession) login.getRequest().getSession(false);
        var panel = mvc.perform(get("/admin").session(session))
            .andExpect(status().isOk()).andExpect(view().name("inicio")).andReturn();
        mvc.perform(get("/api/v1/mobile/quiz").session(session)).andExpect(status().isUnauthorized());
        var csrf = (CsrfToken) panel.getRequest().getAttribute(CsrfToken.class.getName());
        mvc.perform(post("/admin/logout").session(session).param(csrf.getParameterName(), csrf.getToken()))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/admin/login?logout"));
        assertTrue(session.isInvalid());
    }

    @Test void bootstrapKeepsThePasswordAlreadyStoredInTheDatabase() {
        var saved = admins.findById("test-admin").orElseThrow();
        assertEquals("ADMIN", saved.role());
        assertTrue(new BCryptPasswordEncoder().matches(PASSWORD, saved.passwordHash()));
        var differentHash = new BCryptPasswordEncoder().encode("different-bootstrap-password");
        new AdminUserBootstrap(admins, "test-admin", differentHash, new MockEnvironment()).run(null);
        assertEquals(saved.passwordHash(), admins.findById("test-admin").orElseThrow().passwordHash());
    }

    @Test void adminApiUsesItsOwnSignedBearerToken() throws Exception {
        mvc.perform(get("/api/v1/admin/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/admin/me").with(httpBasic("test-admin", PASSWORD)))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/admin/auth/token").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"test-admin\",\"password\":\"incorrect\"}"))
                .andExpect(status().isUnauthorized());
        var response = mvc.perform(post("/api/v1/admin/auth/token").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(new AdminApiController.Credentials("test-admin", PASSWORD))))
                .andExpect(status().isOk()).andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.tokenType").value("Bearer")).andExpect(jsonPath("$.expiresIn").value(900))
                .andReturn();
        String token = json.readTree(response.getResponse().getContentAsString()).get("accessToken").asText();
        mvc.perform(get("/api/v1/admin/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.username").value("test-admin"))
                .andExpect(jsonPath("$.role").value("ADMIN"));
        mvc.perform(get("/api/v1/admin/paquetes").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        String tampered = token.substring(0, token.lastIndexOf('.') + 1) + "invalid-signature";
        mvc.perform(get("/api/v1/admin/me").header("Authorization", "Bearer " + tampered))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/mobile/quiz").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }
}
