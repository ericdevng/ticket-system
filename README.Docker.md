# Ticket System en Docker

## Requisitos
- Docker Desktop con Docker Compose v2

## Arranque

    docker compose up --build -d

Aplicación: http://localhost:8080

## Primer arranque / base de datos

    docker compose exec app php artisan migrate --seed

## Comandos
    docker compose logs -f app
    docker compose exec app php artisan tinker
    docker compose exec app bash
    docker compose down            # datos de Postgres/Redis se conservan
    docker compose down -v         # borra también los volúmenes

## Servicios
- app: PHP 8.2 + Apache (puerto 8080)
- queue: worker de colas (Redis)
- db: PostgreSQL 16
- redis: Redis 7