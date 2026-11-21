package com.petmin.learn.dto;

public record EstudianteVistaDto(Long id, String codigoInterno, String nombres, String apellidos,
                                 Long aulaId, String aula, String docenteResponsable,
                                 boolean activo) {
    public String getNombreCompleto() { return nombres + " " + apellidos; }
}
