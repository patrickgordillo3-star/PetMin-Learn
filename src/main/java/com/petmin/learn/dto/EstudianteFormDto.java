package com.petmin.learn.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class EstudianteFormDto {
    @NotBlank(message = "Escribe el código interno.")
    @Pattern(regexp = "[A-Za-z0-9-]{2,30}", message = "Usa 2–30 letras, números o guiones.")
    private String codigoInterno;
    @NotBlank(message = "Escribe los nombres.")
    @Size(max = 80, message = "Usa hasta 80 caracteres.")
    private String nombres;
    @NotBlank(message = "Escribe los apellidos.")
    @Size(max = 80, message = "Usa hasta 80 caracteres.")
    private String apellidos;
    @NotNull(message = "Selecciona un aula.")
    private Long aulaId;
    private boolean activo = true;

    public String getCodigoInterno() { return codigoInterno; }
    public void setCodigoInterno(String codigoInterno) { this.codigoInterno = codigoInterno; }
    public String getNombres() { return nombres; }
    public void setNombres(String nombres) { this.nombres = nombres; }
    public String getApellidos() { return apellidos; }
    public void setApellidos(String apellidos) { this.apellidos = apellidos; }
    public Long getAulaId() { return aulaId; }
    public void setAulaId(Long aulaId) { this.aulaId = aulaId; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
}
