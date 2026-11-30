# AGENTS.md

## Stack y punto de entrada
- Java 17 (target), Spring Boot 4.2.0, Maven Wrapper (`mvnw`/`mvnw.cmd`), packaging Jar, configuración en `src/main/resources/application.properties`.
- Dependencias iniciales: `spring-boot-starter-webmvc` (el "Spring Web" de Boot 4) y Lombok.
- Arquitectura hexagonal por paquetes: `domain` ← `application` ← (`interfaces` / `infrastructure`). `domain` no importa Spring ni JPA; los adaptadores implementan los puertos `domain.port.out` y los controladores invocan `domain.port.in`.
- Clase de arranque: `com.ticketsystem.TicketSystemJavaApplication`.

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

## Proyecto legado
- La implementación Laravel 12 + Vue 3 original sigue intacta en `C:\apache\htdocs\ticket-system` y en el tag `v1-laravel-final`.
- `docs/legacy-contract.md` resume endpoints, envelope, reglas de negocio, notificaciones y comportamientos a preservar. Consúltalo antes de implementar un caso de uso.
- La migración es backend-only: la SPA Vue consume la misma API en `/api/v1` y debe seguir funcionando sin cambios.

## Convenciones
- Identificadores y código en inglés; mensajes de API y textos de usuario en español, igual que el proyecto original.
- Respuestas con el envelope `{success, message, data}` y `meta` en listados paginados.
- Errores de negocio con código 422/403 y mensajes idénticos a los del contrato legado.
- Autenticación JWT (HS256) con guard equivalente a `auth:api`; el stream SSE acepta el token por query string porque `EventSource` no permite cabeceras.
