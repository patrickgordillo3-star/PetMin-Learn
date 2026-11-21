package com.petmin.learn.exception;

public class PreguntaInvalidaException extends RuntimeException {
    public PreguntaInvalidaException(String mensaje) {
        super(mensaje);
    }
}
