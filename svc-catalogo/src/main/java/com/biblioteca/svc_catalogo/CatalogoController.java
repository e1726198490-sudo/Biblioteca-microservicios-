package com.biblioteca.svc_catalogo;

import java.util.Map;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CatalogoController {

	private final LibroService service;

	public CatalogoController(LibroService service) {
		this.service = service;
	}

	@GetMapping("/libros/{isbn}")
	public ResponseEntity<?> obtener(@PathVariable("isbn") String isbn) {
		Optional<Respuesta<Libro>> resultado = service.buscar(isbn);
		if (resultado.isEmpty()) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND)
					.body(Map.of("error", "Libro no encontrado", "isbn", isbn));
		}
		return ResponseEntity.ok(resultado.get());
	}

	@PostMapping("/libros")
	public ResponseEntity<?> crear(@RequestBody Libro libro) {
		if (libro.isbn() == null || libro.isbn().isBlank() || libro.titulo() == null || libro.titulo().isBlank()) {
			return ResponseEntity.badRequest().body(Map.of("error", "isbn y titulo son obligatorios"));
		}
		if (service.existe(libro.isbn())) {
			return ResponseEntity.status(HttpStatus.CONFLICT)
					.body(Map.of("error", "Ya existe un libro con ese ISBN", "isbn", libro.isbn()));
		}
		return ResponseEntity.status(HttpStatus.CREATED).body(service.crear(libro));
	}

	@GetMapping("/catalogo/health")
	public Map<String, String> health() {
		return Map.of("status", "UP", "servicio", "svc-catalogo", "puerto", "8091");
	}
}
