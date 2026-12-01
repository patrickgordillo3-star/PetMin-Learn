package com.petmin.learn.store;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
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

    @Test void reverseProxyLoopbackCannotBypassAdministrativeAuthentication() throws Exception {
        for (String route : new String[]{"/", "/paquetes", "/preguntas", "/estudiantes", "/asignaciones"}) {
            mvc.perform(get(route).with(request -> {request.setRemoteAddr("127.0.0.1"); return request;}))
                .andExpect(status().isUnauthorized());
        }
    }
    @Test void shopAndCatalogRemainPublicButQuizRequiresFirebase() throws Exception {
        mvc.perform(get("/tienda")).andExpect(status().isOk());
        mvc.perform(get("/api/v1/public/catalog")).andExpect(status().isOk());
        mvc.perform(get("/api/v1/mobile/quiz")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/mobile/quiz").with(httpBasic("test-admin", PASSWORD)))
            .andExpect(status().isUnauthorized());
    }
    @Test void adultAdministratorCanManageBankWithCorrectPassword() throws Exception {
        mvc.perform(get("/paquetes").with(httpBasic("test-admin", PASSWORD)))
            .andExpect(status().isOk());
        mvc.perform(get("/paquetes").with(httpBasic("test-admin", "incorrect")))
            .andExpect(status().isUnauthorized());
    }
    @Test void publicDeploymentPreservesCsrfProtection() throws Exception {
        mvc.perform(post("/paquetes").with(httpBasic("test-admin", PASSWORD)))
            .andExpect(status().isForbidden());
    }
}
