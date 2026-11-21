package com.petmin.learn.entity;

public enum OpcionPregunta {
    A("A"),
    B("B"),
    C("C"),
    D("D");

    private final String etiqueta;

    OpcionPregunta(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
