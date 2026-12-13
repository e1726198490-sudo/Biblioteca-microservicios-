package com.biblioteca.svc_catalogo;

/** Envoltorio de la respuesta: indica de donde salio el dato (fuente) y cuanto tardo. */
public record Respuesta<T>(String fuente, long tiempoMs, T data) {
}
