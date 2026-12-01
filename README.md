# Ticket System API (Java)

Reescritura del backend del sistema de tickets en Java 17 + Spring Boot 4.2.0 con arquitectura hexagonal (puertos y adaptadores). La SPA Vue del proyecto original se mantiene sin cambios y consume la misma API en `/api/v1`.

## Estado

Fase 3 completada:

- Fase 1: autenticación JWT HS256 (registro, login, `me`, logout con blacklist en `revoked_tokens` y refresh) y listado público de departamentos `GET /api/v1/departments/list`.
- Fase 2: CRUD completo de catálogos para `departments` y `categories`, con validación en español, permisos de gerente y borrado condicionado por dependencias.
- Fase 3: tickets (listar/crear/ver/editar), asignación, aceptación, cambio de estado, confirmación, cierre, reapertura, historial (`GET /tickets/{id}/history`), persistencia de notificaciones en tabla `notifications` y `GET /api/v1/agents`.
- Esquema completo del proyecto legado mediante Flyway y datos demo (`V1__schema.sql`, `V2__seed_demo.sql`).

Pendiente: comentarios, endpoints de notificaciones/SSE y dashboard.

## Requisitos

- JDK 17 o superior (`java -version`).
- Maven no hace falta instalarlo: se usa el wrapper incluido (`mvnw`/`mvnw.cmd`).
- PostgreSQL (probado con 18.4). Redis se necesitará en la fase de notificaciones/SSE.

## Base de datos

Por defecto la aplicación espera `ticketsystem_java` en `127.0.0.1:5432` con usuario `postgres`; los tests usan `ticketsystem_java_test`. Se pueden sobreescribir con variables de entorno:

| Variable | Default |
| --- | --- |
| `DB_URL` | `jdbc:postgresql://127.0.0.1:5432/ticketsystem_java` |
| `DB_USERNAME` | `postgres` |
| `DB_PASSWORD` | `chonga` |
| `JWT_SECRET` | secreto de desarrollo (cambiar en producción) |
| `JWT_TTL` | `60` (minutos) |
| `SERVER_PORT` | `8081` |

Crear las bases antes del primer arranque (Flyway crea las tablas y los datos demo):

```bash
createdb -h 127.0.0.1 -U postgres ticketsystem_java
createdb -h 127.0.0.1 -U postgres ticketsystem_java_test
```

Usuarios demo (contraseña `password`): `gerente@example.com`, `agente1@example.com`, `agente2@example.com`, `empleado1@example.com`.

## Arranque

```bash
# Windows
mvnw.cmd spring-boot:run

# Linux / macOS
./mvnw spring-boot:run
```

La API queda en `http://localhost:8081` (configurable con `SERVER_PORT`), para no chocar con la app Laravel que usa el 8080.

## Comandos

```bash
mvnw.cmd -DskipTests package   # compilar y empaquetar el jar
mvnw.cmd test                  # tests
mvnw.cmd spring-boot:run       # ejecutar en desarrollo
```

## Estructura

```
src/main/java/com/ticketsystem/
├── domain/            # modelo, eventos, excepciones y puertos (sin Spring/JPA)
├── application/       # casos de uso y handlers de eventos
├── infrastructure/    # adaptadores: persistencia JPA, seguridad JWT, Redis/SSE
├── interfaces/rest/   # controladores, DTOs, validación y advice de errores
└── config/            # cableado de Spring
```

Regla de dependencias: `domain` no depende de nadie; `application` solo de `domain`; `interfaces` e `infrastructure` dependen de `domain`/`application` y nunca al revés.

## Migración

El backend Laravel original se conserva en el worktree `C:\apache\htdocs\ticket-system` y en el tag `v1-laravel-final`. El contrato HTTP, las reglas de negocio y los comportamientos a preservar están documentados en [`docs/legacy-contract.md`](docs/legacy-contract.md).
