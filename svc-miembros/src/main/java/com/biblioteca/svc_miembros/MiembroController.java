package com.biblioteca.svc_miembros;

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
public class MiembroController {

	private final MiembroService service;

	public MiembroController(MiembroService service) {
		this.service = service;
	}

	@GetMapping("/miembros/{id}")
	public ResponseEntity<?> obtener(@PathVariable("id") String id) {
		Optional<Respuesta<Miembro>> resultado = service.buscar(id);
		if (resultado.isEmpty()) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND)
					.body(Map.of("error", "Miembro no encontrado", "id", id));
		}
		return ResponseEntity.ok(resultado.get());
	}

	@PostMapping("/miembros")
	public ResponseEntity<?> crear(@RequestBody SolicitudMiembro solicitud) {
		if (solicitud.nombre() == null || solicitud.nombre().isBlank()
				|| solicitud.email() == null || solicitud.email().isBlank()) {
			return ResponseEntity.badRequest().body(Map.of("error", "nombre y email son obligatorios"));
		}
		if (solicitud.tipoMiembro() == null || !MiembroService.TIPOS_VALIDOS.contains(solicitud.tipoMiembro())) {
			return ResponseEntity.badRequest()
					.body(Map.of("error", "tipoMiembro debe ser ESTUDIANTE, DOCENTE o EXTERNO"));
		}
		return ResponseEntity.status(HttpStatus.CREATED).body(service.crear(solicitud));
	}

	@GetMapping("/miembros/health")
	public Map<String, String> health() {
		return Map.of("status", "UP", "servicio", "svc-miembros", "puerto", "8093");
	}
}
