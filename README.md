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

## Rutas del API Gateway (puerto 8080)

| Servicio | Ruta por el Gateway | Ruta interna |
|---|---|---|
| svc-catalogo | `GET /api/catalogo/libros/{isbn}` · `POST /api/catalogo/libros` · `GET /api/catalogo/health` | `/libros/{isbn}` · `/libros` · `/catalogo/health` |
| svc-prestamos | `POST /api/prestamos` · `GET /api/prestamos/{id}` · `PUT /api/prestamos/{id}/devolver` · `GET /api/prestamos/health` | `/prestamos...` |
| svc-miembros | `GET /api/miembros/{id}` · `POST /api/miembros` · `GET /api/miembros/health` | `/miembros...` |

(Las rutas directas de la semana 1, como `/libros/{isbn}`, también siguen funcionando por el 8080.)

## Probar

Primero de forma directa por puerto (8091, 8092, 8093) y luego por el Gateway (8080):

```powershell
.\captura-cache.ps1   # BASE DE DATOS -> CACHE en los 3 servicios (puertos directos) + KEYS * de Redis
.\pruebas.ps1         # pruebas de los 3 servicios a traves del Gateway (8080)
```

O manualmente:

```powershell
curl.exe http://localhost:8080/api/catalogo/libros/978-3-16-148410-0   # 1ra vez: BASE DE DATOS
curl.exe http://localhost:8080/api/catalogo/libros/978-3-16-148410-0   # 2da vez: CACHE Redis
curl.exe http://localhost:8080/api/miembros/M001
curl.exe http://localhost:8080/api/prestamos/PRE-0001
```

## Ver la caché en Redis (captura)

```powershell
docker exec -it redis-cache redis-cli KEYS "*"   # ejecutar dentro del TTL (60 s / 120 s)
docker exec -it redis-cache redis-cli HGETALL libro:978-3-16-148410-0
docker exec -it redis-cache redis-cli TTL libro:978-3-16-148410-0
```

## Capturas a entregar

1. `docker compose ps` → contenedores corriendo.
2. Respuesta con `fuente: BASE DE DATOS` de cada servicio (1ra consulta).
3. Respuesta con `fuente: CACHE Redis` de cada servicio (2da consulta, dentro del TTL).
4. Salida de `redis-cli KEYS *` con las claves de los 3 servicios.
5. Salida de `pruebas.ps1` (pruebas vía Gateway :8080 de los 3 servicios).
