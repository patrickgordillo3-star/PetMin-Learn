package com.petmin.learn.dto;

import com.petmin.learn.entity.ModoSeleccionPreguntas;
import com.petmin.learn.entity.NivelDificultad;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.util.ArrayList;
import java.util.List;

public class AsignacionRefuerzoFormDto {
    @NotNull(message = "Selecciona un aula.")
    private Long aulaId;
    @NotNull(message = "Selecciona un estudiante.")
    private Long estudianteId;
    @NotNull(message = "Selecciona un tema.")
    private Long temaId;
    @NotNull(message = "Selecciona una dificultad.")
    private NivelDificultad dificultad;
    @NotNull(message = "Indica cuántas preguntas asignar.")
    @Min(value = 1, message = "La asignación debe incluir al menos una pregunta.")
    @Max(value = 40, message = "La cantidad no puede superar las 40 preguntas iniciales del banco.")
    private Integer cantidadPreguntas;
    @NotNull(message = "Selecciona un modo de selección.")
    private ModoSeleccionPreguntas modoSeleccion = ModoSeleccionPreguntas.AUTOMATICA;
    private List<Long> preguntasSeleccionadas = new ArrayList<>();

    public Long getAulaId() { return aulaId; }
    public void setAulaId(Long aulaId) { this.aulaId = aulaId; }
    public Long getEstudianteId() { return estudianteId; }
    public void setEstudianteId(Long estudianteId) { this.estudianteId = estudianteId; }
    public Long getTemaId() { return temaId; }
    public void setTemaId(Long temaId) { this.temaId = temaId; }
    public NivelDificultad getDificultad() { return dificultad; }
    public void setDificultad(NivelDificultad dificultad) { this.dificultad = dificultad; }
    public Integer getCantidadPreguntas() { return cantidadPreguntas; }
    public void setCantidadPreguntas(Integer cantidadPreguntas) { this.cantidadPreguntas = cantidadPreguntas; }
    public ModoSeleccionPreguntas getModoSeleccion() { return modoSeleccion; }
    public void setModoSeleccion(ModoSeleccionPreguntas modoSeleccion) { this.modoSeleccion = modoSeleccion; }
    public List<Long> getPreguntasSeleccionadas() { return preguntasSeleccionadas; }
    public void setPreguntasSeleccionadas(List<Long> preguntasSeleccionadas) { this.preguntasSeleccionadas = preguntasSeleccionadas; }
}
