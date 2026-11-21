package com.petmin.learn.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class DocenteFormDto {
    @NotBlank(message = "Escribe los nombres.")
    @Size(max = 80, message = "Usa hasta 80 caracteres.")
    private String nombres;
    @NotBlank(message = "Escribe los apellidos.")
    @Size(max = 80, message = "Usa hasta 80 caracteres.")
    private String apellidos;
    @NotBlank(message = "Escribe un correo de contacto.")
    @Email(message = "Escribe un correo válido.")
    @Size(max = 160, message = "Usa hasta 160 caracteres.")
    private String correo;

    public String getNombres() { return nombres; }
    public void setNombres(String nombres) { this.nombres = nombres; }
    public String getApellidos() { return apellidos; }
    public void setApellidos(String apellidos) { this.apellidos = apellidos; }
    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }
}
