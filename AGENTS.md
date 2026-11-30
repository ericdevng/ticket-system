# AGENTS.md

## Stack and entrypoints
- Laravel 12 / PHP 8.2 JSON API + Vue 3 SPA built by Vite. Business rules live in `app/Services/*Service.php`; controllers stay thin.
- API is `routes/api.php` under `/api/v1`: `auth/register`, `auth/login`, `departments/list` are public; everything else uses JWT guard `auth:api`. `routes/web.php` is a catch-all serving the SPA.
- Responses go through `App\Support\ApiResponse` (`success`, `message`, `data`; paginated adds `meta`). Throw `BusinessRuleException` for domain errors — `bootstrap/app.php` renders it in that shape. Tests assert on `data.*`.
- Frontend: `resources/js/app.js` bootstraps Vue/Pinia/PrimeVue; `resources/js/lib/api.js` sets baseURL `/api/v1`; `resources/js/lib/sse.js` handles the stream endpoint.

## Commands
- `composer setup` — install, `.env`, key:generate, migrate, npm install/build. It does **not** seed; run `php artisan migrate --seed` for demo data.
- `composer dev` — server + queue worker (`queue:listen --tries=1 --timeout=0`) + Pail + Vite concurrently. A queue worker is required for notifications outside tests.
- `composer test` — runs `artisan config:clear` then `artisan test`. Do not skip the clear: `phpunit.xml` env overrides (especially the test DB) are ignored when config is cached.
- Focused runs: `php artisan test --filter=AuthTest` or `php artisan test tests/Feature/TicketWorkflowTest.php`. Formatter is `vendor/bin/pint` (no composer script).
- Docker (`README.Docker.md`): `docker compose up --build -d` → http://localhost:8080; `docker compose exec app php artisan migrate --seed` on first run. Images install with `--no-dev`, so PHPUnit is unavailable in containers — run tests on the host. The entrypoint caches config/routes/views when `APP_ENV=production`; clear caches after env changes.

## Tests and databases
- `phpunit.xml` hardcodes PostgreSQL `ticketsystem_test` on 127.0.0.1:5432 (credentials there) and `QUEUE_CONNECTION=sync`. Create that database before testing. `.env.example` defaults to sqlite; local `.env` uses `pgsql` database `ticketsystem` with Redis queue/cache — none of these match the test DB.
- Feature tests extend `Tests\ApiTestCase`: `RefreshDatabase`, auto-created Department/Category, and helpers `createUser($role, $overrides)`, `createTicket($creator, $overrides)`, `api($method, $uri, $user, $data)`.
- `api()` authenticates via `actingAs($user, 'api')`, bypassing JWT parsing; issue real tokens only when testing JWT behavior.
- Notification tests use `Notification::fake()` because the sync queue would otherwise send mail; assert with `Notification::assertSentTo(...)`.

## Realtime notifications
- Flow: `DatabaseNotification` created → `NotificationObserver` fires `NotificationCreated` → `PublishNotificationToRedis` publishes to channel `user.{id}` → `GET /api/v1/stream` SSE subscribes. Redis must be running; tests avoid it via `Notification::fake()`.
- The SSE client uses Predis-specific `pubSub()`, so keep `REDIS_CLIENT=predis` — phpredis will not work here.

## Domain conventions
- Roles are `User::ROLE_EMPLOYEE|AGENT|MANAGER`; ticket statuses/priorities are constants on `Ticket`. `tests/Unit/RoleAndConstantTest.php` asserts exact values — update it when changing them.
- Ticket workflow rules are in `TicketService`: only managers assign/update/close/reopen, only the creator confirms resolution, close requires `finished` + confirmed, and agent status transitions are restricted. Read it before changing ticket behavior.
- Demo seed users (password `password`): `gerente@example.com`, `agente1@example.com`, `empleado1@example.com`.
- Comments and UI strings are largely Spanish; match surrounding style.
