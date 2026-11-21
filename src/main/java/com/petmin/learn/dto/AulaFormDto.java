package com.petmin.learn.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class AulaFormDto {
    @NotBlank(message = "Escribe el nombre del aula.")
    @Size(max = 80, message = "Usa hasta 80 caracteres.")
    private String nombre;
    @NotBlank(message = "Escribe la sección.")
    @Size(max = 30, message = "Usa hasta 30 caracteres.")
    private String seccion;
    @NotNull(message = "Selecciona al docente responsable.")
    private Long docenteId;

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getSeccion() { return seccion; }
    public void setSeccion(String seccion) { this.seccion = seccion; }
    public Long getDocenteId() { return docenteId; }
    public void setDocenteId(Long docenteId) { this.docenteId = docenteId; }
}
