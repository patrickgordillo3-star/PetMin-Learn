package com.petmin.learn.config;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class WorkspaceNavigationAdvice {
    public record Navigation(String section, String label) {}

    @ModelAttribute("workspace")
    public Navigation workspace(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        if (path.equals("/admin") || path.equals("/admin/")) return new Navigation("inicio", "Inicio");
        if (path.startsWith("/admin/")) path = path.substring("/admin".length());
        String[][] sections = {{"contenido", "Cursos y temas"}, {"preguntas", "Banco de preguntas"}, {"paquetes", "Paquetes"}, {"ordenes", "Órdenes"},
            {"docentes", "Docentes"}, {"aulas", "Aulas"}, {"estudiantes", "Estudiantes"},
            {"asignaciones", "Asignaciones"}};
        for (String[] section : sections) {
            if (path.equals("/" + section[0]) || path.startsWith("/" + section[0] + "/"))
                return new Navigation(section[0], section[1]);
        }
        return new Navigation("other", "Administración");
    }
}
