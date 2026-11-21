package com.petmin.learn.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "asignaciones_refuerzo", indexes = {
        @Index(name = "ix_asignacion_estudiante_fecha", columnList = "estudiante_id, fecha_creacion"),
        @Index(name = "ix_asignacion_docente", columnList = "docente_id"),
        @Index(name = "ix_asignacion_estado", columnList = "estado")
})
public class AsignacionRefuerzo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "estudiante_id", nullable = false)
    private Estudiante estudiante;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tema_id", nullable = false)
    private Tema tema;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private NivelDificultad dificultad;

    @Column(name = "cantidad_preguntas", nullable = false)
    private int cantidadPreguntas;

    @Column(name = "fecha_creacion", nullable = false)
    private Instant fechaCreacion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoAsignacion estado;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "docente_id", nullable = false)
    private Docente docenteResponsable;

    protected AsignacionRefuerzo() {
    }

    public AsignacionRefuerzo(Estudiante estudiante, Tema tema, NivelDificultad dificultad,
                              int cantidadPreguntas, Instant fechaCreacion,
                              Docente docenteResponsable) {
        this.estudiante = estudiante;
        this.tema = tema;
        this.dificultad = dificultad;
        this.cantidadPreguntas = cantidadPreguntas;
        this.fechaCreacion = fechaCreacion;
        this.estado = EstadoAsignacion.PENDIENTE;
        this.docenteResponsable = docenteResponsable;
    }

    public Long getId() { return id; }
    public Estudiante getEstudiante() { return estudiante; }
    public Tema getTema() { return tema; }
    public NivelDificultad getDificultad() { return dificultad; }
    public int getCantidadPreguntas() { return cantidadPreguntas; }
    public Instant getFechaCreacion() { return fechaCreacion; }
    public EstadoAsignacion getEstado() { return estado; }
    public Docente getDocenteResponsable() { return docenteResponsable; }
}
