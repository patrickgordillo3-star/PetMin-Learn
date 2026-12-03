package com.petmin.learn.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import static org.junit.jupiter.api.Assertions.*;

class WorkspaceNavigationAdviceTest {
    private final WorkspaceNavigationAdvice advice = new WorkspaceNavigationAdvice();
    @Test void nestedFormsKeepTheirSectionActive() {
        var request = new MockHttpServletRequest("GET", "/admin/preguntas/25/editar");
        assertEquals("preguntas", advice.workspace(request).section());
        assertEquals("Banco de preguntas", advice.workspace(request).label());
    }
    @Test void deploymentContextDoesNotChangeTheSelectedSection() {
        var request = new MockHttpServletRequest("GET", "/learn/admin/paquetes");
        request.setContextPath("/learn");
        assertEquals("paquetes", advice.workspace(request).section());
    }
    @Test void unknownAndLookalikeRoutesDoNotMarkASection() {
        assertEquals("other", advice.workspace(new MockHttpServletRequest("GET", "/preguntas-falsas")).section());
        assertEquals("other", advice.workspace(new MockHttpServletRequest("GET", "/")).section());
        assertEquals("inicio", advice.workspace(new MockHttpServletRequest("GET", "/admin")).section());
    }
}
