# Raíces — Backend Spring Boot

Backend REST para **Raíces**, plataforma de turismo comunitario de San Lorenzo (Tarija, Bolivia), extensible a otras comunidades.

## Stack y arquitectura
- **Java 21** (compilado con `--release 21`) / **Spring Boot 4.0.10** (Maven Wrapper `mvnw` / `mvnw.cmd`)
- **Spring Web MVC**, **Spring Data JPA**, **Bean Validation**, **PostgreSQL Driver**
- Base de esquema: [`raices.sql`](raices.sql) (`spring.jpa.hibernate.ddl-auto=validate`, `spring.sql.init.mode=never`)
- Base API: `/api/v1` escuchando en `127.0.0.1:${SERVER_PORT:8080}`

## Variables de entorno
| Variable | Valor por defecto | Descripción |
|---|---|---|
| `SPRING_DATASOURCE_URL` | *(configurada en application.properties)* | URL JDBC de PostgreSQL |
| `SPRING_DATASOURCE_USERNAME` | `neondb_owner` | Usuario de PostgreSQL |
| `SPRING_DATASOURCE_PASSWORD` | *(configurada en application.properties)* | Contraseña de PostgreSQL |
| `SERVER_PORT` | `8080` | Puerto HTTP del servidor |
| `DEMO_MODE` | `true` | Habilita verificación `DEMO`, lugares `is_demo=true` y premios demo |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:7357` | Orígenes CORS permitidos separados por coma (`*` en perfil `demo`) |

> El perfil `demo` ([`application-demo.properties`](src/main/resources/application-demo.properties)) activa `raices.demo-mode=true` y `raices.cors.allowed-origins=*` para pruebas locales y Flutter Web durante el hackathon.

## Flutter Web y el proyecto Neon existente

El servidor escucha en el equipo local en el puerto 8080, habilita visitas de demostración y acepta el origen `http://localhost:7357`. La conexión a Neon está en `src/main/resources/application.properties`. Los comandos de ambas terminales están en el README de `Raices_Frontend`.

Arranca con `.\mvnw.cmd spring-boot:run`. Spring Boot también acepta las variables `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` y `SPRING_DATASOURCE_PASSWORD` para sobrescribir la configuración. Se valida el esquema existente, incluida la vista `tourist_point_balances`.

## Inicialización opcional de una base local vacía
1. Asegúrate de que PostgreSQL 14+ esté en ejecución y crea la base vacía `raices`:
   ```sql
   CREATE DATABASE raices;
   ```
2. Ejecuta [`raices.sql`](raices.sql) una sola vez conectado a la base `raices`:
   ```bash
   psql -U postgres -d raices -f raices.sql
   ```
3. (Opcional, antes de la demo) verifica y actualiza coordenadas reales de los lugares en `places`, o agrega un quiz revisado en `quizzes` si se prueba trivia.

## Compilación, pruebas y ejecución
### Ejecutar pruebas unitarias y de contrato (sin requerir PostgreSQL activo)
```bash
./mvnw.cmd test
./mvnw.cmd clean package
```

### Arrancar el backend en modo demo (local o Neon)
En PowerShell (sin guardar credenciales en archivos versionados):
```powershell
$env:SPRING_DATASOURCE_URL="jdbc:postgresql://ep-flat-leaf-bdvophzm-pooler.c-8.us-east-2.aws.neon.tech:5432/neondb?sslmode=require&channelBinding=require"
$env:SPRING_DATASOURCE_USERNAME="neondb_owner"
$env:SPRING_DATASOURCE_PASSWORD="tu_password_neon"
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=demo"
```
O ejecutando el JAR empaquetado:
```powershell
$env:SPRING_DATASOURCE_URL="jdbc:postgresql://ep-flat-leaf-bdvophzm-pooler.c-8.us-east-2.aws.neon.tech:5432/neondb?sslmode=require&channelBinding=require"
$env:SPRING_DATASOURCE_USERNAME="neondb_owner"
$env:SPRING_DATASOURCE_PASSWORD="tu_password_neon"
java -jar target/raices-backend-0.0.1-SNAPSHOT.jar --spring.profiles.active=demo
```

### Pruebas de integración contra PostgreSQL real
Con PostgreSQL corriendo y `raices.sql` cargado (idealmente sobre una base limpia o de pruebas):
```powershell
$env:RAICES_PG_TEST="true"
$env:SPRING_DATASOURCE_URL="jdbc:postgresql://localhost:5432/raices"
$env:SPRING_DATASOURCE_USERNAME="postgres"
$env:SPRING_DATASOURCE_PASSWORD="tu_password"
.\mvnw.cmd test -Dtest=RaicesPostgresIntegrationTest
```

## Endpoints implementados (`/api/v1`)

