package com.petmin.learn.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "preguntas")
public class Pregunta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tema_id", nullable = false)
    private Tema tema;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subtema_id")
    private com.petmin.learn.market.Subtema subtema;
    public com.petmin.learn.market.Subtema getSubtema() { return subtema; }
    public void asignarSubtema(com.petmin.learn.market.Subtema value) {
        if (value != null && !value.getTema().getId().equals(tema.getId()))
            throw new IllegalArgumentException("El subtema debe pertenecer al tema de la pregunta.");
        subtema = value;
    }

    @Column(nullable = false, length = 500)
    private String enunciado;

    @Column(name = "alternativa_a", nullable = false, length = 250)
    private String alternativaA;

    @Column(name = "alternativa_b", nullable = false, length = 250)
    private String alternativaB;

    @Column(name = "alternativa_c", nullable = false, length = 250)
    private String alternativaC;

    @Column(name = "alternativa_d", nullable = false, length = 250)
    private String alternativaD;

    @Enumerated(EnumType.STRING)
    @Column(name = "respuesta_correcta", nullable = false, length = 1)
    private OpcionPregunta respuestaCorrecta;

    @Column(nullable = false, length = 1000)
    private String explicacion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private NivelDificultad dificultad;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrigenPregunta origen;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoPregunta estado;

    protected Pregunta() {
    }

    public Pregunta(Tema tema, String enunciado, String alternativaA, String alternativaB,
                    String alternativaC, String alternativaD, OpcionPregunta respuestaCorrecta,
                    String explicacion, NivelDificultad dificultad, OrigenPregunta origen,
                    EstadoPregunta estado) {
        this.tema = tema;
        this.enunciado = enunciado;
        this.alternativaA = alternativaA;
        this.alternativaB = alternativaB;
        this.alternativaC = alternativaC;
        this.alternativaD = alternativaD;
        this.respuestaCorrecta = respuestaCorrecta;
        this.explicacion = explicacion;
        this.dificultad = dificultad;
        this.origen = origen;
        this.estado = estado;
    }

    public void actualizar(Tema tema, String enunciado, String alternativaA, String alternativaB,
                           String alternativaC, String alternativaD, OpcionPregunta respuestaCorrecta,
                           String explicacion, NivelDificultad dificultad) {
        this.tema = tema;
        this.enunciado = enunciado;
        this.alternativaA = alternativaA;
        this.alternativaB = alternativaB;
        this.alternativaC = alternativaC;
        this.alternativaD = alternativaD;
        this.respuestaCorrecta = respuestaCorrecta;
        this.explicacion = explicacion;
        this.dificultad = dificultad;
    }

    public void rechazar() {
        this.estado = EstadoPregunta.RECHAZADA;
    }

    public Long getId() { return id; }
    public Tema getTema() { return tema; }
    public String getEnunciado() { return enunciado; }
    public String getAlternativaA() { return alternativaA; }
    public String getAlternativaB() { return alternativaB; }
    public String getAlternativaC() { return alternativaC; }
    public String getAlternativaD() { return alternativaD; }
    public OpcionPregunta getRespuestaCorrecta() { return respuestaCorrecta; }
    public String getExplicacion() { return explicacion; }
    public NivelDificultad getDificultad() { return dificultad; }
    public OrigenPregunta getOrigen() { return origen; }
    public EstadoPregunta getEstado() { return estado; }
}
