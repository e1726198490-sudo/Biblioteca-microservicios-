# Flujo BASE DE DATOS -> CACHE Redis en los 3 servicios (puertos directos) + KEYS * en Redis.
# Todo dentro del TTL (60 s / 120 s) para que las claves sigan en Redis. Uso:  .\captura-cache.ps1
function Titulo($t) { Write-Host "`n=== $t ===" -ForegroundColor Cyan }

Titulo "svc-catalogo (8091): 1ra vez BASE DE DATOS, 2da vez CACHE Redis"
curl.exe -s http://localhost:8091/libros/978-0-14-303943-3
curl.exe -s http://localhost:8091/libros/978-0-14-303943-3

Titulo "svc-prestamos (8092): 1ra vez BASE DE DATOS, 2da vez CACHE Redis"
curl.exe -s http://localhost:8092/prestamos/PRE-0001
curl.exe -s http://localhost:8092/prestamos/PRE-0001

Titulo "svc-miembros (8093): 1ra vez BASE DE DATOS, 2da vez CACHE Redis"
curl.exe -s http://localhost:8093/miembros/M001
curl.exe -s http://localhost:8093/miembros/M001

Titulo "redis-cli: KEYS *"
docker exec redis-cache redis-cli KEYS "*"
