-- Esquema equivalente al proyecto Laravel 12 (PostgreSQL), más la tabla
-- revoked_tokens que sustituye la blacklist JWT en cache.

CREATE TABLE departments (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(255) NOT NULL UNIQUE,
    created_at  TIMESTAMP(0) NULL,
    updated_at  TIMESTAMP(0) NULL
);

CREATE TABLE categories (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(255) NOT NULL UNIQUE,
    created_at  TIMESTAMP(0) NULL,
    updated_at  TIMESTAMP(0) NULL
);

CREATE TABLE users (
    id                BIGSERIAL PRIMARY KEY,
    name              VARCHAR(255) NOT NULL,
    email             VARCHAR(255) NOT NULL UNIQUE,
    email_verified_at TIMESTAMP(0) NULL,
    password          VARCHAR(255) NOT NULL,
    role              VARCHAR(255) NOT NULL DEFAULT 'employee',
    department_id     BIGINT NOT NULL,
    remember_token    VARCHAR(100) NULL,
    created_at        TIMESTAMP(0) NULL,
    updated_at        TIMESTAMP(0) NULL,
    CONSTRAINT users_department_id_foreign
        FOREIGN KEY (department_id) REFERENCES departments (id) ON DELETE RESTRICT
);

CREATE TABLE tickets (
    id                BIGSERIAL PRIMARY KEY,
    creator_id        BIGINT NOT NULL,
    department_id     BIGINT NOT NULL,
    category_id       BIGINT NOT NULL,
    assigned_agent_id BIGINT NULL,
    subject           VARCHAR(255) NOT NULL,
    description       TEXT NOT NULL,
    priority          SMALLINT NOT NULL,
    status            VARCHAR(255) NOT NULL DEFAULT 'waiting',
    finished_at       TIMESTAMP(0) NULL,
    confirmed_at      TIMESTAMP(0) NULL,
    closed_at         TIMESTAMP(0) NULL,
    created_at        TIMESTAMP(0) NULL,
    updated_at        TIMESTAMP(0) NULL,
    CONSTRAINT tickets_creator_id_foreign
        FOREIGN KEY (creator_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT tickets_department_id_foreign
        FOREIGN KEY (department_id) REFERENCES departments (id) ON DELETE RESTRICT,
    CONSTRAINT tickets_category_id_foreign
        FOREIGN KEY (category_id) REFERENCES categories (id) ON DELETE RESTRICT,
    CONSTRAINT tickets_assigned_agent_id_foreign
        FOREIGN KEY (assigned_agent_id) REFERENCES users (id) ON DELETE SET NULL
);

CREATE TABLE comments (
    id          BIGSERIAL PRIMARY KEY,
    ticket_id   BIGINT NOT NULL,
    user_id     BIGINT NOT NULL,
    content     TEXT NOT NULL,
    created_at  TIMESTAMP(0) NULL,
    updated_at  TIMESTAMP(0) NULL,
    CONSTRAINT comments_ticket_id_foreign
        FOREIGN KEY (ticket_id) REFERENCES tickets (id) ON DELETE RESTRICT,
    CONSTRAINT comments_user_id_foreign
        FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE RESTRICT
);

CREATE TABLE ticket_history (
    id          BIGSERIAL PRIMARY KEY,
    ticket_id   BIGINT NOT NULL,
    user_id     BIGINT NOT NULL,
    action      VARCHAR(255) NOT NULL,
    old_value   TEXT NULL,
    new_value   TEXT NULL,
    created_at  TIMESTAMP(0) NULL,
    updated_at  TIMESTAMP(0) NULL,
    CONSTRAINT ticket_history_ticket_id_foreign
        FOREIGN KEY (ticket_id) REFERENCES tickets (id) ON DELETE RESTRICT,
    CONSTRAINT ticket_history_user_id_foreign
        FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE RESTRICT
);

CREATE TABLE agent_change_requests (
    id                 BIGSERIAL PRIMARY KEY,
    ticket_id          BIGINT NOT NULL,
    requested_by       BIGINT NOT NULL,
    requested_agent_id BIGINT NOT NULL,
    reason             TEXT NOT NULL,
    status             VARCHAR(255) NOT NULL DEFAULT 'pending',
    reviewed_by        BIGINT NULL,
    reviewed_at        TIMESTAMP(0) NULL,
    created_at         TIMESTAMP(0) NULL,
    updated_at         TIMESTAMP(0) NULL,
    CONSTRAINT agent_change_requests_ticket_id_foreign
        FOREIGN KEY (ticket_id) REFERENCES tickets (id) ON DELETE RESTRICT,
    CONSTRAINT agent_change_requests_requested_by_foreign
        FOREIGN KEY (requested_by) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT agent_change_requests_requested_agent_id_foreign
        FOREIGN KEY (requested_agent_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT agent_change_requests_reviewed_by_foreign
        FOREIGN KEY (reviewed_by) REFERENCES users (id) ON DELETE SET NULL
);

CREATE TABLE notifications (
    id              UUID PRIMARY KEY,
    type            VARCHAR(255) NOT NULL,
    notifiable_type VARCHAR(255) NOT NULL,
    notifiable_id   BIGINT NOT NULL,
    data            JSON NOT NULL,
    read_at         TIMESTAMP(0) NULL,
    created_at      TIMESTAMP(0) NULL,
    updated_at      TIMESTAMP(0) NULL
);

CREATE INDEX notifications_notifiable_type_notifiable_id_index
    ON notifications (notifiable_type, notifiable_id);

CREATE TABLE revoked_tokens (
    jti         VARCHAR(255) PRIMARY KEY,
    expires_at  TIMESTAMP(0) NOT NULL,
    created_at  TIMESTAMP(0) NOT NULL
);
