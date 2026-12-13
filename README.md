# Sistema de Gestión de Biblioteca Digital — Microservicios

Autor: **Luis Coro** · Materia: Microservicios (UISRAEL)

```
Cliente → NGINX Gateway (:8080) ─┬→ svc-catalogo  (:8091) ─┐
                                 ├→ svc-prestamos (:8092) ─┼→ Redis (:6379)
                                 └→ svc-miembros  (:8093) ─┘
```

Los 3 servicios son independientes (no se llaman entre sí). La "base de datos" es un mapa en memoria con
`Thread.sleep(80)` para simular latencia; la caché es Redis (hash por clave, con TTL).

| Servicio | Puerto | TTL caché | Endpoints |
|---|---|---|---|
| svc-catalogo | 8091 | 60 s | `GET /libros/{isbn}` (caché) · `POST /libros` · `GET /catalogo/health` |
| svc-prestamos | 8092 | 60 s | `POST /prestamos` · `GET /prestamos/{id}` (caché) · `PUT /prestamos/{id}/devolver` · `GET /prestamos/health` |
| svc-miembros | 8093 | 120 s | `GET /miembros/{id}` (caché) · `POST /miembros` · `GET /miembros/health` |

Cada respuesta con caché incluye `fuente` (`BASE DE DATOS (~80ms)` o `CACHE Redis (~2ms)`) y `tiempoMs`.

Datos de ejemplo precargados: libros `978-3-16-148410-0`, `978-0-14-303943-3`, `978-84-376-0494-7`;
miembro `M001`; préstamo `PRE-0001`.

## Levantar todo

```powershell
docker compose up --build
```

(la primera vez tarda por la descarga de dependencias Maven)

## Probar por el Gateway (puerto 8080)

```powershell
.\pruebas.ps1
```

O manualmente:

```powershell
curl.exe http://localhost:8080/libros/978-3-16-148410-0     # 1ra vez: BASE DE DATOS
curl.exe http://localhost:8080/libros/978-3-16-148410-0     # 2da vez: CACHE Redis
curl.exe http://localhost:8080/miembros/M001
curl.exe http://localhost:8080/prestamos/PRE-0001
```

## Ver la caché en Redis (captura)

```powershell
docker exec -it redis-cache redis-cli KEYS "*"
docker exec -it redis-cache redis-cli HGETALL libro:978-3-16-148410-0
docker exec -it redis-cache redis-cli TTL libro:978-3-16-148410-0
```

## Capturas a entregar

1. `docker compose ps` → contenedores corriendo.
2. Respuesta con `fuente: BASE DE DATOS` de cada servicio (1ra consulta).
3. Respuesta con `fuente: CACHE Redis` de cada servicio (2da consulta, dentro del TTL).
4. Salida de `pruebas.ps1` (pruebas vía Gateway :8080 de los 3 servicios).
