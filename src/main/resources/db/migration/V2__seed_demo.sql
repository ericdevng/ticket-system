-- Datos demo equivalentes a DatabaseSeeder de Laravel. La contraseña de todos
-- los usuarios es "password" (hash bcrypt $2y$ compatible con Spring Security).
-- Los timestamps se guardan como hora UTC de pared, igual que Eloquent
-- (config/app.php usa la zona UTC por defecto).

INSERT INTO departments (name, created_at, updated_at) VALUES
    ('Soporte Técnico', (now() AT TIME ZONE 'UTC'), (now() AT TIME ZONE 'UTC')),
    ('Tecnologías de la Información', (now() AT TIME ZONE 'UTC'), (now() AT TIME ZONE 'UTC')),
    ('Recursos Humanos', (now() AT TIME ZONE 'UTC'), (now() AT TIME ZONE 'UTC')),
    ('Finanzas', (now() AT TIME ZONE 'UTC'), (now() AT TIME ZONE 'UTC')),
    ('Operaciones', (now() AT TIME ZONE 'UTC'), (now() AT TIME ZONE 'UTC'))
ON CONFLICT (name) DO NOTHING;

INSERT INTO categories (name, created_at, updated_at) VALUES
    ('Hardware', (now() AT TIME ZONE 'UTC'), (now() AT TIME ZONE 'UTC')),
    ('Software', (now() AT TIME ZONE 'UTC'), (now() AT TIME ZONE 'UTC')),
    ('Redes y Conectividad', (now() AT TIME ZONE 'UTC'), (now() AT TIME ZONE 'UTC')),
    ('Cuentas y Accesos', (now() AT TIME ZONE 'UTC'), (now() AT TIME ZONE 'UTC')),
    ('Otro', (now() AT TIME ZONE 'UTC'), (now() AT TIME ZONE 'UTC'))
ON CONFLICT (name) DO NOTHING;

INSERT INTO users (name, email, password, role, department_id, created_at, updated_at)
SELECT 'Carlos Gerente', 'gerente@example.com',
       '$2y$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi',
       'manager', d.id, (now() AT TIME ZONE 'UTC'), (now() AT TIME ZONE 'UTC')
FROM departments d WHERE d.name = 'Soporte Técnico'
ON CONFLICT (email) DO NOTHING;

INSERT INTO users (name, email, password, role, department_id, created_at, updated_at)
SELECT 'Ana Agente', 'agente1@example.com',
       '$2y$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi',
       'agent', d.id, (now() AT TIME ZONE 'UTC'), (now() AT TIME ZONE 'UTC')
FROM departments d WHERE d.name = 'Soporte Técnico'
ON CONFLICT (email) DO NOTHING;

INSERT INTO users (name, email, password, role, department_id, created_at, updated_at)
SELECT 'Luis Agente', 'agente2@example.com',
       '$2y$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi',
       'agent', d.id, (now() AT TIME ZONE 'UTC'), (now() AT TIME ZONE 'UTC')
FROM departments d WHERE d.name = 'Tecnologías de la Información'
ON CONFLICT (email) DO NOTHING;

INSERT INTO users (name, email, password, role, department_id, created_at, updated_at)
SELECT 'María Empleado', 'empleado1@example.com',
       '$2y$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi',
       'employee', d.id, (now() AT TIME ZONE 'UTC'), (now() AT TIME ZONE 'UTC')
FROM departments d WHERE d.name = 'Recursos Humanos'
ON CONFLICT (email) DO NOTHING;
