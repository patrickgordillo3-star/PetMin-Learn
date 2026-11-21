package com.petmin.learn.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "preguntas_asignadas",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_asignacion_pregunta", columnNames = {"asignacion_id", "pregunta_id"}),
                @UniqueConstraint(name = "uk_asignacion_orden", columnNames = {"asignacion_id", "orden_presentacion"})
        },
        indexes = @Index(name = "ix_pregunta_asignada_pregunta", columnList = "pregunta_id"))
public class PreguntaAsignada {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "asignacion_id", nullable = false)
    private AsignacionRefuerzo asignacion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pregunta_id", nullable = false)
    private Pregunta pregunta;

    private int ordenPresentacion;

    protected PreguntaAsignada() {
    }

    public PreguntaAsignada(AsignacionRefuerzo asignacion, Pregunta pregunta, int ordenPresentacion) {
        this.asignacion = asignacion;
        this.pregunta = pregunta;
        this.ordenPresentacion = ordenPresentacion;
    }

    public Long getId() { return id; }
    public AsignacionRefuerzo getAsignacion() { return asignacion; }
    public Pregunta getPregunta() { return pregunta; }
    public int getOrdenPresentacion() { return ordenPresentacion; }
}
