package com.biblioteca.svc_prestamos;

/** Envoltorio de la respuesta: indica de donde salio el dato (fuente) y cuanto tardo. */
public record Respuesta<T>(String fuente, long tiempoMs, T data) {
}
