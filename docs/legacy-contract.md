# Contrato legado (Laravel → Java)

Resumen de la API y reglas del backend Laravel original que la reescritura debe preservar. Fuente: `routes/api.php`, `app/Services/*`, `app/Http/Requests/*` y `tests/Feature/*` del tag `v1-laravel-final`.

## Envelope y errores

- Éxito: `{ "success": true, "message": "...", "data": ... }`.
- Listados paginados: `data` es el array de elementos y se añade `meta: { current_page, last_page, per_page, total }`.
- Error de negocio: `{ "success": false, "message": "...", "errors": ... }` con código 403 o 422 (`BusinessRuleException`).
- Errores de validación: 422 con `message` y `errors` por campo.
- Código 401 sin token válido (el interceptor de Axios limpia la sesión y redirige a `/login`).

## Autenticación

- JWT HS256, TTL 60 min, refresh 14 días, blacklist en logout.
- Cabecera `Authorization: Bearer <token>`.
- El stream SSE usa `?token=<token>` porque `EventSource` no permite cabeceras.

## Roles, estados y prioridades

- Roles: `employee`, `agent`, `manager`.
- Estados: `waiting`, `in_progress`, `finished`, `closed`.
- Prioridades: `1` baja, `2` media, `3` alta, `4` crítica.
- Estados de solicitud de cambio de agente: `pending`, `approved`, `rejected`.

## Endpoints

Públicos: `POST /api/v1/auth/register`, `POST /api/v1/auth/login`, `GET /api/v1/departments/list`. El resto requiere `auth:api`.

| Método | URI | Notas |
|---|---|---|
| POST | `/auth/register` | 201 `Usuario registrado.`; `department_id` obligatorio; rol por defecto `employee` |
| POST | `/auth/login` | 200 `Sesión iniciada.`; credenciales inválidas → 422 sobre `email` |
| GET | `/auth/me` | Usuario autenticado |
| POST | `/auth/logout` | Invalida el token |
| POST | `/auth/refresh` | Devuelve un token nuevo |
| GET | `/dashboard/stats` | `{total, waiting, in_progress, finished, closed, recent[5]}`, acotado por visibilidad |
| GET | `/departments`, `/departments/{id}` | Listado ordenado por nombre |
| POST/PUT/DELETE | `/departments` | Solo manager |
| GET | `/categories`, `/categories/{id}` | Listado ordenado por nombre |
| POST/PUT/DELETE | `/categories` | Solo manager |
| GET | `/agents` | Solo usuarios con rol `agent` |
| GET | `/users` | Empleado: solo él; agente: agentes + él; manager: todos. Filtros `role`, `department_id`, `search`; 15 por página |
| POST/PUT/DELETE | `/users` | Crear/editar/borrar según reglas de abajo |
| GET | `/tickets` | Filtros `status`, `priority`, `department_id`, `category_id`, `assigned_agent_id`, `search`, `per_page`; orden `created_at desc` |
| POST | `/tickets` | 201; estado inicial `waiting`; prioridad por defecto 1 |
| GET | `/tickets/{ticket}` | 403 `"No encontrado."` si no es visible |
| PUT | `/tickets/{ticket}` | Solo manager; audita `field_changed:<campo>` |
| GET | `/tickets/{ticket}/history` | Historial `created_at desc`; 403 `"No encontrado."` si no es visible |
| POST | `/tickets/{ticket}/assign` | Solo manager; `assigned_agent_id` nullable (desasignar) |
| POST | `/tickets/{ticket}/accept` | Solo el agente asignado |
| POST | `/tickets/{ticket}/status` | Manager o agente asignado; `closed` no permitido aquí |
| POST | `/tickets/{ticket}/confirm` | Solo el creador; exige `finished` |
| POST | `/tickets/{ticket}/close` | Solo manager; exige `finished` + confirmado |
| POST | `/tickets/{ticket}/reopen` | Solo manager; desde `closed` o `finished` |
| GET/POST | `/tickets/{ticket}/comments` | Ver/crear comentarios |
| POST | `/tickets/{ticket}/agent-change-requests` | Solo el agente asignado |
| GET | `/agent-change-requests` | Agente: propias o dirigidas a él; manager: todas; filtro `status` |
| POST | `/agent-change-requests/{id}/review` | Solo manager; `action: approve|reject` |
| GET | `/notifications` | Paginadas, `created_at desc` |
| GET | `/notifications/unread-count` | `{count}` |
| POST | `/notifications/{id}/read` | Marca una como leída |
| POST | `/notifications/read-all` | Marca todas |
| GET | `/stream` | SSE autenticado por query string |

## Reglas de tickets

