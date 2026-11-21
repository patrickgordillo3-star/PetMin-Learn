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
@Table(name = "aulas",
        uniqueConstraints = @UniqueConstraint(name = "uk_aula_docente_nombre_seccion",
                columnNames = {"docente_id", "nombre", "seccion"}),
        indexes = @Index(name = "ix_aula_docente", columnList = "docente_id"))
public class Aula {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 80)
    private String nombre;

    @Column(nullable = false, length = 30)
    private String seccion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "docente_id", nullable = false)
    private Docente docenteResponsable;

    protected Aula() {
    }

    public Aula(String nombre, String seccion, Docente docenteResponsable) {
        this.nombre = nombre;
        this.seccion = seccion;
        this.docenteResponsable = docenteResponsable;
    }

    public void actualizar(String nombre, String seccion, Docente docenteResponsable) {
        this.nombre = nombre;
        this.seccion = seccion;
        this.docenteResponsable = docenteResponsable;
    }

    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public String getSeccion() { return seccion; }
    public Docente getDocenteResponsable() { return docenteResponsable; }
}
