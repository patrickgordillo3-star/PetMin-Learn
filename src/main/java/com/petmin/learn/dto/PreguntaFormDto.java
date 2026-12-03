package com.petmin.learn.dto;

import com.petmin.learn.entity.NivelDificultad;
import com.petmin.learn.entity.OpcionPregunta;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class PreguntaFormDto {

    @NotNull(message = "Selecciona un tema.")
    private Long temaId;
    private Long subtemaId;
    public Long getSubtemaId() { return subtemaId; }
    public void setSubtemaId(Long value) { subtemaId = value; }

    @NotBlank(message = "Escribe el enunciado.")
    @Size(max = 500, message = "El enunciado no puede superar 500 caracteres.")
    private String enunciado;

    @NotBlank(message = "Completa la alternativa A.")
    @Size(max = 250, message = "Cada alternativa admite hasta 250 caracteres.")
    private String alternativaA;

    @NotBlank(message = "Completa la alternativa B.")
    @Size(max = 250, message = "Cada alternativa admite hasta 250 caracteres.")
    private String alternativaB;

    @NotBlank(message = "Completa la alternativa C.")
    @Size(max = 250, message = "Cada alternativa admite hasta 250 caracteres.")
    private String alternativaC;

    @NotBlank(message = "Completa la alternativa D.")
    @Size(max = 250, message = "Cada alternativa admite hasta 250 caracteres.")
    private String alternativaD;

    @NotNull(message = "Selecciona cuál alternativa es correcta.")
    private OpcionPregunta respuestaCorrecta;

    @NotBlank(message = "Escribe una explicación breve.")
    @Size(max = 1000, message = "La explicación no puede superar 1000 caracteres.")
    private String explicacion;

    @NotNull(message = "Selecciona una dificultad.")
    private NivelDificultad dificultad;

    public Long getTemaId() { return temaId; }
    public void setTemaId(Long temaId) { this.temaId = temaId; }
    public String getEnunciado() { return enunciado; }
    public void setEnunciado(String enunciado) { this.enunciado = enunciado; }
    public String getAlternativaA() { return alternativaA; }
    public void setAlternativaA(String alternativaA) { this.alternativaA = alternativaA; }
    public String getAlternativaB() { return alternativaB; }
    public void setAlternativaB(String alternativaB) { this.alternativaB = alternativaB; }
    public String getAlternativaC() { return alternativaC; }
    public void setAlternativaC(String alternativaC) { this.alternativaC = alternativaC; }
    public String getAlternativaD() { return alternativaD; }
    public void setAlternativaD(String alternativaD) { this.alternativaD = alternativaD; }
    public OpcionPregunta getRespuestaCorrecta() { return respuestaCorrecta; }
    public void setRespuestaCorrecta(OpcionPregunta respuestaCorrecta) { this.respuestaCorrecta = respuestaCorrecta; }
    public String getExplicacion() { return explicacion; }
    public void setExplicacion(String explicacion) { this.explicacion = explicacion; }
    public NivelDificultad getDificultad() { return dificultad; }
    public void setDificultad(NivelDificultad dificultad) { this.dificultad = dificultad; }
}