- Visibilidad: manager ve todo; el resto solo tickets creados por él o asignados a él. Un ticket no visible responde **403 con `"No encontrado."`** (no 404).
- Crear: siempre `waiting`; registra historial `created`; notifica a todos los managers excepto al actor.
- Asignar (manager): no permitido si `finished`/`closed` (422). El destino debe ser `agent` o `manager` (422 `"El ticket solo puede asignarse a un agente."`). Si estaba `waiting`, pasa a `in_progress` y registra `status_changed`. Registra `assigned`. Notifica al nuevo asignado si no es el actor.
- Desasignar (manager): registra `unassigned`; si estaba `in_progress`, vuelve a `waiting` con `status_changed`.
- Aceptar: solo el agente asignado (403 `"Este ticket no te pertenece."`); no permitido en `finished`/`closed`; si estaba `waiting` pasa a `in_progress` y registra `accepted`.
- Cambiar estado: valida estado, ignora si es el mismo, bloquea `closed` por este endpoint. Manager: cualquier transición; agente asignado solo `waiting→in_progress|finished`, `in_progress→finished`, `finished→in_progress`. Al pasar a `finished` fija `finished_at`, en otro caso lo limpia. Registra `status_changed` y notifica a los participantes excepto al actor.
- Confirmar resolución: solo el creador (403); exige `finished`; no se puede confirmar dos veces. Fija `confirmed_at`, registra `confirmed_resolved` y notifica a los participantes excepto al actor.
- Cerrar: solo manager; exige `finished` y `confirmed_at`. Fija `closed`/`closed_at`, registra `closed finished->closed` y notifica solo al creador.
- Reabrir: solo manager; desde `closed` o `finished`. Pasa a `in_progress` y limpia `finished_at`, `confirmed_at`, `closed_at`. Registra `reopened <old>->in_progress` y notifica a los participantes excepto al actor.
- Editar (manager): campos auditados `subject`, `description`, `category_id`, `department_id`, `priority`; cada cambio registra `field_changed:<campo>`.
- Historial: se devuelve `created_at desc`; las acciones posibles incluyen `created`, `status_changed`, `assigned`, `unassigned`, `accepted`, `confirmed_resolved`, `closed`, `reopened`, `field_changed:*`, `commented`, `agent_change_requested`, `agent_change_approved`, `agent_change_rejected`.

## Comentarios y usuarios

- Comentar: manager, creador o agente asignado. Otro usuario → 403 `"No tienes permiso para comentar en este ticket."`. Registra `commented` y notifica a los participantes excepto al actor.
- Usuarios: solo manager crea/elimina. No puede eliminarse a sí mismo ni a quien tenga tickets creados o asignados (422). Un usuario puede editar su nombre/email, pero si envía `role` en su propia edición responde 200 y **el rol no cambia**.

## Catálogos

- `departments`/`categories`: solo manager crea, edita o elimina. Borrar un departamento con usuarios o una categoría con tickets → 422 `"El <etiqueta> tiene registros asociados y no puede eliminarse."`.

## Solicitudes de cambio de agente

- Solo el agente asignado; no en `finished`/`closed`; no a sí mismo; el destino debe ser `agent`; no duplicar una solicitud `pending` para el mismo ticket y agente.
- Revisión solo por manager y solo si está `pending` (422 `"La solicitud ya fue revisada."`).
- Aprobar ejecuta la misma lógica de `assign` (estado, historial, notificaciones) y después registra `agent_change_approved`; rechazar no toca la asignación.

## Notificaciones

- Persisten en la tabla `notifications` (PK UUID, `notifiable_type`, `notifiable_id`, `data` JSON, `read_at`).
- Al crearse, un observer publica en Redis el canal `user.{userId}` con `{event:"notification", data:{...}}`; el SSE reenvía `event: notification` con ese payload.
- Tipos y datos:
  - `ticket_created`: `ticket_id`, `ticket{id,subject,status,priority}`, `message`.
  - `ticket_assigned`: `ticket_id`, `message`.
  - `ticket_status_changed`: `ticket_id`, `old_status`, `new_status`, `message`.
  - `comment_added`: `ticket_id`, `comment_id`, `comment{id,content,user_name}`, `message`.
- La confirmación de resolución reutiliza `ticket_status_changed` con `new_status = "confirmed"`.
- El SSE envía `event: connected` al abrir, `heartbeat` cada 30 s y cierra al abortar la conexión.

## Esquema de base de datos (Postgres)

Tablas: `departments`, `categories`, `users`, `tickets`, `comments`, `ticket_history`, `agent_change_requests`, `notifications`, más las de infraestructura Laravel (`cache`, `jobs`, `sessions`, `password_reset_tokens`) que no son necesarias en la reescritura.

- FKs `creator_id`, `department_id`, `category_id`, `ticket_id`, `user_id`, `requested_by`, `requested_agent_id`: `ON DELETE RESTRICT`.
- FKs `assigned_agent_id`, `reviewed_by`: `ON DELETE SET NULL` / nullable.
- `tickets.priority` es entero sin signo (1–4); `status` string con default `waiting`; `finished_at`, `confirmed_at`, `closed_at` nullable.
- `ticket_history.old_value` y `new_value` son TEXT nullable.
- `notifications.id` es UUID.

## Detalles a no perder

- `search` usa `ILIKE` sobre `subject`/`description` y nombre/email de usuarios.
- No existe endpoint para borrar tickets, ni para editar/borrar comentarios, ni para borrar notificaciones.
- Las notificaciones usan cola (`ShouldQueue`); en tests se sustituye por un fake.
