package com.aldo.event_pass.exception;

public class EventoNoIniciadoException extends RuntimeException {
    public EventoNoIniciadoException() {
        super("El evento aún no ha iniciado");
    }
}