### Públicos
- `GET /api/v1/health` → `{"status":"UP"}`
- `GET /api/v1/communities` → `Community[]`
- `GET /api/v1/communities/{id}/places` → `Place[]` activos (oculta `isDemo=true` si `DEMO_MODE=false`)
- `GET /api/v1/places/{id}` → `Place` activo
- `GET /api/v1/communities/{id}/stories` → `Story[]` publicados (incluye historias de lugares accesibles)
- `GET /api/v1/places/{id}/stories` → `Story[]` publicados del lugar
- `POST /api/v1/tourists/session` → `201` `{"touristId":1,"sessionToken":"..."}`

### Personales (`Authorization: Bearer <token>`)
- `POST /api/v1/routes` → `201` `Route` (1–20 paradas distintas, activas, misma comunidad, orden preservado)
- `GET /api/v1/routes` → `200` `Route[]` del turista autenticado
- `POST /api/v1/routes/{id}/start` → `200` `Route` (`PENDING` → `IN_PROGRESS`, idempotente si ya está `IN_PROGRESS`)
- `POST /api/v1/routes/{id}/complete` → `200` `RouteCompletion` (requiere `IN_PROGRESS` y todas las paradas visitadas; bonus +20 una sola vez si tiene ≥2 paradas con puntos)
- `POST /api/v1/visits` → `201` primera visita / `200` duplicada (`VisitResult`; solo `DEMO` con `DEMO_MODE=true`; lugares `PUBLIC_SERVICE` suman `0` puntos sin fila en `point_transactions`)
- `GET /api/v1/passport` → `200` `Passport` (`VISITOR`, `EXPLORER`, `CONNOISSEUR`, `CULTURAL_AMBASSADOR`)
- `GET /api/v1/rewards` → `200` `Reward[]` activos (solo visibles cuando `DEMO_MODE=true`)
- `POST /api/v1/rewards/{id}/redeem` → `201` primer canje / `200` repetido (`Redemption`; bloqueo pesimista sobre turista y recompensa)
- `GET /api/v1/places/{id}/quizzes` → `200` `Quiz[]` sin respuesta correcta
- `POST /api/v1/quizzes/{id}/answer` → `200` `QuizResult` (+5 puntos una sola vez al responder correctamente)
- `POST /api/v1/business-requests` → `201` `{"id":1,"status":"PENDING"}` (nunca publica automáticamente ni expone `contact`)

## Ejemplos `curl`
```bash
# 1. Salud y catálogo
curl http://localhost:8080/api/v1/health
curl http://localhost:8080/api/v1/communities
curl http://localhost:8080/api/v1/communities/1/places

# 2. Crear sesión anónima
curl -X POST http://localhost:8080/api/v1/tourists/session

# 3. Crear ruta, iniciar, visitar paradas y completar
TOKEN="<sessionToken>"
curl -X POST http://localhost:8080/api/v1/routes \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"name":"Historia y sabores","placeIds":[1,2],"transportMode":"WALKING"}'

curl -X POST http://localhost:8080/api/v1/routes/1/start \
  -H "Authorization: Bearer $TOKEN"

curl -X POST http://localhost:8080/api/v1/visits \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"placeId":1,"verificationMethod":"DEMO"}'

curl -X POST http://localhost:8080/api/v1/visits \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"placeId":2,"verificationMethod":"DEMO"}'

curl -X POST http://localhost:8080/api/v1/routes/1/complete \
  -H "Authorization: Bearer $TOKEN"

# 4. Consultar pasaporte, recompensas y canjear
curl http://localhost:8080/api/v1/passport -H "Authorization: Bearer $TOKEN"
curl http://localhost:8080/api/v1/rewards -H "Authorization: Bearer $TOKEN"
curl -X POST http://localhost:8080/api/v1/rewards/1/redeem -H "Authorization: Bearer $TOKEN"
```

## Limitaciones del MVP y datos pendientes
- **Verificación GPS y QR**: no implementadas (`POST /visits` con `GPS` o `QR` responde `400`). Solo funciona `DEMO` con `DEMO_MODE=true`.
- **Recompensas reales**: deshabilitadas; únicamente existen premios de demostración (`isDemo=true`) sin convenios comerciales reales ni confirmación de canje en comercio.
- **Datos geográficos y contenido**: `raices.sql` incluye 3 lugares reales de San Lorenzo con `latitude`/`longitude` en `null` y sin historias ni trivias cargadas todavía. Se deben verificar e insertar coordenadas reales y contenido revisado antes de la demo final.
- **Moderación / administración**: la aprobación de `business_requests` y publicación de lugares/historias se realiza manualmente en base de datos fuera de la API pública.
- **Navegación por calles**: el backend no calcula trayectos geográficos; solo persiste el orden de paradas y modo de transporte elegido por Flutter.
