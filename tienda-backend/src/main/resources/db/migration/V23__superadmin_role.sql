-- Nuevo rol: SUPERADMIN (dueño del sistema: panel completo + gestión de cuentas).
-- ADMIN pasa a ser el administrador del día a día: todo el panel, pero sin poder tocar las cuentas.
INSERT INTO roles (name) VALUES ('SUPERADMIN') ON CONFLICT (name) DO NOTHING;

-- Quienes eran ADMIN hasta ahora siguen teniendo exactamente el mismo poder: pasan a SUPERADMIN.
-- Los administradores nuevos que se creen después serán ADMIN (sin acceso a Cuentas).
UPDATE users
SET role_id = (SELECT id FROM roles WHERE name = 'SUPERADMIN'),
    updated_at = now()
WHERE role_id = (SELECT id FROM roles WHERE name = 'ADMIN');
