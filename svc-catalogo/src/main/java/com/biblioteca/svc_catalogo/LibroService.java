package com.biblioteca.svc_catalogo;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;

@Service
public class LibroService {

	public static final String FUENTE_BD = "BASE DE DATOS (~80ms)";
	public static final String FUENTE_CACHE = "CACHE Redis (~2ms)";

	private static final long TTL_SEGUNDOS = 60;
	private static final String PREFIJO = "libro:";

	private final StringRedisTemplate redis;

	/** "Base de datos" simulada en memoria. */
	private final Map<String, Libro> baseDeDatos = new ConcurrentHashMap<>();

	public LibroService(StringRedisTemplate redis) {
		this.redis = redis;
	}

	@PostConstruct
	void datosIniciales() {
		guardarEnBd(new Libro("978-3-16-148410-0", "Cien Años de Soledad", "Gabriel García Márquez",
				"Realismo mágico", 1967, true, 5, 3));
		guardarEnBd(new Libro("978-0-14-303943-3", "El Principito", "Antoine de Saint-Exupéry",
				"Fábula", 1943, true, 4, 4));
		guardarEnBd(new Libro("978-84-376-0494-7", "Don Quijote de la Mancha", "Miguel de Cervantes",
				"Novela", 1605, true, 2, 1));
	}

	/** Consulta un libro: primero cache Redis, si no esta, "base de datos" (80 ms) y se guarda en cache. */
	public Optional<Respuesta<Libro>> buscar(String isbn) {
		long inicio = System.nanoTime();
		String clave = PREFIJO + isbn;

		Map<Object, Object> enCache = redis.opsForHash().entries(clave);
		if (!enCache.isEmpty()) {
			return Optional.of(new Respuesta<>(FUENTE_CACHE, ms(inicio), desdeHash(enCache)));
		}

		simularLatenciaBd();
		Libro libro = baseDeDatos.get(isbn);
		if (libro == null) {
			return Optional.empty();
		}
		redis.opsForHash().putAll(clave, aHash(libro));
		redis.expire(clave, Duration.ofSeconds(TTL_SEGUNDOS));
		return Optional.of(new Respuesta<>(FUENTE_BD, ms(inicio), libro));
	}

	public Libro crear(Libro entrada) {
		int total = entrada.copiasTotales() != null ? entrada.copiasTotales() : 1;
		int disponibles = entrada.copiasDisponibles() != null ? entrada.copiasDisponibles() : total;
		Libro libro = new Libro(entrada.isbn(), entrada.titulo(), entrada.autor(), entrada.genero(),
				entrada.anioPublicacion(), disponibles > 0, total, disponibles);
		guardarEnBd(libro);
		redis.delete(PREFIJO + libro.isbn()); // invalida cache para no servir datos viejos
		return libro;
	}

	public boolean existe(String isbn) {
		return baseDeDatos.containsKey(isbn);
	}

	private void guardarEnBd(Libro libro) {
		baseDeDatos.put(libro.isbn(), libro);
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

	private Map<String, String> aHash(Libro l) {
		Map<String, String> h = new HashMap<>();
		h.put("isbn", l.isbn());
		h.put("titulo", l.titulo());
		h.put("autor", l.autor());
		h.put("genero", l.genero());
		h.put("anioPublicacion", String.valueOf(l.anioPublicacion()));
		h.put("disponible", String.valueOf(l.disponible()));
		h.put("copiasTotales", String.valueOf(l.copiasTotales()));
		h.put("copiasDisponibles", String.valueOf(l.copiasDisponibles()));
		return h;
	}

	private Libro desdeHash(Map<Object, Object> h) {
		return new Libro(
				txt(h, "isbn"), txt(h, "titulo"), txt(h, "autor"), txt(h, "genero"),
				Integer.valueOf(txt(h, "anioPublicacion")),
				Boolean.valueOf(txt(h, "disponible")),
				Integer.valueOf(txt(h, "copiasTotales")),
				Integer.valueOf(txt(h, "copiasDisponibles")));
	}

	private String txt(Map<Object, Object> h, String campo) {
		Object v = h.get(campo);
		return v == null ? null : v.toString();
	}
}
