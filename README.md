# Ticket System API (Java)

Reescritura del backend del sistema de tickets en Java 17 + Spring Boot 4.2.0 con arquitectura hexagonal (puertos y adaptadores). La SPA Vue del proyecto original se mantiene sin cambios y consume la misma API en `/api/v1`.

## Estado

Fase 0 completada: esqueleto Maven, estructura de paquetes hexagonal y documento de contrato legado. Los casos de uso se implementan por vertical slices (auth → tickets → resto).

## Requisitos

- JDK 17 o superior (`java -version`).
- Maven no hace falta instalarlo: se usa el wrapper incluido (`mvnw`/`mvnw.cmd`).
- Para fases posteriores: PostgreSQL y Redis (notificaciones/SSE).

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
