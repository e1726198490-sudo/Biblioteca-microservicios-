# Pruebas a traves del API Gateway (puerto 8080) - PowerShell
# Uso:  .\pruebas.ps1
$gw = "http://localhost:8080"
function Titulo($t) { Write-Host "`n=== $t ===" -ForegroundColor Cyan }
function Mostrar($o) { $o | ConvertTo-Json -Depth 5 }

Titulo "HEALTH (los 3 servicios via Gateway)"
Mostrar (Invoke-RestMethod "$gw/catalogo/health")
Mostrar (Invoke-RestMethod "$gw/prestamos/health")
Mostrar (Invoke-RestMethod "$gw/miembros/health")

Titulo "svc-catalogo: GET /libros/{isbn}  (1ra vez = BASE DE DATOS)"
Mostrar (Invoke-RestMethod "$gw/libros/978-3-16-148410-0")
Titulo "svc-catalogo: GET /libros/{isbn}  (2da vez = CACHE Redis)"
Mostrar (Invoke-RestMethod "$gw/libros/978-3-16-148410-0")

Titulo "svc-catalogo: POST /libros"
$libro = @{ isbn="978-0-06-112008-4"; titulo="Matar a un ruisenor"; autor="Harper Lee"; genero="Novela";
            anioPublicacion=1960; copiasTotales=3 } | ConvertTo-Json
Mostrar (Invoke-RestMethod -Method Post -Uri "$gw/libros" -ContentType "application/json" -Body $libro)

Titulo "svc-miembros: GET /miembros/M001  (BASE DE DATOS y luego CACHE)"
Mostrar (Invoke-RestMethod "$gw/miembros/M001")
Mostrar (Invoke-RestMethod "$gw/miembros/M001")

Titulo "svc-miembros: POST /miembros"
$miembro = @{ nombre="Luis Coro"; email="luis.coro@uisrael.edu.ec"; tipoMiembro="ESTUDIANTE" } | ConvertTo-Json
$nuevo = Invoke-RestMethod -Method Post -Uri "$gw/miembros" -ContentType "application/json" -Body $miembro
Mostrar $nuevo

Titulo "svc-prestamos: POST /prestamos"
$body = @{ isbn="978-3-16-148410-0"; miembroId=$nuevo.id } | ConvertTo-Json
$prestamo = Invoke-RestMethod -Method Post -Uri "$gw/prestamos" -ContentType "application/json" -Body $body
Mostrar $prestamo

Titulo "svc-prestamos: GET /prestamos/{id}  (BASE DE DATOS y luego CACHE)"
Mostrar (Invoke-RestMethod "$gw/prestamos/$($prestamo.id)")
Mostrar (Invoke-RestMethod "$gw/prestamos/$($prestamo.id)")

Titulo "svc-prestamos: PUT /prestamos/{id}/devolver"
Mostrar (Invoke-RestMethod -Method Put -Uri "$gw/prestamos/$($prestamo.id)/devolver")
Titulo "svc-prestamos: GET tras devolver (cache invalidada -> BASE DE DATOS, estado DEVUELTO)"
Mostrar (Invoke-RestMethod "$gw/prestamos/$($prestamo.id)")
