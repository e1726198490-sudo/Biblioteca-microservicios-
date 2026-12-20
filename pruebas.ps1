# Pruebas a traves del API Gateway (puerto 8080) con las rutas /api/... - PowerShell
# Uso:  .\pruebas.ps1
$gw = "http://localhost:8080"
function Titulo($t) { Write-Host "`n=== $t ===" -ForegroundColor Cyan }
function Mostrar($o) { $o | ConvertTo-Json -Depth 5 }

Titulo "HEALTH (los 3 servicios via Gateway)"
Mostrar (Invoke-RestMethod "$gw/api/catalogo/health")
Mostrar (Invoke-RestMethod "$gw/api/prestamos/health")
Mostrar (Invoke-RestMethod "$gw/api/miembros/health")

Titulo "svc-catalogo: GET /api/catalogo/libros/{isbn}  (1ra vez = BASE DE DATOS)"
Mostrar (Invoke-RestMethod "$gw/api/catalogo/libros/978-3-16-148410-0")
Titulo "svc-catalogo: GET /api/catalogo/libros/{isbn}  (2da vez = CACHE Redis)"
Mostrar (Invoke-RestMethod "$gw/api/catalogo/libros/978-3-16-148410-0")

Titulo "svc-catalogo: POST /api/catalogo/libros"
$isbn = "978-0-06-" + (Get-Random -Minimum 100000 -Maximum 999999)   # ISBN nuevo en cada ejecucion
$libro = @{ isbn=$isbn; titulo="Matar a un ruisenor"; autor="Harper Lee"; genero="Novela";
            anioPublicacion=1960; copiasTotales=3 } | ConvertTo-Json
Mostrar (Invoke-RestMethod -Method Post -Uri "$gw/api/catalogo/libros" -ContentType "application/json" -Body $libro)

Titulo "svc-miembros: GET /api/miembros/M001  (BASE DE DATOS y luego CACHE)"
Mostrar (Invoke-RestMethod "$gw/api/miembros/M001")
Mostrar (Invoke-RestMethod "$gw/api/miembros/M001")

Titulo "svc-miembros: POST /api/miembros"
$miembro = @{ nombre="Luis Coro"; email="luis.coro@uisrael.edu.ec"; tipoMiembro="ESTUDIANTE" } | ConvertTo-Json
$nuevo = Invoke-RestMethod -Method Post -Uri "$gw/api/miembros" -ContentType "application/json" -Body $miembro
Mostrar $nuevo

Titulo "svc-prestamos: POST /api/prestamos"
$body = @{ isbn="978-3-16-148410-0"; miembroId=$nuevo.id } | ConvertTo-Json
$prestamo = Invoke-RestMethod -Method Post -Uri "$gw/api/prestamos" -ContentType "application/json" -Body $body
Mostrar $prestamo

Titulo "svc-prestamos: GET /api/prestamos/{id}  (BASE DE DATOS y luego CACHE)"
Mostrar (Invoke-RestMethod "$gw/api/prestamos/$($prestamo.id)")
Mostrar (Invoke-RestMethod "$gw/api/prestamos/$($prestamo.id)")

Titulo "svc-prestamos: PUT /api/prestamos/{id}/devolver"
Mostrar (Invoke-RestMethod -Method Put -Uri "$gw/api/prestamos/$($prestamo.id)/devolver")
Titulo "svc-prestamos: GET tras devolver (cache invalidada -> BASE DE DATOS, estado DEVUELTO)"
Mostrar (Invoke-RestMethod "$gw/api/prestamos/$($prestamo.id)")
