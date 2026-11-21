package com.petmin.learn.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "temas", uniqueConstraints = @UniqueConstraint(name = "uk_tema_asignatura_nombre", columnNames = {"asignatura_id", "nombre"}))
public class Tema {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nombre;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "asignatura_id", nullable = false)
    private Asignatura asignatura;

    protected Tema() {
    }

    public Tema(String nombre, Asignatura asignatura) {
        this.nombre = nombre;
        this.asignatura = asignatura;
    }

    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public Asignatura getAsignatura() { return asignatura; }
}
