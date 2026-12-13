package com.biblioteca.svc_miembros;

import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;

@Service
public class MiembroService {

	public static final String FUENTE_BD = "BASE DE DATOS (~80ms)";
	public static final String FUENTE_CACHE = "CACHE Redis (~2ms)";
	public static final Set<String> TIPOS_VALIDOS = Set.of("ESTUDIANTE", "DOCENTE", "EXTERNO");

	private static final long TTL_SEGUNDOS = 120; // este servicio usa 120 s
	private static final String PREFIJO = "miembro:";
	private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("EEE MMM dd yyyy", Locale.ENGLISH);

	private final StringRedisTemplate redis;

	/** "Base de datos" simulada en memoria. */
	private final Map<String, Miembro> baseDeDatos = new ConcurrentHashMap<>();
	private final AtomicInteger secuencia = new AtomicInteger(0);

	public MiembroService(StringRedisTemplate redis) {
		this.redis = redis;
	}

	@PostConstruct
	void datosIniciales() {
		crear(new SolicitudMiembro("Carla Mendoza", "carla.mendoza@uisrael.edu.ec", "ESTUDIANTE")); // M001
	}

	public Miembro crear(SolicitudMiembro s) {
		String id = String.format("M%03d", secuencia.incrementAndGet());
		Miembro m = new Miembro(id, s.nombre(), s.email(), s.tipoMiembro(), LocalDate.now().format(FORMATO), 0);
		baseDeDatos.put(id, m);
		return m;
	}

	/** Consulta un miembro: primero cache Redis, si no esta, "base de datos" (80 ms) y se guarda en cache. */
	public Optional<Respuesta<Miembro>> buscar(String id) {
		long inicio = System.nanoTime();
		String clave = PREFIJO + id;

		Map<Object, Object> enCache = redis.opsForHash().entries(clave);
		if (!enCache.isEmpty()) {
			return Optional.of(new Respuesta<>(FUENTE_CACHE, ms(inicio), desdeHash(enCache)));
		}

		simularLatenciaBd();
		Miembro m = baseDeDatos.get(id);
		if (m == null) {
			return Optional.empty();
		}
		redis.opsForHash().putAll(clave, aHash(m));
		redis.expire(clave, Duration.ofSeconds(TTL_SEGUNDOS));
		return Optional.of(new Respuesta<>(FUENTE_BD, ms(inicio), m));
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

	private Map<String, String> aHash(Miembro m) {
		Map<String, String> h = new HashMap<>();
		h.put("id", m.id());
		h.put("nombre", m.nombre());
		h.put("email", m.email());
		h.put("tipoMiembro", m.tipoMiembro());
		h.put("fechaRegistro", m.fechaRegistro());
		h.put("prestamosActivos", String.valueOf(m.prestamosActivos()));
		return h;
	}

	private Miembro desdeHash(Map<Object, Object> h) {
		return new Miembro(txt(h, "id"), txt(h, "nombre"), txt(h, "email"), txt(h, "tipoMiembro"),
				txt(h, "fechaRegistro"), Integer.valueOf(txt(h, "prestamosActivos")));
	}

	private String txt(Map<Object, Object> h, String campo) {
		Object v = h.get(campo);
		return v == null ? null : v.toString();
	}
}
