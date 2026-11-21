package com.petmin.learn.entity;

import jakarta.persistence.Column;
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
@Table(name = "estudiantes",
        uniqueConstraints = @UniqueConstraint(name = "uk_estudiante_codigo", columnNames = "codigo_interno"),
        indexes = @Index(name = "ix_estudiante_aula_activo", columnList = "aula_id, activo"))
public class Estudiante {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "codigo_interno", nullable = false, length = 30)
    private String codigoInterno;

    @Column(nullable = false, length = 80)
    private String nombres;

    @Column(nullable = false, length = 80)
    private String apellidos;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "aula_id", nullable = false)
    private Aula aula;

    @Column(nullable = false)
    private boolean activo = true;

    protected Estudiante() {
    }

    public Estudiante(String codigoInterno, String nombres, String apellidos, Aula aula, boolean activo) {
        this.codigoInterno = codigoInterno;
        this.nombres = nombres;
        this.apellidos = apellidos;
        this.aula = aula;
        this.activo = activo;
    }

    public void actualizar(String codigoInterno, String nombres, String apellidos, Aula aula, boolean activo) {
        this.codigoInterno = codigoInterno;
        this.nombres = nombres;
        this.apellidos = apellidos;
        this.aula = aula;
        this.activo = activo;
    }

    public Long getId() { return id; }
    public String getCodigoInterno() { return codigoInterno; }
    public String getNombres() { return nombres; }
    public String getApellidos() { return apellidos; }
    public Aula getAula() { return aula; }
    public boolean isActivo() { return activo; }
}
