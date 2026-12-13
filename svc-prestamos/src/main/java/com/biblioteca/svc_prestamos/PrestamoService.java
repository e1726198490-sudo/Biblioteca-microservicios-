package com.biblioteca.svc_prestamos;

import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;

@Service
public class PrestamoService {

	public static final String FUENTE_BD = "BASE DE DATOS (~80ms)";
	public static final String FUENTE_CACHE = "CACHE Redis (~2ms)";

	private static final long TTL_SEGUNDOS = 60;
	private static final String PREFIJO = "prestamo:";
	private static final int DIAS_PRESTAMO = 14;
	private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("EEE MMM dd yyyy", Locale.ENGLISH);

	private final StringRedisTemplate redis;

	/** "Base de datos" simulada en memoria. */
	private final Map<String, Prestamo> baseDeDatos = new ConcurrentHashMap<>();

	public PrestamoService(StringRedisTemplate redis) {
		this.redis = redis;
	}

	@PostConstruct
	void datosIniciales() {
		LocalDate hoy = LocalDate.now();
		baseDeDatos.put("PRE-0001", new Prestamo("PRE-0001", "978-3-16-148410-0", "M001",
				hoy.format(FORMATO), hoy.plusDays(DIAS_PRESTAMO).format(FORMATO), null, "ACTIVO"));
	}

	public Prestamo crear(SolicitudPrestamo solicitud) {
		LocalDate hoy = LocalDate.now();
		String id = "PRE-" + System.currentTimeMillis();
		Prestamo p = new Prestamo(id, solicitud.isbn(), solicitud.miembroId(),
				hoy.format(FORMATO), hoy.plusDays(DIAS_PRESTAMO).format(FORMATO), null, "ACTIVO");
		baseDeDatos.put(id, p);
		return p;
	}

	/** Consulta un prestamo: primero cache Redis, si no esta, "base de datos" (80 ms) y se guarda en cache. */
	public Optional<Respuesta<Prestamo>> buscar(String id) {
		long inicio = System.nanoTime();
		String clave = PREFIJO + id;

		Map<Object, Object> enCache = redis.opsForHash().entries(clave);
		if (!enCache.isEmpty()) {
			return Optional.of(new Respuesta<>(FUENTE_CACHE, ms(inicio), desdeHash(enCache)));
		}

		simularLatenciaBd();
		Prestamo p = baseDeDatos.get(id);
		if (p == null) {
			return Optional.empty();
		}
		redis.opsForHash().putAll(clave, aHash(p));
		redis.expire(clave, Duration.ofSeconds(TTL_SEGUNDOS));
		return Optional.of(new Respuesta<>(FUENTE_BD, ms(inicio), p));
	}

	/** Marca el prestamo como DEVUELTO. Devuelve empty si no existe. */
	public Optional<Prestamo> devolver(String id) {
		Prestamo actual = baseDeDatos.get(id);
		if (actual == null) {
			return Optional.empty();
		}
		if ("DEVUELTO".equals(actual.estado())) {
			return Optional.of(actual);
		}
		Prestamo devuelto = new Prestamo(actual.id(), actual.isbn(), actual.miembroId(), actual.fechaPrestamo(),
				actual.fechaDevolucionEstimada(), LocalDate.now().format(FORMATO), "DEVUELTO");
		baseDeDatos.put(id, devuelto);
		redis.delete(PREFIJO + id); // invalida cache para no servir el estado anterior
		return Optional.of(devuelto);
	}

	private void simularLatenciaBd() {
		try {
			Thread.sleep(80);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
	}

	private long ms(long inicioNanos) {
		return (System.nanoTime() - inicioNanos) / 1_000_000;
	}

	private Map<String, String> aHash(Prestamo p) {
		Map<String, String> h = new HashMap<>();
		h.put("id", p.id());
		h.put("isbn", p.isbn());
		h.put("miembroId", p.miembroId());
		h.put("fechaPrestamo", p.fechaPrestamo());
		h.put("fechaDevolucionEstimada", p.fechaDevolucionEstimada());
		if (p.fechaDevolucionReal() != null) { // Redis no guarda nulls: simplemente no se escribe el campo
			h.put("fechaDevolucionReal", p.fechaDevolucionReal());
		}
		h.put("estado", p.estado());
		return h;
	}

	private Prestamo desdeHash(Map<Object, Object> h) {
		return new Prestamo(txt(h, "id"), txt(h, "isbn"), txt(h, "miembroId"), txt(h, "fechaPrestamo"),
				txt(h, "fechaDevolucionEstimada"), txt(h, "fechaDevolucionReal"), txt(h, "estado"));
	}

	private String txt(Map<Object, Object> h, String campo) {
		Object v = h.get(campo);
		return v == null ? null : v.toString();
	}
}
