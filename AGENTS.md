# AGENTS.md

## Stack y punto de entrada
- Java 17 (target), Spring Boot 4.2.0, Maven Wrapper (`mvnw`/`mvnw.cmd`), packaging Jar, configuración en `src/main/resources/application.properties`.
- Dependencias: `spring-boot-starter-webmvc`, validation, data-jpa, security, flyway y Lombok.
- Arquitectura hexagonal por paquetes: `domain` ← `application` ← (`interfaces` / `infrastructure`). `domain` no importa Spring ni JPA; los adaptadores implementan los puertos `domain.port.out` y los controladores invocan `domain.port.in`.
- Clase de arranque: `com.ticketsystem.TicketSystemJavaApplication` (excluye `UserDetailsServiceAutoConfiguration` porque la autenticación es JWT propia).

## Estado
- Fase 1 completada: auth JWT (register/login/me/logout/refresh con blacklist en `revoked_tokens`) y `GET /api/v1/departments/list`.
- Fase 2 completada: CRUD de `departments` y `categories` (`GET/POST/PUT/PATCH/DELETE`), validación en español, 403 para no gerentes, 422 por nombre duplicado o borrado con dependencias y 404 para ids inexistentes.
- Fase 3 completada: tickets CRUD/workflow (`/api/v1/tickets`), historial (`/tickets/{id}/history`), persistencia de notificaciones en `notifications` con payload/tipos legacy, y `GET /api/v1/agents`.
- Siguiente: comentarios, endpoints de notificaciones/SSE y dashboard.

## Comandos
- Build: `mvnw.cmd -DskipTests package` (POSIX: `./mvnw -DskipTests package`).
- Ejecutar: `mvnw.cmd spring-boot:run` → http://localhost:8081. El puerto se cambia con `SERVER_PORT`.
- Tests: `mvnw.cmd test`.
- El `pom.xml` fija `java.version=17`, así que un JDK más nuevo compila con `--release 17`.

## Estructura
- `domain/model`, `domain/event`, `domain/exception`, `domain/port/in`, `domain/port/out`: núcleo puro.
- `application/service`, `application/handler`: casos de uso y reacción a eventos de dominio.
- `infrastructure/persistence|security|messaging`: adaptadores de salida (JPA, JWT, Redis/SSE).
- `interfaces/rest`: controladores, DTOs, validación y manejo global de errores.
- `config`: cableado de Spring.
- `src/main/resources/db/migration`: Flyway es la fuente de verdad del esquema (`ddl-auto=none`). Nunca editar una migración ya aplicada: crear una nueva.

## Proyecto legado
- La implementación Laravel 12 + Vue 3 original sigue intacta en `C:\apache\htdocs\ticket-system` y en el tag `v1-laravel-final`.
- `docs/legacy-contract.md` resume endpoints, envelope, reglas de negocio, notificaciones y comportamientos a preservar. Consúltalo antes de implementar un caso de uso.
- La migración es backend-only: la SPA Vue consume la misma API en `/api/v1` y debe seguir funcionando sin cambios.

## Convenciones
- Identificadores y código en inglés; mensajes de API y textos de usuario en español, igual que el proyecto original.
- Respuestas con el envelope `{success, message, data}` y `meta` en listados paginados.
- Errores de negocio con código 422/403 y mensajes idénticos a los del contrato legado.
- Autenticación JWT (HS256) con guard equivalente a `auth:api`; el stream SSE acepta el token por query string porque `EventSource` no permite cabeceras.
- Las columnas `timestamp` guardan hora UTC "de pared" (igual que Eloquent con `app.timezone=UTC`). No fijar `hibernate.jdbc.time_zone` con campos `LocalDateTime`: provoca dobles conversiones. Usar `PersistenceTimestamps` para mapear `Instant` ↔ `LocalDateTime`, y truncar a segundos porque las columnas son `TIMESTAMP(0)`.
