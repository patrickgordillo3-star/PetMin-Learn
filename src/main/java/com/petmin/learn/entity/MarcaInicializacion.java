package com.petmin.learn.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "marcas_inicializacion")
public class MarcaInicializacion {

    @Id
    private String clave;

    private Instant fecha;

    protected MarcaInicializacion() {
    }

    public MarcaInicializacion(String clave, Instant fecha) {
        this.clave = clave;
        this.fecha = fecha;
    }
}
