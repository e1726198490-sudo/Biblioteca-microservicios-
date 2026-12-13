package com.biblioteca.svc_prestamos;

import java.util.Map;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PrestamoController {

	private final PrestamoService service;

	public PrestamoController(PrestamoService service) {
		this.service = service;
	}

	@PostMapping("/prestamos")
	public ResponseEntity<?> crear(@RequestBody SolicitudPrestamo solicitud) {
		if (solicitud.isbn() == null || solicitud.isbn().isBlank()
				|| solicitud.miembroId() == null || solicitud.miembroId().isBlank()) {
			return ResponseEntity.badRequest().body(Map.of("error", "isbn y miembroId son obligatorios"));
		}
		return ResponseEntity.status(HttpStatus.CREATED).body(service.crear(solicitud));
	}

	@GetMapping("/prestamos/{id}")
	public ResponseEntity<?> obtener(@PathVariable("id") String id) {
		Optional<Respuesta<Prestamo>> resultado = service.buscar(id);
		if (resultado.isEmpty()) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND)
					.body(Map.of("error", "Prestamo no encontrado", "id", id));
		}
		return ResponseEntity.ok(resultado.get());
	}

	@PutMapping("/prestamos/{id}/devolver")
	public ResponseEntity<?> devolver(@PathVariable("id") String id) {
		Optional<Prestamo> resultado = service.devolver(id);
		if (resultado.isEmpty()) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND)
					.body(Map.of("error", "Prestamo no encontrado", "id", id));
		}
		return ResponseEntity.ok(resultado.get());
	}

	@GetMapping("/prestamos/health")
	public Map<String, String> health() {
		return Map.of("status", "UP", "servicio", "svc-prestamos", "puerto", "8092");
	}
}
